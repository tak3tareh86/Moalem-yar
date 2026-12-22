package ir.moalemyar.app.ui.studio

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.StudioExportVersion
import ir.moalemyar.app.data.local.StudioGeneratorsAndValidation
import ir.moalemyar.app.data.local.StudioPageOrientation
import ir.moalemyar.app.data.local.StudioPageSizePreset
import ir.moalemyar.app.data.local.StudioProjectRecord
import ir.moalemyar.app.data.local.StudioQualitySeverity
import ir.moalemyar.app.data.local.StudioRepository
import ir.moalemyar.app.ui.home.EditableDropdownField
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.StudioPdfExporter
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun StudioPreviewExportDialog(
    project: StudioProjectRecord,
    onDismiss: () -> Unit,
    onDataChanged: () -> Unit
) {
    val context = LocalContext.current
    val studioRepo = remember { StudioRepository(context) }

    var exportVersion by remember { mutableStateOf(StudioExportVersion.STUDENT) }
    var pageSettings by remember { mutableStateOf(project.pageSettings) }
    var showPageSettingsDialog by remember { mutableStateOf(false) }
    var showTemplateSaveDialog by remember { mutableStateOf(false) }

    var previewFile by remember { mutableStateOf<File?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewPage by remember { mutableIntStateOf(0) }
    var previewPageCount by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    val qualityIssues = remember(project, pageSettings) {
        StudioGeneratorsAndValidation.validateProject(project.copy(pageSettings = pageSettings), context)
    }

    val savePdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    StudioPdfExporter.exportProjectPdf(context, null, project.copy(pageSettings = pageSettings), exportVersion, out)
                }
            }.onSuccess {
                feedbackMessage = "فایل PDF با موفقیت ذخیره شد."
            }.onFailure {
                feedbackMessage = it.message ?: "خطا در ذخیره PDF."
            }
        }
    }

    var isRenderingPage by remember { mutableStateOf(false) }

    // پاس ۱: تولید فایل PDF فقط هنگام تغییر محتوا، نسخه یا تنظیمات صفحه
    LaunchedEffect(project, exportVersion, pageSettings) {
        isLoading = true
        errorMessage = null
        previewPage = 0
        val res = withContext(Dispatchers.IO) {
            runCatching {
                StudioPdfExporter.createPreviewFile(context, project.copy(pageSettings = pageSettings), exportVersion)
            }
        }
        isLoading = false
        res.onSuccess { f ->
            previewFile?.delete()
            previewFile = f
        }.onFailure {
            errorMessage = it.message ?: "خطا در رندر پیش‌نمایش."
        }
    }

    // پاس ۲: رندر فوری فقط صفحه انتخاب‌شده هنگام ورق‌زدن
    LaunchedEffect(previewFile, previewPage) {
        val f = previewFile ?: return@LaunchedEffect
        isRenderingPage = true
        val res = withContext(Dispatchers.IO) {
            runCatching {
                StudioPdfExporter.renderPreviewPage(f, previewPage.coerceAtLeast(0), targetWidth = 1080)
            }
        }
        isRenderingPage = false
        res.onSuccess { (bmp, count) ->
            previewBitmap = bmp
            previewPageCount = count
            val safeMax = (count - 1).coerceAtLeast(0)
            if (previewPage > safeMax) previewPage = safeMax
        }.onFailure {
            errorMessage = it.message ?: "خطا در نمایش این صفحه."
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            previewFile?.delete()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("پیش‌نمایش و خروجی PDF", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "بستن", tint = MoalemYarColors.Ivory)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // نوار کنترل نسخه دانش‌آموز / معلم و تنظیمات صفحه
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(
                        onClick = { exportVersion = StudioExportVersion.STUDENT },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (exportVersion == StudioExportVersion.STUDENT) MoalemYarColors.Gold else MoalemYarColors.Forest,
                            contentColor = if (exportVersion == StudioExportVersion.STUDENT) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                    ) {
                        Text("نسخه دانش‌آموز", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { exportVersion = StudioExportVersion.TEACHER },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (exportVersion == StudioExportVersion.TEACHER) MoalemYarColors.Gold else MoalemYarColors.Forest,
                            contentColor = if (exportVersion == StudioExportVersion.TEACHER) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                    ) {
                        Text("نسخه معلم (با پاسخ)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { showPageSettingsDialog = true },
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                    ) {
                        Text("تنظیمات صفحه و حاشیه", fontSize = 11.sp, color = MoalemYarColors.GoldLight)
                    }
                    OutlinedButton(
                        onClick = { showTemplateSaveDialog = true },
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                    ) {
                        Text("ذخیره به عنوان قالب", fontSize = 11.sp, color = MoalemYarColors.GoldLight)
                    }
                }

                // نوار کنترل کیفیت (Quality Control)
                if (qualityIssues.isNotEmpty()) {
                    val hasError = qualityIssues.any { it.severity == StudioQualitySeverity.ERROR }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (hasError) Color(0xFFC62828).copy(alpha = 0.85f) else Color(0xFFE65100).copy(alpha = 0.85f))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                imageVector = if (hasError) Icons.Default.ErrorOutline else Icons.Default.Warning,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (hasError) "بررسی کیفیت: مواردی برای اصلاح وجود دارد" else "هشدار کیفیت چاپ",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                        qualityIssues.take(2).forEach { issue ->
                            Text("• ${issue.message}", color = Color.White.copy(alpha = 0.9f), fontSize = 10.sp)
                        }
                    }
                }

                feedbackMessage?.let { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(MoalemYarColors.Emerald).padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                        Text(msg.toPersianDigits(), color = MoalemYarColors.OnDark, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    }
                }

                // کادر نمایش تصویر صفحه PDF (با بزرگ‌نمایی و جابه‌جایی)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White)
                        .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = previewBitmap
                    if (isLoading) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(color = MoalemYarColors.Emerald, modifier = Modifier.size(30.dp))
                            Text("در حال تولید پیش‌نمایش PDF...", color = MoalemYarColors.ForestDeep, fontSize = 11.5.sp)
                        }
                    } else if (bmp != null) {
                        StudioZoomablePdfImage(
                            bitmap = bmp,
                            pageResetKey = "${exportVersion.name}_${previewPage}_${pageSettings.orientation.code}",
                            contentDescription = "پیش‌نمایش صفحه PDF",
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isRenderingPage) {
                            CircularProgressIndicator(color = MoalemYarColors.Emerald, modifier = Modifier.size(28.dp))
                        }
                    } else {
                        Text(errorMessage ?: "خطا در نمایش پیش‌نمایش", color = Color(0xFF9E2A2B), fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                }

                // کنترل صفحات پیش‌نمایش
                if (previewPageCount > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { if (previewPage > 0) previewPage-- }, enabled = previewPage > 0) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "صفحه قبل",
                                tint = if (previewPage > 0) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.35f)
                            )
                        }
                        Text(
                            text = "صفحه ${(previewPage + 1).toPersianDigits()} از ${previewPageCount.toPersianDigits()}",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { if (previewPage < previewPageCount - 1) previewPage++ }, enabled = previewPage < previewPageCount - 1) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "صفحه بعد",
                                tint = if (previewPage < previewPageCount - 1) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.35f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = {
                        previewFile?.let { f -> StudioPdfExporter.printProjectPdf(context, f, project.title) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("چاپ")
                }
                Button(
                    onClick = {
                        previewFile?.let { f -> StudioPdfExporter.shareProjectPdf(context, f, project.title) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("اشتراک")
                }
                Button(
                    onClick = { savePdfLauncher.launch("${project.title}.pdf") },
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("ذخیره PDF")
                }
            }
        },
        dismissButton = {}
    )

    // دیالوگ تنظیمات صفحه و حاشیه
    if (showPageSettingsDialog) {
        StudioPageSettingsDialog(
            currentSettings = pageSettings,
            onDismiss = { showPageSettingsDialog = false },
            onSave = { updated ->
                pageSettings = updated
                showPageSettingsDialog = false
                studioRepo.saveProject(project.copy(pageSettings = updated))
                onDataChanged()
            }
        )
    }

    // دیالوگ ذخیره به عنوان قالب
    if (showTemplateSaveDialog) {
        StudioSaveAsTemplateDialog(
            defaultTitle = project.title,
            onDismiss = { showTemplateSaveDialog = false },
            onSave = { tplTitle, tplDesc ->
                studioRepo.saveProjectAsTemplate(project.copy(pageSettings = pageSettings), tplTitle, tplDesc)
                showTemplateSaveDialog = false
                feedbackMessage = "پروژه با موفقیت به عنوان قالب ذخیره شد."
            }
        )
    }
}

