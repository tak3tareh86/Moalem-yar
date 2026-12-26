package ir.moalemyar.app.data.local

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import ir.moalemyar.app.ui.theme.toPersianDigits
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale

/**
 * مدیریت کامل و کاملاً ایزوله فایل‌های تصویری و اسناد PDF مرجع استودیو در `filesDir/studio_assets`.
 * کاملاً جدا از گاوصندوق اسناد (`secure_vault`)؛ بدون نیاز به دسترسی حافظه سراسری (سازگار با Photo Picker و OpenDocument).
 */
object StudioAssetsManager {
    private const val STUDIO_ASSETS_DIR = "studio_assets"
    private const val MAX_IMAGE_BYTES = 16L * 1024L * 1024L
    private const val MAX_PDF_BYTES = 25L * 1024L * 1024L

    fun rootDir(context: Context): File =
        File(context.applicationContext.filesDir, STUDIO_ASSETS_DIR).apply { mkdirs() }

    private fun ensureSafeChild(root: File, candidate: File): File {
        val rootPath = root.canonicalPath + File.separator
        val candPath = candidate.canonicalPath
        require(candPath.startsWith(rootPath)) { "مسیر فایل استودیو مجاز نیست." }
        return candidate
    }

    fun resolveStoredFile(context: Context, filePath: String): File? {
        if (filePath.isBlank()) return null
        return runCatching {
            val file = File(filePath)
            ensureSafeChild(rootDir(context), file)
        }.getOrNull()?.takeIf { it.exists() && it.isFile }
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun queryDisplayName(context: Context, uri: Uri, fallback: String): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()?.trim().orEmpty().ifBlank { fallback }
    }

