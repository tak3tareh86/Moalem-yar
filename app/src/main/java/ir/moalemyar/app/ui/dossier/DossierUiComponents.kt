package ir.moalemyar.app.ui.dossier

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.view.WindowManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import ir.moalemyar.app.data.local.StudentDocumentRecord
import ir.moalemyar.app.data.local.StudentDossierAttachments
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits
import java.io.File

internal tailrec fun Context.findDossierActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findDossierActivity()
    else -> null
}

/**
 * فعال‌سازی موقت FLAG_SECURE روی پنجره دیالوگ و اکتیویتی در زمان مشاهده بخش‌های محرمانه
 * (سلامت، مدارک یا یادداشت محرمانه) جهت جلوگیری از ثبت اسکرین‌شات یا پیش‌نمایش برنامه‌های اخیر.
 */
@Composable
internal fun DossierFlagSecureEffect(enabled: Boolean) {
    val context = LocalContext.current
    val view = LocalView.current
    DisposableEffect(enabled, view, context) {
        val activityWindow = context.findDossierActivity()?.window
        val dialogWindow = (view.parent as? DialogWindowProvider)?.window
        if (enabled) {
            activityWindow?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            dialogWindow?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            if (enabled) {
                activityWindow?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                dialogWindow?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }
}

@Composable
internal fun DossierSectionCard(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    containerColor: Color = MoalemYarColors.IvoryLight,
    borderColor: Color = MoalemYarColors.Gold.copy(alpha = 0.55f),
    trailingContent: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(0.9.dp, borderColor, RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title.toPersianDigits(),
                        color = MoalemYarColors.ForestDeep,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle.toPersianDigits(),
                            color = MoalemYarColors.MutedInk,
                            fontSize = 10.5.sp
                        )
                    }
                }
                trailingContent?.invoke()
            }
            content()
        }
    }
}

@Composable
internal fun DossierStatTile(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color = MoalemYarColors.Emerald,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .heightIn(min = 78.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(MoalemYarColors.IvoryLight)
            .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.65f), RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(19.dp))
        Text(
            text = value.toPersianDigits(),
            color = MoalemYarColors.ForestDeep,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        Text(
            text = title,
            color = MoalemYarColors.MutedInk,
            fontSize = 10.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun DossierBadgePill(
    text: String,
    backgroundColor: Color = MoalemYarColors.Emerald.copy(alpha = 0.14f),
    contentColor: Color = MoalemYarColors.Emerald
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text.toPersianDigits(),
            color = contentColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun DossierEmptyState(
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MoalemYarColors.Forest.copy(alpha = 0.72f))
            .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            color = MoalemYarColors.GoldLight,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center
        )
        Text(
            text = description,
            color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
            fontSize = 11.5.sp,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onAction != null) {
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Gold,
                    contentColor = MoalemYarColors.ForestDeep
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(actionLabel, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
internal fun DossierAttachmentViewerDialog(
    document: StudentDocumentRecord,
    onShare: () -> Unit,
    onPrintPdf: (File) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    DossierFlagSecureEffect(enabled = true)

    val storedFile = remember(document.filePath) {
        StudentDossierAttachments.resolveStoredFile(context, document.filePath)
    }
    val isPdf = document.mimeType.contains("pdf", true) || document.fileName.endsWith(".pdf", true)

    var pageIndex by remember(document.id) { mutableIntStateOf(0) }
    var zoomed by remember(document.id) { mutableStateOf(false) }

    val rendered = remember(storedFile?.absolutePath, isPdf, pageIndex) {
        if (storedFile == null) {
            null to "فایل در حافظه داخلی یافت نشد."
        } else if (isPdf) {
            runCatching { StudentDossierAttachments.renderPdfPage(storedFile, pageIndex) }
                .fold(
                    onSuccess = { (bmp, count) -> (bmp to count) to null },
                    onFailure = { null to (it.message ?: "خطا در نمایش PDF") }
                )
        } else {
            val bmp = StudentDossierAttachments.decodeImagePreview(storedFile)
            if (bmp != null) (bmp to 1) to null else null to "امکان نمایش این تصویر وجود ندارد."
        }
    }

    val bitmap: Bitmap? = rendered.first?.first
    val pageCount: Int = rendered.first?.second ?: 1
    val errorText: String? = rendered.second

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
                .widthIn(max = 680.dp),
            shape = RoundedCornerShape(22.dp),
            color = MoalemYarColors.ForestDeep
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.1.dp, MoalemYarColors.Gold.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = document.title,
                            color = MoalemYarColors.GoldLight,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${document.category} • ${StudentDossierAttachments.formatReadableSize(document.sizeBytes)}".toPersianDigits(),
                            color = MoalemYarColors.Ivory.copy(alpha = 0.8f),
                            fontSize = 10.5.sp
                        )
                    }
                    IconButton(onClick = { zoomed = !zoomed }) {
                        Icon(
                            imageVector = if (zoomed) Icons.Default.ZoomOut else Icons.Default.ZoomIn,
                            contentDescription = "تغییر بزرگ‌نمایی",
                            tint = MoalemYarColors.GoldLight
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("dossier_viewer_close")) {
                        Icon(Icons.Default.Close, contentDescription = "بستن نمایشگر", tint = MoalemYarColors.Ivory)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MoalemYarColors.IvoryLight),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        errorText != null -> Text(
                            text = errorText,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(16.dp)
                        )
                        bitmap != null -> {
                            val imgMod = if (zoomed) {
                                Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .horizontalScroll(rememberScrollState())
                                    .padding(8.dp)
                            } else {
                                Modifier
                                    .fillMaxSize()
                                    .padding(8.dp)
                            }
                            Box(modifier = imgMod, contentAlignment = Alignment.Center) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = document.title,
                                    contentScale = if (zoomed) ContentScale.None else ContentScale.Fit,
                                    modifier = if (zoomed) Modifier else Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                if (isPdf && pageCount > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (pageIndex > 0) pageIndex-- },
                            enabled = pageIndex > 0
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "صفحه قبل", tint = MoalemYarColors.GoldLight)
                        }
                        Text(
                            text = "صفحه ${(pageIndex + 1).toPersianDigits()} از ${pageCount.toPersianDigits()}",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { if (pageIndex < pageCount - 1) pageIndex++ },
                            enabled = pageIndex < pageCount - 1
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "صفحه بعد", tint = MoalemYarColors.GoldLight)
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onShare,
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MoalemYarColors.Gold),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("اشتراک‌گذاری", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    if (isPdf && storedFile != null) {
                        Button(
                            onClick = { onPrintPdf(storedFile) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MoalemYarColors.Gold,
                                contentColor = MoalemYarColors.ForestDeep
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(5.dp))
                            Text("چاپ سند", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}
