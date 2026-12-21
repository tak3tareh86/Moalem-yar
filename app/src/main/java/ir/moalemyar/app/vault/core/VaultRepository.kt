package ir.moalemyar.app.vault.core

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID

/**
 * مخزن کاملاً مستقل مدیریت اسناد، پوشه‌ها، تبدیل تصویر به PDF، اشتراک‌گذاری امن و
 * سطل بازیافت ایزوله گاوصندوق اسناد.
 * هیچ وابستگی به مخازن کلاس، دانش‌آموز، آموزش یا جستجوی سراسری برنامه ندارد.
 */
class VaultRepository(context: Context) {
    private val appContext = context.applicationContext
    val quotaManager = VaultQuotaManager(appContext)
    val authManager = VaultAuthManager(appContext)

    private fun dbReadable() = VaultDatabase.getInstance(appContext).readableDatabase
    private fun dbWritable() = VaultDatabase.getInstance(appContext).writableDatabase
    private fun blobsDir(): File = VaultDatabase.getVaultBlobsDir(appContext)

    fun getStorageSnapshot(): VaultStorageSnapshot {
        VaultSessionManager.requireUnlocked()
        return quotaManager.getSnapshot()
    }

    fun getFolders(categoryCode: String? = null): List<VaultFolder> {
        VaultSessionManager.requireUnlocked()
        val sql = if (categoryCode.isNullOrBlank()) {
            """
            SELECT f.id, f.name, f.category_code, f.created_at, f.updated_at,
                   (SELECT COUNT(*) FROM vault_documents d WHERE d.folder_id = f.id AND d.is_trashed = 0) AS doc_count
            FROM vault_folders f
            ORDER BY f.name COLLATE NOCASE ASC
            """.trimIndent()
        } else {
            """
            SELECT f.id, f.name, f.category_code, f.created_at, f.updated_at,
                   (SELECT COUNT(*) FROM vault_documents d WHERE d.folder_id = f.id AND d.is_trashed = 0) AS doc_count
            FROM vault_folders f
            WHERE f.category_code = ?
            ORDER BY f.name COLLATE NOCASE ASC
            """.trimIndent()
        }
        val args = if (categoryCode.isNullOrBlank()) null else arrayOf(categoryCode)
        val out = mutableListOf<VaultFolder>()
        dbReadable().rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                out += VaultFolder(
                    id = c.getLong(0),
                    name = c.getString(1),
                    categoryCode = c.getString(2),
                    createdAt = c.getLong(3),
                    updatedAt = c.getLong(4),
                    documentCount = c.getInt(5)
                )
            }
        }
        return out
    }

    fun createFolder(name: String, category: VaultCategory): VaultFolder {
        VaultSessionManager.requireUnlocked()
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "نام پوشه نمی‌تواند خالی باشد." }
        require(cleanName.length <= 60) { "نام پوشه حداکثر می‌تواند ۶۰ نویسه باشد." }

        val now = System.currentTimeMillis()
        val cv = ContentValues().apply {
            put("name", cleanName)
            put("category_code", category.code)
            put("created_at", now)
            put("updated_at", now)
        }
        val id = dbWritable().insertOrThrow("vault_folders", null, cv)
        return VaultFolder(id, cleanName, category.code, now, now, 0)
    }

    fun renameFolder(folderId: Long, newName: String) {
        VaultSessionManager.requireUnlocked()
        val cleanName = newName.trim()
        require(cleanName.isNotEmpty()) { "نام پوشه نمی‌تواند خالی باشد." }
        require(cleanName.length <= 60) { "نام پوشه حداکثر می‌تواند ۶۰ نویسه باشد." }
        val cv = ContentValues().apply {
            put("name", cleanName)
            put("updated_at", System.currentTimeMillis())
        }
        dbWritable().update("vault_folders", cv, "id = ?", arrayOf(folderId.toString()))
    }

    fun deleteFolder(folderId: Long) {
        VaultSessionManager.requireUnlocked()
        val db = dbWritable()
        db.beginTransaction()
        try {
            val cv = ContentValues().apply {
                putNull("folder_id")
                put("updated_at", System.currentTimeMillis())
            }
            db.update("vault_documents", cv, "folder_id = ?", arrayOf(folderId.toString()))
            db.delete("vault_folders", "id = ?", arrayOf(folderId.toString()))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getDocuments(
        categoryCode: String? = null,
        folderId: Long? = null,
        searchQuery: String = "",
        sortOption: VaultSortOption = VaultSortOption.DATE_DESC,
        includeTrashedOnly: Boolean = false
    ): List<VaultDocument> {
        VaultSessionManager.requireUnlocked()

        val where = mutableListOf<String>()
        val args = mutableListOf<String>()

        where += if (includeTrashedOnly) "d.is_trashed = 1" else "d.is_trashed = 0"

        if (!includeTrashedOnly && !categoryCode.isNullOrBlank()) {
            where += "d.category_code = ?"
            args += categoryCode
        }
        if (!includeTrashedOnly && folderId != null) {
            where += "d.folder_id = ?"
            args += folderId.toString()
        }

        val trimmedQuery = searchQuery.trim()
        if (trimmedQuery.isNotEmpty()) {
            val pattern = "%$trimmedQuery%"
            where += "(d.title LIKE ? OR d.original_file_name LIKE ? OR d.notes LIKE ? OR COALESCE(f.name, '') LIKE ?)"
            args += pattern
            args += pattern
            args += pattern
            args += pattern
        }

        val orderBy = when (sortOption) {
            VaultSortOption.DATE_DESC -> "d.created_at DESC, d.id DESC"
            VaultSortOption.DATE_ASC -> "d.created_at ASC, d.id ASC"
            VaultSortOption.NAME_ASC -> "d.title COLLATE NOCASE ASC"
            VaultSortOption.NAME_DESC -> "d.title COLLATE NOCASE DESC"
            VaultSortOption.SIZE_DESC -> "d.stored_encrypted_size DESC"
            VaultSortOption.SIZE_ASC -> "d.stored_encrypted_size ASC"
            VaultSortOption.CATEGORY -> "d.category_code ASC, d.title COLLATE NOCASE ASC"
        }

        val sql = """
            SELECT d.id, d.title, d.original_file_name, d.category_code, d.folder_id, f.name,
                   d.notes, d.encrypted_file_name, d.stored_encrypted_size, d.original_plain_size,
                   d.page_count, d.default_rotation, d.sha256_hex, d.created_at, d.updated_at,
                   d.last_viewed_at, d.is_trashed, d.trashed_at
            FROM vault_documents d
            LEFT JOIN vault_folders f ON f.id = d.folder_id
            WHERE ${where.joinToString(" AND ")}
            ORDER BY $orderBy
        """.trimIndent()

        val out = mutableListOf<VaultDocument>()
        dbReadable().rawQuery(sql, args.toTypedArray()).use { c ->
            while (c.moveToNext()) {
                out += mapDocument(c)
            }
        }
        return out
    }

    fun getDocumentById(documentId: Long): VaultDocument? {
        VaultSessionManager.requireUnlocked()
        val sql = """
            SELECT d.id, d.title, d.original_file_name, d.category_code, d.folder_id, f.name,
                   d.notes, d.encrypted_file_name, d.stored_encrypted_size, d.original_plain_size,
                   d.page_count, d.default_rotation, d.sha256_hex, d.created_at, d.updated_at,
                   d.last_viewed_at, d.is_trashed, d.trashed_at
            FROM vault_documents d
            LEFT JOIN vault_folders f ON f.id = d.folder_id
            WHERE d.id = ?
            LIMIT 1
        """.trimIndent()
        dbReadable().rawQuery(sql, arrayOf(documentId.toString())).use { c ->
            return if (c.moveToFirst()) mapDocument(c) else null
        }
    }

    fun getCategoryCounts(): Map<String, Int> {
        VaultSessionManager.requireUnlocked()
        val counts = mutableMapOf<String, Int>()
        dbReadable().rawQuery(
            "SELECT category_code, COUNT(*) FROM vault_documents WHERE is_trashed = 0 GROUP BY category_code",
            null
        ).use { c ->
            while (c.moveToNext()) {
                counts[c.getString(0)] = c.getInt(1)
            }
        }
        return counts
    }

    fun importPdfFromUri(
        uri: Uri,
        category: VaultCategory,
        folderId: Long? = null,
        customTitle: String? = null,
        notes: String = ""
    ): VaultDocument {
        VaultSessionManager.requireUnlocked()
        val displayName = resolveDisplayName(uri) ?: "سند_${System.currentTimeMillis()}.pdf"
        val cleanTitle = customTitle?.trim()?.takeIf { it.isNotEmpty() }
            ?: displayName.removeSuffix(".pdf").removeSuffix(".PDF").trim().ifBlank { "سند PDF" }

        val snapshotBefore = quotaManager.getSnapshot()
        if (snapshotBefore.isFull) {
            quotaManager.requireCapacity(1L)
        }

        val stagingFile = File(
            VaultSessionManager.getStagingCacheDir(appContext),
            "import_${UUID.randomUUID()}.pdf"
        )
        try {
            val maxAllowedPlainRead = snapshotBefore.availableBytes + 64L * 1024L
            var copied = 0L
            val input = appContext.contentResolver.openInputStream(uri)
                ?: throw VaultInvalidPdfException("امکان خواندن فایل انتخاب‌شده وجود ندارد.")
            input.use { stream ->
                FileOutputStream(stagingFile).buffered(64 * 1024).use { out ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        copied += read
                        if (copied > maxAllowedPlainRead) {
                            quotaManager.requireCapacity(VaultCryptoManager.estimateEncryptedSize(copied))
                        }
                        out.write(buffer, 0, read)
                    }
                    out.flush()
                }
            }
            if (copied < 8L) {
                throw VaultInvalidPdfException("فایل انتخاب‌شده خالی یا نامعتبر است.")
            }
            return commitPlainPdfToVault(
                stagingPdf = stagingFile,
                title = cleanTitle,
                originalFileName = displayName,
                category = category,
                folderId = folderId,
                notes = notes
            )
        } finally {
            VaultCryptoManager.secureDelete(stagingFile)
        }
    }

    fun importImagesAsPdf(
        imageUris: List<Uri>,
        title: String,
        category: VaultCategory,
        folderId: Long? = null,
        notes: String = ""
    ): VaultDocument {
        VaultSessionManager.requireUnlocked()
        require(imageUris.isNotEmpty()) { "حداقل یک تصویر انتخاب کنید." }

        val snapshotBefore = quotaManager.getSnapshot()
        if (snapshotBefore.isFull) {
            quotaManager.requireCapacity(1L)
        }

        val cleanTitle = title.trim().ifBlank { "سند تصویری" }
        val stagingFile = File(
            VaultSessionManager.getStagingCacheDir(appContext),
            "img2pdf_${UUID.randomUUID()}.pdf"
        )
        val pdfDocument = PdfDocument()
        var pagesAdded = 0
        try {
            imageUris.forEachIndexed { index, uri ->
                val bitmap = decodeScaledBitmapWithExif(uri, maxEdgePx = 2048)
                    ?: return@forEachIndexed
                try {
                    val isLandscape = bitmap.width > bitmap.height
                    val pageWidth = if (isLandscape) 842 else 595
                    val pageHeight = if (isLandscape) 595 else 842
                    val margin = 20f

                    val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, index + 1).create()
                    val page = pdfDocument.startPage(pageInfo)
                    try {
                        val canvas = page.canvas
                        canvas.drawColor(Color.WHITE)

                        val availW = pageWidth - margin * 2f
                        val availH = pageHeight - margin * 2f
                        val scale = minOf(availW / bitmap.width.toFloat(), availH / bitmap.height.toFloat())
                        val drawW = bitmap.width * scale
                        val drawH = bitmap.height * scale
                        val left = (pageWidth - drawW) / 2f
                        val top = (pageHeight - drawH) / 2f
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                        canvas.drawBitmap(bitmap, null, RectF(left, top, left + drawW, top + drawH), paint)
                    } finally {
                        pdfDocument.finishPage(page)
                    }
                    pagesAdded++
                } finally {
                    bitmap.recycle()
                }
            }
            if (pagesAdded == 0) {
                throw VaultInvalidPdfException("هیچ‌یک از تصاویر انتخاب‌شده قابل پردازش نبودند.")
            }
            FileOutputStream(stagingFile).use { out ->
                pdfDocument.writeTo(out)
                out.flush()
            }
        } finally {
            pdfDocument.close()
        }

        return try {
            commitPlainPdfToVault(
                stagingPdf = stagingFile,
                title = cleanTitle,
                originalFileName = "$cleanTitle.pdf",
                category = category,
                folderId = folderId,
                notes = notes
            )
        } finally {
            VaultCryptoManager.secureDelete(stagingFile)
        }
    }

    private fun commitPlainPdfToVault(
        stagingPdf: File,
        title: String,
        originalFileName: String,
        category: VaultCategory,
        folderId: Long?,
        notes: String
    ): VaultDocument {
        // بررسی سرآیند %PDF-
        val header = ByteArray(5)
        FileInputStream(stagingPdf).use { it.read(header) }
        val isPdfHeader = header.decodeToString() == "%PDF-"
        if (!isPdfHeader) {
            throw VaultInvalidPdfException("فایل انتخاب‌شده یک سند PDF معتبر نیست.")
        }

        // اعتبارسنجی ساختار PDF و شمارش صفحات
        val pageCount = try {
            ParcelFileDescriptor.open(stagingPdf, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer -> renderer.pageCount }
            }
        } catch (t: Throwable) {
            throw VaultInvalidPdfException(
                "این فایل PDF آسیب‌دیده، رمزدار یا پشتیبانی‌نشده است.",
                t
            )
        }
        if (pageCount <= 0) {
            throw VaultInvalidPdfException("سند PDF انتخاب‌شده هیچ صفحه‌ای ندارد.")
        }

        val plainSize = stagingPdf.length()
        val estimatedEncrypted = VaultCryptoManager.estimateEncryptedSize(plainSize)
        quotaManager.requireCapacity(estimatedEncrypted)

        val sha256 = VaultCryptoManager.sha256Hex(stagingPdf)
        val encryptedName = "${UUID.randomUUID()}.enc"
        val tmpBlob = File(blobsDir(), "$encryptedName.tmp")
        val finalBlob = File(blobsDir(), encryptedName)

        val encryptedSize = VaultCryptoManager.encryptFileWithMasterKey(stagingPdf, tmpBlob)
        try {
            // بررسی دقیق حجم واقعی فایل رمزنگاری‌شده روی دیسک
            quotaManager.requireCapacity(encryptedSize)
            if (!tmpBlob.renameTo(finalBlob)) {
                tmpBlob.copyTo(finalBlob, overwrite = true)
                tmpBlob.delete()
            }

            val now = System.currentTimeMillis()
            val db = dbWritable()
            val docId: Long
            db.beginTransaction()
            try {
                val cv = ContentValues().apply {
                    put("title", title.trim().take(120))
                    put("original_file_name", originalFileName.trim().take(180))
                    put("category_code", category.code)
                    if (folderId != null) put("folder_id", folderId) else putNull("folder_id")
                    put("notes", notes.trim().take(1000))
                    put("encrypted_file_name", encryptedName)
                    put("stored_encrypted_size", encryptedSize)
                    put("original_plain_size", plainSize)
                    put("page_count", pageCount)
                    put("default_rotation", 0)
                    put("sha256_hex", sha256)
                    put("created_at", now)
                    put("updated_at", now)
                    put("last_viewed_at", 0L)
                    put("is_trashed", 0)
                    put("trashed_at", 0L)
                }
                docId = db.insertOrThrow("vault_documents", null, cv)
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            return getDocumentById(docId) ?: error("خطا در خواندن سند ذخیره‌شده.")
        } catch (t: Throwable) {
            tmpBlob.delete()
            finalBlob.delete()
            throw t
        }
    }

    fun updateDocumentMetadata(
        documentId: Long,
        title: String,
        category: VaultCategory,
        folderId: Long?,
        notes: String
    ) {
        VaultSessionManager.requireUnlocked()
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "عنوان سند نمی‌تواند خالی باشد." }
        val cv = ContentValues().apply {
            put("title", cleanTitle.take(120))
            put("category_code", category.code)
            if (folderId != null) put("folder_id", folderId) else putNull("folder_id")
            put("notes", notes.trim().take(1000))
            put("updated_at", System.currentTimeMillis())
        }
        dbWritable().update("vault_documents", cv, "id = ?", arrayOf(documentId.toString()))
    }

    fun moveDocuments(documentIds: Collection<Long>, category: VaultCategory, folderId: Long?) {
        VaultSessionManager.requireUnlocked()
        if (documentIds.isEmpty()) return
        val db = dbWritable()
        val now = System.currentTimeMillis()
        db.beginTransaction()
        try {
            documentIds.forEach { id ->
                val cv = ContentValues().apply {
                    put("category_code", category.code)
                    if (folderId != null) put("folder_id", folderId) else putNull("folder_id")
                    put("updated_at", now)
                }
                db.update("vault_documents", cv, "id = ?", arrayOf(id.toString()))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun updateDocumentRotation(documentId: Long, rotationDegrees: Int) {
        VaultSessionManager.requireUnlocked()
        val normalized = ((rotationDegrees % 360) + 360) % 360
        val safeRotation = when (normalized) {
            90, 180, 270 -> normalized
            else -> 0
        }
        val cv = ContentValues().apply {
            put("default_rotation", safeRotation)
            put("updated_at", System.currentTimeMillis())
        }
        dbWritable().update("vault_documents", cv, "id = ?", arrayOf(documentId.toString()))
    }

    fun moveToTrash(documentIds: Collection<Long>) {
        VaultSessionManager.requireUnlocked()
        if (documentIds.isEmpty()) return
        val db = dbWritable()
        val now = System.currentTimeMillis()
        db.beginTransaction()
        try {
            documentIds.forEach { id ->
                val cv = ContentValues().apply {
                    put("is_trashed", 1)
                    put("trashed_at", now)
                    put("updated_at", now)
                }
                db.update("vault_documents", cv, "id = ?", arrayOf(id.toString()))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun restoreFromTrash(documentIds: Collection<Long>) {
        VaultSessionManager.requireUnlocked()
        if (documentIds.isEmpty()) return
        val db = dbWritable()
        val now = System.currentTimeMillis()
        db.beginTransaction()
        try {
            documentIds.forEach { id ->
                val cv = ContentValues().apply {
                    put("is_trashed", 0)
                    put("trashed_at", 0L)
                    put("updated_at", now)
                }
                db.update("vault_documents", cv, "id = ?", arrayOf(id.toString()))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deletePermanently(documentIds: Collection<Long>) {
        VaultSessionManager.requireUnlocked()
        if (documentIds.isEmpty()) return
        val blobsToDelete = mutableListOf<File>()
        val db = dbWritable()
        db.beginTransaction()
        try {
            documentIds.forEach { id ->
                db.rawQuery(
                    "SELECT encrypted_file_name FROM vault_documents WHERE id = ?",
                    arrayOf(id.toString())
                ).use { c ->
                    if (c.moveToFirst()) {
                        val name = c.getString(0)
                        blobsToDelete += safeBlobFile(name)
                    }
                }
                db.delete("vault_documents", "id = ?", arrayOf(id.toString()))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        blobsToDelete.forEach { VaultCryptoManager.secureDelete(it) }
    }

    fun emptyTrash() {
        VaultSessionManager.requireUnlocked()
        val trashedIds = getDocuments(includeTrashedOnly = true).map { it.id }
        deletePermanently(trashedIds)
    }

    /**
     * رمزگشایی سند در یک فایل موقت ایزوله در cacheDir/vault_view فقط برای نمایشگر داخلی یا چاپگر.
     * این فایل با بستن نمایشگر یا قفل شدن گاوصندوق به‌صورت امن پاک‌سازی می‌شود.
     */
    fun prepareDecryptedViewFile(documentId: Long): Pair<VaultDocument, File> {
        VaultSessionManager.requireUnlocked()
        val doc = getDocumentById(documentId)
            ?: throw VaultCorruptionException("سند در پایگاه داده گاوصندوق یافت نشد.")
        val blobFile = safeBlobFile(doc.encryptedFileName)
        val viewDir = VaultSessionManager.getViewCacheDir(appContext)
        val tempPdf = File(viewDir, "view_${doc.id}_${UUID.randomUUID()}.pdf")
        VaultCryptoManager.decryptFileWithMasterKey(blobFile, tempPdf)

        val cv = ContentValues().apply { put("last_viewed_at", System.currentTimeMillis()) }
        dbWritable().update("vault_documents", cv, "id = ?", arrayOf(doc.id.toString()))
        return doc to tempPdf
    }

    /**
     * آماده‌سازی URI امن FileProvider در مسیر اختصاصی cacheDir/vault_share برای اشتراک‌گذاری
     * موقت با مجوز فقط-خواندنی. فایل‌های رمزنگاری‌شده اصلی هیچ‌گاه در معرض دید قرار نمی‌گیرند.
     */
    fun prepareSecureShareUri(documentId: Long): Pair<Uri, String> {
        VaultSessionManager.requireUnlocked()
        VaultSessionManager.cleanupShareCache(appContext)
        val doc = getDocumentById(documentId)
            ?: throw VaultCorruptionException("سند در پایگاه داده گاوصندوق یافت نشد.")
        val blobFile = safeBlobFile(doc.encryptedFileName)
        val shareDir = VaultSessionManager.getShareCacheDir(appContext)
        val safeBase = doc.title.replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").take(40).ifBlank { "document" }
        val shareFileName = "${safeBase}_${UUID.randomUUID().toString().take(8)}.pdf"
        val shareFile = File(shareDir, shareFileName)
        VaultCryptoManager.decryptFileWithMasterKey(blobFile, shareFile)

        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            shareFile
        )
        return uri to "${doc.title.ifBlank { "سند محرمانه" }}.pdf"
    }

    fun cleanupEphemeralCaches() {
        VaultSessionManager.cleanupViewCache(appContext)
        VaultSessionManager.cleanupStagingCache(appContext)
        VaultSessionManager.cleanupShareCache(appContext)
        quotaManager.cleanupTempFiles()
    }

    /** جلوگیری از خروج از مسیر مجاز blobs/ (Path Traversal Protection). */
    private fun safeBlobFile(encryptedFileName: String): File {
        val baseDir = blobsDir()
        val canonicalBase = baseDir.canonicalPath + File.separator
        val candidate = File(baseDir, encryptedFileName)
        require(candidate.canonicalPath.startsWith(canonicalBase)) {
            "مسیر فایل گاوصندوق معتبر نیست."
        }
        return candidate
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    private fun decodeScaledBitmapWithExif(uri: Uri, maxEdgePx: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        appContext.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        } ?: return null
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        var sampleSize = 1
        while (
            (boundsOpts.outWidth / sampleSize) > maxEdgePx ||
            (boundsOpts.outHeight / sampleSize) > maxEdgePx
        ) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val decoded = appContext.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val orientation = runCatching {
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return decoded
        }

        return try {
            val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            if (rotated != decoded) decoded.recycle()
            rotated
        } catch (_: Throwable) {
            decoded
        }
    }

    private fun mapDocument(c: android.database.Cursor): VaultDocument = VaultDocument(
        id = c.getLong(0),
        title = c.getString(1),
        originalFileName = c.getString(2),
        categoryCode = c.getString(3),
        folderId = if (c.isNull(4)) null else c.getLong(4),
        folderName = if (c.isNull(5)) null else c.getString(5),
        notes = c.getString(6),
        encryptedFileName = c.getString(7),
        storedEncryptedSizeBytes = c.getLong(8),
        originalPlainSizeBytes = c.getLong(9),
        pageCount = c.getInt(10),
        defaultRotationDegrees = c.getInt(11),
        sha256Hex = c.getString(12),
        createdAt = c.getLong(13),
        updatedAt = c.getLong(14),
        lastViewedAt = c.getLong(15),
        isTrashed = c.getInt(16) == 1,
        trashedAt = c.getLong(17)
    )
}