    private fun readUriBounded(context: Context, uri: Uri, maxBytes: Long): ByteArray {
        val stream = context.contentResolver.openInputStream(uri)
            ?: error("امکان خواندن فایل انتخاب‌شده وجود ندارد.")
        return stream.use { input ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0L
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                require(total <= maxBytes) {
                    "حجم فایل انتخاب‌شده از حد مجاز (${(maxBytes / (1024 * 1024)).toInt()} مگابایت) بیشتر است."
                }
                out.write(buf, 0, read)
            }
            out.toByteArray()
        }
    }

    fun importImageFromUri(context: Context, uri: Uri, maxSidePx: Int = 1800): StudioAssetRecord {
        val rawBytes = readUriBounded(context, uri, MAX_IMAGE_BYTES)
        require(isValidImageBytes(rawBytes)) { "فایل انتخاب‌شده یک تصویر معتبر (JPEG/PNG/WebP) نیست." }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "رمزگشایی تصویر انجام نشد." }

        var sample = 1
        while (bounds.outWidth / sample > maxSidePx || bounds.outHeight / sample > maxSidePx) {
            sample *= 2
        }
        val decoded = BitmapFactory.decodeByteArray(
            rawBytes,
            0,
            rawBytes.size,
            BitmapFactory.Options().apply { inSampleSize = sample.coerceAtLeast(1) }
        ) ?: error("ساخت پیش‌نمایش تصویر ناموفق بود.")

        val finalBytes: ByteArray
        val finalW: Int
        val finalH: Int
        val mime: String
        val ext: String
        try {
            val scale = minOf(maxSidePx.toFloat() / decoded.width, maxSidePx.toFloat() / decoded.height, 1f)
            val scaled = if (scale < 0.99f) {
                val m = Matrix().apply { postScale(scale, scale) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, m, true)
            } else {
                decoded
            }
            try {
                finalW = scaled.width
                finalH = scaled.height
                val isPng = bounds.outMimeType?.contains("png", ignoreCase = true) == true
                mime = if (isPng) "image/png" else "image/jpeg"
                ext = if (isPng) "png" else "jpg"
                finalBytes = ByteArrayOutputStream().use { out ->
                    scaled.compress(
                        if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG,
                        90,
                        out
                    )
                    out.toByteArray()
                }
            } finally {
                if (scaled !== decoded) scaled.recycle()
            }
        } finally {
            decoded.recycle()
        }

        val name = queryDisplayName(context, uri, "studio_image.$ext")
        return storeDeduplicatedAsset(
            context = context,
            bytes = finalBytes,
            displayName = name,
            assetType = "image",
            mimeType = mime,
            ext = ext,
            widthPx = finalW,
            heightPx = finalH,
            rotationDegrees = 0
        )
    }

    /**
     * ذخیره تصویر ویرایش‌شده (برش و چرخش آفلاین) به صورت فایل مستقل و یکتا در استودیو.
     */
    fun saveEditedBitmapAsset(
        context: Context,
        sourceBitmap: Bitmap,
        displayName: String = "edited_image.png",
        rotationDegrees: Int = 0,
        cropLeftFrac: Float = 0f,
        cropTopFrac: Float = 0f,
        cropRightFrac: Float = 1f,
        cropBottomFrac: Float = 1f,
        maxSidePx: Int = 1600
    ): StudioAssetRecord {
        val l = (cropLeftFrac.coerceIn(0f, 0.95f) * sourceBitmap.width).toInt()
        val t = (cropTopFrac.coerceIn(0f, 0.95f) * sourceBitmap.height).toInt()
        val r = (cropRightFrac.coerceIn((l + 16f) / sourceBitmap.width.coerceAtLeast(1), 1f) * sourceBitmap.width).toInt()
            .coerceAtMost(sourceBitmap.width)
        val b = (cropBottomFrac.coerceIn((t + 16f) / sourceBitmap.height.coerceAtLeast(1), 1f) * sourceBitmap.height).toInt()
            .coerceAtMost(sourceBitmap.height)
        val w = (r - l).coerceAtLeast(1)
        val h = (b - t).coerceAtLeast(1)

        val normRot = ((rotationDegrees % 360) + 360) % 360
        val matrix = Matrix().apply {
            if (normRot != 0) postRotate(normRot.toFloat())
            val maxDim = maxOf(w, h)
            if (maxDim > maxSidePx) {
                val s = maxSidePx.toFloat() / maxDim.toFloat()
                postScale(s, s)
            }
        }
        val transformed = Bitmap.createBitmap(sourceBitmap, l, t, w, h, matrix, true)
        val outW = transformed.width.coerceAtLeast(1)
        val outH = transformed.height.coerceAtLeast(1)
        val finalBytes = try {
            ByteArrayOutputStream().use { out ->
                transformed.compress(Bitmap.CompressFormat.PNG, 95, out)
                out.toByteArray()
            }
        } finally {
            if (transformed !== sourceBitmap) transformed.recycle()
        }

        return storeDeduplicatedAsset(
            context = context,
            bytes = finalBytes,
            displayName = displayName,
            assetType = "image",
            mimeType = "image/png",
            ext = "png",
            widthPx = outW,
            heightPx = outH,
            rotationDegrees = 0
        )
    }

    /**
     * افزودن سند PDF مرجع بدون تغییر، بازنویسی یا تبدیل اجباری محتوای فایل اصلی.
     */
    fun importReferencePdfFromUri(context: Context, uri: Uri): StudioAssetRecord {
        val rawBytes = readUriBounded(context, uri, MAX_PDF_BYTES)
        require(isValidPdfBytes(rawBytes)) { "فایل انتخاب‌شده یک سند PDF معتبر نیست." }
        val name = queryDisplayName(context, uri, "reference_document.pdf")
        return storeDeduplicatedAsset(
            context = context,
            bytes = rawBytes,
            displayName = name,
            assetType = "pdf_reference",
            mimeType = "application/pdf",
            ext = "pdf",
            widthPx = 0,
            heightPx = 0,
            rotationDegrees = 0
        )
    }

    fun isValidImageBytes(bytes: ByteArray): Boolean {
        if (bytes.size < 12) return false
        val isJpeg = bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
        val isPng = bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() &&
            bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
        val isWebp = bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
            bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()
        return isJpeg || isPng || isWebp
    }

    fun isValidPdfBytes(bytes: ByteArray): Boolean {
        if (bytes.size < 8) return false
        val head = String(bytes, 0, minOf(bytes.size, 16), Charsets.US_ASCII)
        return head.contains("%PDF-")
    }

    private fun storeDeduplicatedAsset(
        context: Context,
        bytes: ByteArray,
        displayName: String,
        assetType: String,
        mimeType: String,
        ext: String,
        widthPx: Int,
        heightPx: Int,
        rotationDegrees: Int
    ): StudioAssetRecord {
        val db = MoalemYarDatabase.getInstance(context)
        val hash = sha256Hex(bytes)
        val existing = findAssetBySha256(db, hash, assetType)
        if (existing != null) {
            val existingFile = resolveStoredFile(context, existing.filePath)
            if (existingFile != null) {
                return existing
            }
        }

        val dir = rootDir(context)
        val fileName = "${assetType}_${hash.take(16)}.$ext"
        val destFile = ensureSafeChild(dir, File(dir, fileName))
        if (!destFile.exists()) {
            FileOutputStream(destFile).use { it.write(bytes) }
        }

        val now = System.currentTimeMillis()
        return if (existing != null) {
            db.update(
                "studio_assets",
                existing.id,
                LocalRecordFactory.values(
                    "file_path" to destFile.absolutePath,
                    "size_bytes" to destFile.length(),
                    "width_px" to widthPx,
                    "height_px" to heightPx
                )
            )
            existing.copy(filePath = destFile.absolutePath, sizeBytes = destFile.length(), widthPx = widthPx, heightPx = heightPx)
        } else {
            val id = db.insert(
                "studio_assets",
                LocalRecordFactory.values(
                    "display_name" to displayName,
                    "asset_type" to assetType,
                    "mime_type" to mimeType,
                    "file_path" to destFile.absolutePath,
                    "sha256" to hash,
                    "size_bytes" to destFile.length(),
                    "width_px" to widthPx,
                    "height_px" to heightPx,
                    "rotation_degrees" to rotationDegrees,
                    "ref_count" to 1,
                    "created_at" to now
                )
            )
            StudioAssetRecord(
                id = id,
                displayName = displayName,
                assetType = assetType,
                mimeType = mimeType,
                filePath = destFile.absolutePath,
                sha256 = hash,
                sizeBytes = destFile.length(),
                widthPx = widthPx,
                heightPx = heightPx,
                rotationDegrees = rotationDegrees,
                createdAt = now
            )
        }
    }

    private fun findAssetBySha256(db: MoalemYarDatabase, sha256: String, assetType: String): StudioAssetRecord? {
        return db.query(
            table = "studio_assets",
            selection = "sha256 = ? AND asset_type = ?",
            selectionArgs = arrayOf(sha256, assetType),
            orderBy = "id DESC"
        ).use { c ->
            if (!c.moveToFirst()) return@use null
            cursorToAsset(c)
        }
    }

    fun getAssetById(context: Context, id: Long): StudioAssetRecord? {
        val db = MoalemYarDatabase.getInstance(context)
        return db.query("studio_assets", selection = "id = ?", selectionArgs = arrayOf(id.toString())).use { c ->
            if (c.moveToFirst()) cursorToAsset(c) else null
        }
    }

    fun getAllAssets(context: Context, assetType: String? = null): List<StudioAssetRecord> {
        val db = MoalemYarDatabase.getInstance(context)
        val sel = if (assetType != null) "asset_type = ?" else null
        val args = if (assetType != null) arrayOf(assetType) else null
        return db.query("studio_assets", selection = sel, selectionArgs = args, orderBy = "id DESC").use { c ->
            buildList {
                while (c.moveToNext()) add(cursorToAsset(c))
            }
        }
    }

    private fun cursorToAsset(c: android.database.Cursor): StudioAssetRecord = StudioAssetRecord(
        id = c.getLong(c.getColumnIndexOrThrow("id")),
        displayName = c.getString(c.getColumnIndexOrThrow("display_name")).orEmpty(),
        assetType = c.getString(c.getColumnIndexOrThrow("asset_type")).orEmpty(),
        mimeType = c.getString(c.getColumnIndexOrThrow("mime_type")).orEmpty(),
        filePath = c.getString(c.getColumnIndexOrThrow("file_path")).orEmpty(),
        sha256 = c.getString(c.getColumnIndexOrThrow("sha256")).orEmpty(),
        sizeBytes = c.getLong(c.getColumnIndexOrThrow("size_bytes")),
        widthPx = c.getInt(c.getColumnIndexOrThrow("width_px")),
        heightPx = c.getInt(c.getColumnIndexOrThrow("height_px")),
        rotationDegrees = c.getInt(c.getColumnIndexOrThrow("rotation_degrees")),
        createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"))
    )

    fun loadAssetBitmap(context: Context, filePath: String, maxSidePx: Int = 960): Bitmap? {
        val file = resolveStoredFile(context, filePath) ?: return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sample = 1
            while (bounds.outWidth / sample > maxSidePx || bounds.outHeight / sample > maxSidePx) sample *= 2
            BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()
    }

    /**
     * رندر یک صفحه از سند PDF مرجع (به طور پیش‌فرض صفحه اول) به Bitmap سفیدپس‌زمینه برای پیش‌نمایش یا پس‌زمینه کاربرگ.
     */
    fun renderPdfPageToBitmap(
        context: Context,
        filePath: String,
        pageIndex: Int = 0,
        maxSidePx: Int = 1400
    ): Bitmap? {
        val file = resolveStoredFile(context, filePath) ?: return null
        return runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return@use null
                    val safeIdx = pageIndex.coerceIn(0, renderer.pageCount - 1)
                    renderer.openPage(safeIdx).use { page ->
                        val baseW = page.width.coerceAtLeast(1)
                        val baseH = page.height.coerceAtLeast(1)
                        val scale = (maxSidePx.toFloat() / maxOf(baseW, baseH).toFloat()).coerceIn(0.25f, 3f)
                        val bmpW = (baseW * scale).toInt().coerceAtLeast(1)
                        val bmpH = (baseH * scale).toInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        }.getOrNull()
    }

    fun formatAssetSizePersian(bytes: Long): String {
        val safeBytes = bytes.coerceAtLeast(0L)
        return when {
            safeBytes < 1024L -> "${safeBytes.toPersianDigits()} بایت"
            safeBytes < 1024L * 1024L -> "${((safeBytes + 512L) / 1024L).coerceAtLeast(1L).toPersianDigits()} کیلوبایت"
            else -> {
                val mb = safeBytes / (1024.0 * 1024.0)
                "${String.format(Locale.US, "%.1f", mb).replace('.', '٫').toPersianDigits()} مگابایت"
            }
        }
    }

    private fun isAssetReferencedInTable(
        db: MoalemYarDatabase,
        tableName: String,
        asset: StudioAssetRecord,
        payloadRegex: Regex
    ): Boolean {
        return db.readableDatabase.rawQuery(
            "SELECT attachment_ids_json, payload_json, page_settings_json FROM $tableName",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val attachJson = c.getString(0).orEmpty()
                val payloadJson = c.getString(1).orEmpty()
                val pageSettingsJson = c.getString(2).orEmpty()
                if (asset.id in StudioJsonCodec.decodeLongList(attachJson)) return@use true
                if (payloadRegex.containsMatchIn(payloadJson)) return@use true
                if (asset.filePath.isNotBlank() &&
                    StudioJsonCodec.decodePageSettings(pageSettingsJson).backgroundAssetPath == asset.filePath
                ) return@use true
            }
            false
        }
    }

    fun deleteAssetIfUnreferenced(context: Context, assetId: Long): Boolean {
        val db = MoalemYarDatabase.getInstance(context)
        val asset = getAssetById(context, assetId) ?: return false
        val payloadRegex = Regex("\"imageAssetId\"\\s*:\\s*$assetId(?!\\d)")
        val usedInProjects = isAssetReferencedInTable(db, "studio_projects", asset, payloadRegex)
        val usedInTemplates = isAssetReferencedInTable(db, "studio_templates", asset, payloadRegex)
        if (usedInProjects || usedInTemplates) return false

        db.delete("studio_assets", assetId)
        val remainingSamePath = db.readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM studio_assets WHERE file_path = ?",
            arrayOf(asset.filePath)
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
        if (remainingSamePath == 0) {
            resolveStoredFile(context, asset.filePath)?.let { runCatching { it.delete() } }
        }
        return true
    }

    private fun prepareShareablePdfUri(context: Context, asset: StudioAssetRecord): Uri {
        val file = resolveStoredFile(context, asset.filePath) ?: error("فایل PDF مرجع در حافظه یافت نشد.")
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val sanitized = asset.displayName
            .replace(Regex("[^a-zA-Z0-9\\u0600-\\u06FF._\\- ]"), "_")
            .trim(' ', '.', '_')
            .replace(Regex("\\s+"), "_")
            .ifBlank { "studio_ref_${asset.id}" }
        val safeName = if (sanitized.endsWith(".pdf", ignoreCase = true)) sanitized else "$sanitized.pdf"
        val outFile = File(exportsDir, safeName)
        file.copyTo(outFile, overwrite = true)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    }

    fun openReferencePdf(context: Context, asset: StudioAssetRecord) {
        val uri = prepareShareablePdfUri(context, asset)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(viewIntent)
        } catch (_: ActivityNotFoundException) {
            shareReferencePdf(context, asset)
        }
    }

    fun shareReferencePdf(context: Context, asset: StudioAssetRecord) {
        val uri = prepareShareablePdfUri(context, asset)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_SUBJECT, asset.displayName)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "اشتراک‌گذاری PDF مرجع"))
    }

    fun openOrShareReferencePdf(context: Context, asset: StudioAssetRecord) {
        openReferencePdf(context, asset)
    }

    fun deleteAllForAppReset(context: Context) {
        runCatching { rootDir(context).deleteRecursively() }
    }
}
