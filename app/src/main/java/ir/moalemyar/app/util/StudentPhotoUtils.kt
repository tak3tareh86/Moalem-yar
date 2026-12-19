package ir.moalemyar.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import java.io.File
import java.io.FileOutputStream

object StudentPhotoUtils {

    fun savePhotoFromUri(context: Context, uri: Uri, tagId: Long = System.currentTimeMillis()): String? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sample = 1
            while (bounds.outWidth / sample > 640 || bounds.outHeight / sample > 640) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            val maxSide = 480f
            val scale = minOf(maxSide / raw.width, maxSide / raw.height, 1f)
            val finalBitmap = if (scale < 1f) {
                val matrix = Matrix().apply { postScale(scale, scale) }
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                    if (it !== raw) raw.recycle()
                }
            } else {
                raw
            }

            val dir = File(context.filesDir, "student_photos").apply { mkdirs() }
            val outFile = File(dir, "stu_${tagId}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { out ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            finalBitmap.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    fun deletePhotoFile(path: String) {
        if (path.isBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists() && file.absolutePath.contains("student_photos")) {
                file.delete()
            }
        }
    }

    fun loadBitmap(path: String): Bitmap? {
        if (path.isBlank()) return null
        return runCatching {
            val f = File(path)
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
        }.getOrNull()
    }

    /**
     * بارگذاری پیش‌نمایش باکیفیت و تصحیح‌شده بر اساس جهت دوربین (EXIF) بدون نیاز به مجوز حافظه.
     */
    fun loadPreviewBitmapFromUri(context: Context, uri: Uri, maxSide: Int = 1024): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sample = 1
            while (bounds.outWidth / sample > maxSide || bounds.outHeight / sample > maxSide) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            val exifRotation = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    when (ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            }.getOrDefault(0f)

            if (exifRotation != 0f) {
                val matrix = Matrix().apply { postRotate(exifRotation) }
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                    if (it !== raw) raw.recycle()
                }
            } else {
                raw
            }
        }.getOrNull()
    }

    /**
     * ذخیره خروجی دقیق تصویر پس از چرخش، بزرگ‌نمایی و جابه‌جایی داخل پوشه پشتیبان‌پذیر برنامه.
     */
    fun saveTransformedPhoto(
        context: Context,
        source: Bitmap,
        rotationDegrees: Float,
        zoom: Float,
        offsetXFraction: Float,
        offsetYFraction: Float,
        outputSize: Int = 512,
        filePrefix: String = "teacher"
    ): String? {
        return runCatching {
            val outBitmap = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outBitmap)
            canvas.drawColor(AndroidColor.rgb(6, 75, 67))

            val baseScale = maxOf(
                outputSize.toFloat() / source.width.toFloat(),
                outputSize.toFloat() / source.height.toFloat()
            )
            val finalScale = baseScale * zoom.coerceIn(0.6f, 4f)
            val half = outputSize / 2f

            canvas.save()
            canvas.translate(
                half + offsetXFraction * outputSize,
                half + offsetYFraction * outputSize
            )
            canvas.rotate(rotationDegrees)
            canvas.scale(finalScale, finalScale)
            canvas.translate(-source.width / 2f, -source.height / 2f)

            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(source, 0f, 0f, paint)
            canvas.restore()

            val dir = File(context.filesDir, "student_photos").apply { mkdirs() }
            val outFile = File(dir, "${filePrefix}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { out ->
                outBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            outBitmap.recycle()
            outFile.absolutePath
        }.getOrNull()
    }
}

@Composable
fun StudentAvatar(
    photoPath: String,
    firstName: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    borderColor: Color = MoalemYarColors.Gold,
    fontSizeSp: Int = 15
) {
    val bitmap = remember(photoPath) { StudentPhotoUtils.loadBitmap(photoPath) }
    val initial = firstName.trim().firstOrNull()?.toString() ?: "د"

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MoalemYarGradients.iconSurface)
            .border(1.2.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "عکس دانش‌آموز $firstName",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initial,
                color = MoalemYarColors.GoldLight,
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}
