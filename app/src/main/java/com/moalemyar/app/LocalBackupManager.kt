package com.moalemyar.app

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.database.Cursor
import android.util.Base64
import androidx.work.*
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import java.security.KeyStore

private const val BACKUP_PREFS = "moalem_yar_backup"
private const val TREE_URI = "backup_tree_uri"
private const val DAILY_ENABLED = "daily_enabled"
private const val WEEKLY_ENABLED = "weekly_enabled"
private const val KEY_ALIAS = "moalem_yar_backup_aes"

object LocalBackupManager {
    private fun prefs(context: Context) = context.getSharedPreferences(BACKUP_PREFS, Context.MODE_PRIVATE)

    fun setFolder(context: Context, uri: Uri) {
        context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        prefs(context).edit().putString(TREE_URI, uri.toString()).apply()
    }

    fun folder(context: Context): Uri? = prefs(context).getString(TREE_URI, null)?.let(Uri::parse)
    fun dailyEnabled(context: Context) = prefs(context).getBoolean(DAILY_ENABLED, false)
    fun weeklyEnabled(context: Context) = prefs(context).getBoolean(WEEKLY_ENABLED, false)

    fun setDaily(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(DAILY_ENABLED, enabled).apply()
        val work = PeriodicWorkRequestBuilder<LocalBackupWorker>(1, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build()).build()
        if (enabled) WorkManager.getInstance(context).enqueueUniquePeriodicWork("moalem_daily_backup", ExistingPeriodicWorkPolicy.UPDATE, work)
        else WorkManager.getInstance(context).cancelUniqueWork("moalem_daily_backup")
    }

