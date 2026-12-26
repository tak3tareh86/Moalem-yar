package ir.moalemyar.app

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import ir.moalemyar.app.data.local.BackupProgress
import ir.moalemyar.app.data.local.ChunkedGcmInputStream
import ir.moalemyar.app.data.local.ChunkedGcmOutputStream
import ir.moalemyar.app.data.local.DocumentBrandingRepository
import ir.moalemyar.app.data.local.DocumentBrandingSettings
import ir.moalemyar.app.data.local.DocumentVisualPreset
import ir.moalemyar.app.data.local.LocalAppLock
import ir.moalemyar.app.data.local.LocalBackupAndSecurity
import ir.moalemyar.app.data.local.MoalemYarDatabase
import ir.moalemyar.app.vault.core.VaultCryptoManager
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupAndRestoreRobolectricTest {

    private lateinit var context: Context
    private lateinit var backup: LocalBackupAndSecurity
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        tempDir = File(context.cacheDir, "backup_test_${System.nanoTime()}").apply { mkdirs() }
        MoalemYarDatabase.closeInstance()
        context.deleteDatabase("moalem_yar_local.db")
        context.getSharedPreferences("moalemyar_doc_branding", Context.MODE_PRIVATE).edit().clear().commit()
        backup = LocalBackupAndSecurity(context)
    }

    @After
    fun tearDown() {
        MoalemYarDatabase.closeInstance()
        context.deleteDatabase("moalem_yar_local.db")
        context.getSharedPreferences("moalemyar_doc_branding", Context.MODE_PRIVATE).edit().clear().commit()
        File(context.filesDir, "student_photos").deleteRecursively()
        File(context.filesDir, "student_dossier_docs").deleteRecursively()
        File(context.filesDir, "calendar_docs").deleteRecursively()
        File(context.filesDir, "studio_assets").deleteRecursively()
        File(context.filesDir, "branding").deleteRecursively()
        tempDir.deleteRecursively()
    }

    private fun seedLiveData(classTitle: String = "پنجم الف", includeLargePhoto: Boolean = false): ByteArray {
        val db = MoalemYarDatabase.getInstance(context).writableDatabase
        val now = System.currentTimeMillis()
        val classId = db.insert(
            "classes",
            null,
            ContentValues().apply {
                put("title", classTitle)
                put("grade", "پنجم")
                put("school_year", "۱۴۰۵-۱۴۰۶")
                put("created_at", now)
            }
        )
        db.insert(
            "students",
            null,
            ContentValues().apply {
                put("class_id", classId)
                put("first_name", "علی")
                put("last_name", "احمدی")
                put("created_at", now)
            }
        )
        val photoBytes = if (includeLargePhoto) {
            ByteArray(1_300_000) { idx -> ((idx * 31 + 7) % 251).toByte() }
        } else {
            "small-photo-content".toByteArray(Charsets.UTF_8)
        }
        File(context.filesDir, "student_photos").apply { mkdirs() }.let {
            File(it, "stu_1.jpg").writeBytes(photoBytes)
        }
        File(context.filesDir, "student_dossier_docs").apply { mkdirs() }.let {
            File(it, "doc_1.pdf").writeText("dossier-pdf-bytes")
        }
        File(context.filesDir, "calendar_docs").apply { mkdirs() }.let {
            File(it, "cal_1.pdf").writeText("calendar-pdf-bytes")
        }
        File(context.filesDir, "studio_assets").apply { mkdirs() }.let {
            File(it, "asset_1.png").writeText("studio-asset-bytes")
        }
        File(context.filesDir, "branding").apply { mkdirs() }.let {
            File(it, "school_logo.png").writeText("branding-logo-bytes")
        }
        DocumentBrandingRepository.save(
            context,
            DocumentBrandingSettings(
                schoolName = "دبستان نمونه شهید بهشتی",
                teacherName = "مریم کریمی",
                visualPreset = DocumentVisualPreset.MODERN_BLUE,
                footerText = "یادداشت اختصاصی معلم"
            )
        )
        return photoBytes
    }

    private fun readFirstClassTitle(): String? {
        val db = MoalemYarDatabase.getInstance(context).readableDatabase
        return db.rawQuery("SELECT title FROM classes LIMIT 1", null).use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }

    private fun buildLegacyMyb1File(target: File, passphrase: CharArray, extraEntryName: String? = null) {
        val dbFile = context.getDatabasePath("moalem_yar_local.db")
        val salt = ByteArray(16).also(SecureRandom()::nextBytes)
        val iv = ByteArray(12).also(SecureRandom()::nextBytes)
        val spec = PBEKeySpec(passphrase, salt, 160_000, 256)
        val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        val keySpec = SecretKeySpec(keyBytes, "AES")

        val zipBytes = ByteArrayOutputStream().use { bos ->
            ZipOutputStream(bos).use { zip ->
                zip.putNextEntry(ZipEntry("database.db"))
                zip.write(dbFile.readBytes())
                zip.closeEntry()
                zip.putNextEntry(ZipEntry("student_photos/legacy.jpg"))
                zip.write("legacy-photo".toByteArray(Charsets.UTF_8))
                zip.closeEntry()
                if (extraEntryName != null) {
                    zip.putNextEntry(ZipEntry(extraEntryName))
                    zip.write("malicious".toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                }
            }
            bos.toByteArray()
        }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(128, iv))
        }
        val enc = cipher.doFinal(zipBytes)
        DataOutputStream(FileOutputStream(target)).use { out ->
            out.write(LocalBackupAndSecurity.MAGIC_V1)
            out.write(salt)
            out.write(iv)
            out.write(enc)
        }
    }

    @Test
    fun chunkedGcmStreamRoundTripAndTamperAndTruncateDetection() {
        val keyBytes = ByteArray(32) { it.toByte() }
        val key = SecretKeySpec(keyBytes, "AES")
        val magic = byteArrayOf('T'.code.toByte(), 'E'.code.toByte(), 'S'.code.toByte(), 'T'.code.toByte())
        val payload = ByteArray(1_300_000) { idx -> ((idx * 17 + 3) % 256).toByte() }

        val encrypted = ByteArrayOutputStream().use { bos ->
            ChunkedGcmOutputStream(bos, key, magic, version = 2).use { out ->
                out.write(payload)
            }
            bos.toByteArray()
        }

        // Round-trip
        val decrypted = ChunkedGcmInputStream(ByteArrayInputStream(encrypted), key, magic, expectedVersion = 2).use { input ->
            val out = input.readBytes()
            input.verifyFinalChunkRead()
            out
        }
        assertArrayEquals(payload, decrypted)

        // Tamper one byte in encrypted chunk
        val tampered = encrypted.copyOf()
        tampered[tampered.size / 2] = (tampered[tampered.size / 2].toInt() xor 0xFF).toByte()
        try {
            ChunkedGcmInputStream(ByteArrayInputStream(tampered), key, magic, expectedVersion = 2).use {
                it.readBytes()
            }
            fail("Expected tampered chunked stream to fail")
        } catch (_: IOException) {
            // Expected
        }

        // Truncated stream
        val truncated = encrypted.copyOf(encrypted.size - 100)
        try {
            ChunkedGcmInputStream(ByteArrayInputStream(truncated), key, magic, expectedVersion = 2).use {
                it.readBytes()
            }
            fail("Expected truncated chunked stream to fail")
        } catch (_: IOException) {
            // Expected
        }
    }

    @Test
    fun myb2MultiChunkExportWipeAndRestoreRoundTrip() {
        val expectedPhoto = seedLiveData(classTitle = "ششم امید", includeLargePhoto = true)
        val backupFile = File(tempDir, "full_backup.myb")
        val exportEvents = mutableListOf<BackupProgress>()
        val restoreEvents = mutableListOf<BackupProgress>()

        backup.exportEncrypted(Uri.fromFile(backupFile), "StrongPass!123".toCharArray()) {
            exportEvents += it
        }
        assertTrue(backupFile.exists())
        assertTrue(backupFile.length() > 1_300_000L)
        assertTrue(exportEvents.isNotEmpty())

        // Wipe everything completely
        backup.resetAppToFactoryState(LocalAppLock(context))
        assertEquals(null, readFirstClassTitle())
        assertFalse(File(context.filesDir, "student_photos/stu_1.jpg").exists())
        assertFalse(File(context.filesDir, "branding/school_logo.png").exists())

        // Restore from MYB2 backup
        backup.restoreEncrypted(Uri.fromFile(backupFile), "StrongPass!123".toCharArray()) {
            restoreEvents += it
        }
        assertTrue(restoreEvents.isNotEmpty())
        assertEquals("ششم امید", readFirstClassTitle())
        assertArrayEquals(expectedPhoto, File(context.filesDir, "student_photos/stu_1.jpg").readBytes())
        assertEquals("dossier-pdf-bytes", File(context.filesDir, "student_dossier_docs/doc_1.pdf").readText())
        assertEquals("calendar-pdf-bytes", File(context.filesDir, "calendar_docs/cal_1.pdf").readText())
        assertEquals("studio-asset-bytes", File(context.filesDir, "studio_assets/asset_1.png").readText())
        assertEquals("branding-logo-bytes", File(context.filesDir, "branding/school_logo.png").readText())

        val restoredBranding = DocumentBrandingRepository.load(context)
        assertEquals("دبستان نمونه شهید بهشتی", restoredBranding.schoolName)
        assertEquals("مریم کریمی", restoredBranding.teacherName)
        assertEquals(DocumentVisualPreset.MODERN_BLUE, restoredBranding.visualPreset)
        assertEquals("یادداشت اختصاصی معلم", restoredBranding.footerText)
    }

    @Test
    fun legacyMyb1BackupRestoresCleanly() {
        seedLiveData(classTitle = "چهارم بهار")
        val legacyFile = File(tempDir, "legacy.myb")
        buildLegacyMyb1File(legacyFile, "LegacyPass123".toCharArray())

        backup.resetAppToFactoryState(LocalAppLock(context))
        assertEquals(null, readFirstClassTitle())

        backup.restoreEncrypted(Uri.fromFile(legacyFile), "LegacyPass123".toCharArray())
        assertEquals("چهارم بهار", readFirstClassTitle())
        assertEquals("legacy-photo", File(context.filesDir, "student_photos/legacy.jpg").readText())
    }

    @Test
    fun wrongPassphraseAndCorruptedBackupKeepLiveDataIntact() {
        seedLiveData(classTitle = "سوم دانش")
        val backupFile = File(tempDir, "valid.myb")
        backup.exportEncrypted(Uri.fromFile(backupFile), "CorrectPass99".toCharArray())

        // Wrong passphrase
        try {
            backup.restoreEncrypted(Uri.fromFile(backupFile), "WrongPass999".toCharArray())
            fail("Expected restore with wrong passphrase to fail")
        } catch (_: Throwable) {
            // Expected
        }
        assertEquals("سوم دانش", readFirstClassTitle())
        assertTrue(File(context.filesDir, "student_photos/stu_1.jpg").exists())

        // Truncated backup
        val truncatedFile = File(tempDir, "truncated.myb")
        val bytes = backupFile.readBytes()
        truncatedFile.writeBytes(bytes.copyOf(bytes.size / 2))
        try {
            backup.restoreEncrypted(Uri.fromFile(truncatedFile), "CorrectPass99".toCharArray())
            fail("Expected restore with truncated backup to fail")
        } catch (_: Throwable) {
            // Expected
        }
        assertEquals("سوم دانش", readFirstClassTitle())
        assertTrue(File(context.filesDir, "student_photos/stu_1.jpg").exists())
    }

    @Test
    fun zipSlipEntryIsRejectedAndLiveDataRemainsSafe() {
        seedLiveData(classTitle = "دوم تلاش")
        val evilFile = File(tempDir, "zip_slip.myb")
        buildLegacyMyb1File(evilFile, "SafePass1234".toCharArray(), extraEntryName = "../evil.txt")

        try {
            backup.restoreEncrypted(Uri.fromFile(evilFile), "SafePass1234".toCharArray())
            fail("Expected zip-slip backup to be rejected")
        } catch (_: Throwable) {
            // Expected
        }
        assertEquals("دوم تلاش", readFirstClassTitle())
        assertFalse(File(context.filesDir, "evil.txt").exists())
    }

    @Test
    fun vaultStreamingCryptoIsWireCompatibleWithLegacyVaultMethods() {
        val sample = ByteArray(180_000) { idx -> ((idx * 13 + 5) % 256).toByte() }
        val pass = "VaultPass!2026".toCharArray()

        // New streaming encrypt -> Legacy decrypt
        val encByNew = ByteArrayOutputStream().use { bos ->
            VaultCryptoManager.openPassphraseEncryptStream(bos, pass).use { out ->
                out.write(sample)
            }
            bos.toByteArray()
        }
        val decByLegacy = ByteArrayOutputStream().use { bos ->
            VaultCryptoManager.decryptStreamWithPassphrase(ByteArrayInputStream(encByNew), bos, pass)
            bos.toByteArray()
        }
        assertArrayEquals(sample, decByLegacy)

        // Legacy encrypt -> New streaming decrypt
        val encByLegacy = ByteArrayOutputStream().use { bos ->
            VaultCryptoManager.encryptStreamWithPassphrase(ByteArrayInputStream(sample), bos, pass)
            bos.toByteArray()
        }
        val decByNew = VaultCryptoManager.openPassphraseDecryptStream(ByteArrayInputStream(encByLegacy), pass).use { input ->
            val out = input.readBytes()
            input.verifyFinalChunkRead()
            out
        }
        assertArrayEquals(sample, decByNew)
    }
}