@Composable
private fun StudioPageSettingsDialog(
    currentSettings: ir.moalemyar.app.data.local.StudioPageSettings,
    onDismiss: () -> Unit,
    onSave: (ir.moalemyar.app.data.local.StudioPageSettings) -> Unit
) {
    var pageSize by remember { mutableStateOf(currentSettings.pageSize) }
    var orientation by remember { mutableStateOf(currentSettings.orientation) }
    var showHeader by remember { mutableStateOf(currentSettings.showHeader) }
    var showFooter by remember { mutableStateOf(currentSettings.showFooter) }
    var showPageNumbers by remember { mutableStateOf(currentSettings.showPageNumbers) }
    var showBorderFrame by remember { mutableStateOf(currentSettings.showBorderFrame) }
    var grayscale by remember { mutableStateOf(currentSettings.grayscale) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("تنظیمات ابعاد صفحه و حاشیه‌های چاپ", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 380.dp)) {
                EditableDropdownField(
                    value = pageSize.persianLabel,
                    onValueChange = { label ->
                        StudioPageSizePreset.entries.firstOrNull { it.persianLabel == label }?.let { pageSize = it }
                    },
                    label = "اندازه صفحه",
                    options = StudioPageSizePreset.entries.map { it.persianLabel },
                    modifier = Modifier.fillMaxWidth()
                )

                EditableDropdownField(
                    value = orientation.persianLabel,
                    onValueChange = { label ->
                        StudioPageOrientation.entries.firstOrNull { it.persianLabel == label }?.let { orientation = it }
                    },
                    label = "جهت صفحه",
                    options = StudioPageOrientation.entries.map { it.persianLabel },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("چاپ سربرگ", fontSize = 12.sp, color = MoalemYarColors.Ivory)
                    Switch(checked = showHeader, onCheckedChange = { showHeader = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("چاپ پانویس و شماره صفحه", fontSize = 12.sp, color = MoalemYarColors.Ivory)
                    Switch(checked = showFooter, onCheckedChange = { showFooter = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("کادر تزئینی دور صفحه", fontSize = 12.sp, color = MoalemYarColors.Ivory)
                    Switch(checked = showBorderFrame, onCheckedChange = { showBorderFrame = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("حالت سیاه و سفید (اقتصادی)", fontSize = 12.sp, color = MoalemYarColors.Ivory)
                    Switch(checked = grayscale, onCheckedChange = { grayscale = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        currentSettings.copy(
                            pageSize = pageSize,
                            orientation = orientation,
                            showHeader = showHeader,
                            showFooter = showFooter,
                            showPageNumbers = showPageNumbers,
                            showBorderFrame = showBorderFrame,
                            grayscale = grayscale
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("اعمال تنظیمات", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) }
        }
    )
}

@Composable
private fun StudioSaveAsTemplateDialog(
    defaultTitle: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("قالب: $defaultTitle") }
    var description by remember { mutableStateOf("ساخته شده در استودیو") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("ذخیره به عنوان قالب قابل‌استفاده", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان قالب") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("توضیحات قالب") }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, description) },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("ذخیره در قالب‌ها", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) }
        }
    )
}