    fun setWeekly(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(WEEKLY_ENABLED, enabled).apply()
        val work = PeriodicWorkRequestBuilder<LocalBackupWorker>(7, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .setInputData(workDataOf("kind" to "weekly")).build()
        if (enabled) WorkManager.getInstance(context).enqueueUniquePeriodicWork("moalem_weekly_backup", ExistingPeriodicWorkPolicy.UPDATE, work)
        else WorkManager.getInstance(context).cancelUniqueWork("moalem_weekly_backup")
    }

    suspend fun create(context: Context, kind: String): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val tree = folder(context) ?: error("ابتدا پوشه پشتیبان را انتخاب کن")
            val resolver = context.contentResolver
            val rootId = DocumentsContract.getTreeDocumentId(tree)
            val root = DocumentsContract.buildDocumentUriUsingTree(tree, rootId)
            val fileName = when (kind) {
                "daily" -> "MoalemYar_Daily.mybackup"
                "weekly" -> "MoalemYar_Weekly.mybackup"
                else -> "معلم‌یار_پشتیبان_دستی_${SimpleDateFormat("yyyyMMdd", Locale("fa", "IR")).format(Date())}.mybackup"
            }
            val childUri = findChild(context, tree, fileName)?.also { resolver.delete(it, null, null) }
            val target = DocumentsContract.createDocument(resolver, root, "application/octet-stream", fileName) ?: error("ساخت فایل پشتیبان ممکن نشد")
            val temp = File(context.cacheDir, "backup_payload.zip")
            ZipOutputStream(BufferedOutputStream(FileOutputStream(temp))).use { zip ->
                val db = context.getDatabasePath("moalem_yar_local.db")
                val database = TeacherLocalDatabase.get(context)
                database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { }
                database.close()
                if (db.exists()) zipFile(zip, db, "database/moalem_yar_local.db")
                val shm = File(db.path + "-shm"); if (shm.exists()) zipFile(zip, shm, "database/moalem_yar_local.db-shm")
                val wal = File(db.path + "-wal"); if (wal.exists()) zipFile(zip, wal, "database/moalem_yar_local.db-wal")
                val prefsDir = File(context.applicationInfo.dataDir, "shared_prefs")
                prefsDir.listFiles()?.filter { it.isFile && it.extension == "xml" }?.forEach { zipFile(zip, it, "preferences/${it.name}") }
                val files = context.filesDir
                files.walkTopDown().filter { it.isFile }.forEach { f -> zipFile(zip, f, "files/${f.relativeTo(files).path}") }
            }
            val secret = encrypt(temp.readBytes())
            resolver.openOutputStream(target, "wt")!!.use { it.write(secret) }
            temp.delete()
            target
        }
    }

    suspend fun restore(context: Context, source: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val encrypted = context.contentResolver.openInputStream(source)?.use { it.readBytes() } ?: error("خواندن فایل ممکن نشد")
            val bytes = decrypt(encrypted)
            val stage = File(context.cacheDir, "restore_stage").apply { deleteRecursively(); mkdirs() }
            ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val out = File(stage, entry.name).canonicalFile
                    require(out.path.startsWith(stage.canonicalPath + File.separator)) { "ساختار فایل پشتیبان نامعتبر است" }
                    if (!entry.isDirectory) {
                        out.parentFile?.mkdirs()
                        out.outputStream().use { zip.copyTo(it) }
                    }
                    zip.closeEntry()
                }
            }
            val restoredDb = File(stage, "database/moalem_yar_local.db")
            require(restoredDb.exists()) { "فایل پایگاه داده در پشتیبان وجود ندارد" }
            TeacherLocalDatabase.closeForRestore()
            val db = context.getDatabasePath("moalem_yar_local.db")
            db.parentFile?.mkdirs()
            File(db.path + "-wal").delete(); File(db.path + "-shm").delete()
            restoredDb.copyTo(db, overwrite = true)
            File(stage, "database/moalem_yar_local.db-wal").takeIf { it.exists() }?.copyTo(File(db.path + "-wal"), true)
            File(stage, "database/moalem_yar_local.db-shm").takeIf { it.exists() }?.copyTo(File(db.path + "-shm"), true)
            File(stage, "preferences").listFiles()?.forEach { it.copyTo(File(context.applicationInfo.dataDir, "shared_prefs/${it.name}"), true) }
            File(stage, "files").takeIf { it.exists() }?.walkTopDown()?.filter { it.isFile }?.forEach { f ->
                val relative = f.relativeTo(File(stage, "files"))
                f.copyTo(File(context.filesDir, relative.path).apply { parentFile?.mkdirs() }, true)
            }
            stage.deleteRecursively()
        }
    }

    fun list(context: Context): List<Pair<String, Uri>> {
        val tree = folder(context) ?: return emptyList()
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val result = mutableListOf<Pair<String, Uri>>()
        context.contentResolver.query(children, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { c ->
            val idCol = c.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = c.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            while (c.moveToNext()) {
                val name = c.getString(nameCol)
                if (name.endsWith(".mybackup")) result += name to DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(idCol))
            }
        }
        return result.sortedByDescending { it.first }
    }

    private fun findChild(context: Context, tree: Uri, name: String): Uri? = list(context).firstOrNull { it.first == name }?.second

    private fun zipFile(zip: ZipOutputStream, file: File, path: String) {
        zip.putNextEntry(ZipEntry(path))
        file.inputStream().buffered().use { it.copyTo(zip) }
        zip.closeEntry()
    }

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance("AES", "AndroidKeyStore")
        generator.init(android.security.keystore.KeyGenParameterSpec.Builder(KEY_ALIAS, android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or android.security.keystore.KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build())
        return generator.generateKey()
    }

    private fun encrypt(input: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        return cipher.iv + cipher.doFinal(input)
    }

    private fun decrypt(input: ByteArray): ByteArray {
        require(input.size > 12) { "فایل پشتیبان ناقص است" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, input.copyOfRange(0, 12)))
        return cipher.doFinal(input.copyOfRange(12, input.size))
    }
}

class LocalBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val kind = inputData.getString("kind") ?: "daily"
        if (LocalBackupManager.folder(applicationContext) == null) return Result.retry()
        return LocalBackupManager.create(applicationContext, kind).fold({ Result.success() }, { Result.retry() })
    }
}
