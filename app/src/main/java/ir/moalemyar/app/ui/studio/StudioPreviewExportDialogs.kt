package ir.moalemyar.app.ui.studio

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.StudioAssetRecord
import ir.moalemyar.app.data.local.StudioAssetsManager
import ir.moalemyar.app.data.local.StudioEditorKind
import ir.moalemyar.app.data.local.StudioExportVersion
import ir.moalemyar.app.data.local.StudioGeneratorsAndValidation
import ir.moalemyar.app.data.local.StudioPageOrientation
import ir.moalemyar.app.data.local.StudioPageSettings
import ir.moalemyar.app.data.local.StudioPageSizePreset
import ir.moalemyar.app.data.local.StudioProjectRecord
import ir.moalemyar.app.data.local.StudioQualitySeverity
import ir.moalemyar.app.data.local.StudioRepository
import ir.moalemyar.app.data.local.StudioVisualTheme
import ir.moalemyar.app.ui.home.EditableDropdownField
import ir.moalemyar.app.ui.home.myClassFieldColors
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.StudioPdfExporter
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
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
    var isRenderingPage by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    val qualityIssues = remember(project, pageSettings) {
        StudioGeneratorsAndValidation.validateProject(project.copy(pageSettings = pageSettings), context)
    }

    val safeExportName = remember(project.title) {
        StudioPdfExporter.sanitizeFileName(project.title, "moalemyar_studio") + ".pdf"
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

    // پاس ۱: تولید فایل PDF هنگام تغییر محتوا، نسخه یا تنظیمات صفحه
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

    // پاس ۲: رندر صفحه انتخاب‌شده هنگام ورق‌زدن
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

    val actionsEnabled = !isLoading && previewFile != null

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("پیش‌نمایش و خروجی PDF", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(
                        "${pageSettings.pageSize.persianLabel} • ${pageSettings.orientation.persianLabel} • ${pageSettings.visualTheme.persianLabel}",
                        fontSize = 10.sp,
                        color = MoalemYarColors.GoldLight.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "بستن", tint = MoalemYarColors.Ivory)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val hasTeacherVersion = project.editorKind != StudioEditorKind.POSTER && project.editorKind != StudioEditorKind.TABLE
                LaunchedEffect(hasTeacherVersion) {
                    if (!hasTeacherVersion && exportVersion == StudioExportVersion.TEACHER) {
                        exportVersion = StudioExportVersion.STUDENT
                    }
                }
                // نوار انتخاب نسخه دانش‌آموز / معلم
                if (hasTeacherVersion) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { exportVersion = StudioExportVersion.STUDENT },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (exportVersion == StudioExportVersion.STUDENT) MoalemYarColors.Gold else MoalemYarColors.Forest,
                                contentColor = if (exportVersion == StudioExportVersion.STUDENT) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory
                            ),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("preview_student_version_btn")
                        ) {
                            Text("نسخه دانش‌آموز", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { exportVersion = StudioExportVersion.TEACHER },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (exportVersion == StudioExportVersion.TEACHER) MoalemYarColors.Gold else MoalemYarColors.Forest,
                                contentColor = if (exportVersion == StudioExportVersion.TEACHER) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory
                            ),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("preview_teacher_version_btn")
                        ) {
                            Text("نسخه معلم (با پاسخ)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Text(
                        text = "این نوع محتوا (${project.editorKind.persianLabel}) یک نسخه چاپی یکسان دارد و نیازی به پاسخ‌نامه جداگانه ندارد.",
                        fontSize = 10.5.sp,
                        color = MoalemYarColors.GoldLight.copy(alpha = 0.85f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MoalemYarColors.Forest.copy(alpha = 0.65f))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { showPageSettingsDialog = true },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("preview_page_settings_btn")
                    ) {
                        Text("تنظیمات چاپ، تم و پس‌زمینه", fontSize = 10.5.sp, color = MoalemYarColors.GoldLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { showTemplateSaveDialog = true },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("preview_save_template_btn")
                    ) {
                        Text("ذخیره به عنوان قالب", fontSize = 10.5.sp, color = MoalemYarColors.GoldLight, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                // نوار کنترل کیفیت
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
                        qualityIssues.take(3).forEach { issue ->
                            Text("• ${issue.message}", color = Color.White.copy(alpha = 0.92f), fontSize = 10.sp)
                        }
                        if (qualityIssues.size > 3) {
                            val extra = qualityIssues.size - 3
                            Text(
                                text = "و ${extra.toPersianDigits()} مورد دیگر...",
                                color = Color.White.copy(alpha = 0.95f),
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                feedbackMessage?.let { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(MoalemYarColors.Emerald).padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                        Text(msg.toPersianDigits(), color = MoalemYarColors.OnDark, fontSize = 11.sp, modifier = Modifier.weight(1f))
                    }
                }

                // پیش‌نمایش PDF با قابلیت بزرگ‌نمایی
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
                            pageResetKey = "${exportVersion.name}_${previewPage}_${pageSettings.pageSize.code}_${pageSettings.orientation.code}_${pageSettings.visualTheme.code}_${pageSettings.marginTopPt.toInt()}_${pageSettings.marginStartPt.toInt()}",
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

                // نوار اکشن واکنش‌گرا برای صفحه‌های کوچک
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        enabled = actionsEnabled,
                        onClick = {
                            previewFile?.let { f ->
                                StudioPdfExporter.printProjectPdf(context, f, project.title, pageSettings)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("preview_print_btn")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("چاپ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        enabled = actionsEnabled,
                        onClick = {
                            previewFile?.let { f -> StudioPdfExporter.shareProjectPdf(context, f, project.title) }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("preview_share_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("اشتراک", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        enabled = actionsEnabled,
                        onClick = { savePdfLauncher.launch(safeExportName) },
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("preview_save_pdf_btn")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("ذخیره PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {}
    )

    if (showPageSettingsDialog) {
        StudioPageSettingsDialog(
            currentSettings = pageSettings,
            editorKind = project.editorKind,
            category = project.category,
            onDismiss = { showPageSettingsDialog = false },
            onSave = { updated ->
                pageSettings = updated
                showPageSettingsDialog = false
                studioRepo.saveProject(project.copy(pageSettings = updated))
                onDataChanged()
            }
        )
    }

    if (showTemplateSaveDialog) {
        StudioSaveAsTemplateDialog(
            defaultTitle = project.title,
            onDismiss = { showTemplateSaveDialog = false },
            onSave = { tplTitle, tplDesc ->
                studioRepo.saveProjectAsTemplate(project.copy(pageSettings = pageSettings), tplTitle, tplDesc)
                showTemplateSaveDialog = false
                feedbackMessage = "پروژه با موفقیت به عنوان قالب ذخیره شد."
                onDataChanged()
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioPageSettingsDialog(
    currentSettings: StudioPageSettings,
    editorKind: StudioEditorKind = StudioEditorKind.WORKSHEET,
    category: ir.moalemyar.app.data.local.StudioContentCategory = ir.moalemyar.app.data.local.StudioContentCategory.WORKSHEET,
    onDismiss: () -> Unit,
    onSave: (StudioPageSettings) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var visualTheme by remember { mutableStateOf(currentSettings.visualTheme) }
    var pageSize by remember { mutableStateOf(currentSettings.pageSize) }
    var customWText by remember { mutableStateOf(currentSettings.customWidthPt.toInt().toString()) }
    var customHText by remember { mutableStateOf(currentSettings.customHeightPt.toInt().toString()) }
    var orientation by remember { mutableStateOf(currentSettings.orientation) }
    var marginTop by remember { mutableFloatStateOf(currentSettings.marginTopPt) }
    var marginBottom by remember { mutableFloatStateOf(currentSettings.marginBottomPt) }
    var marginSide by remember { mutableFloatStateOf(currentSettings.marginStartPt) }
    var fontScale by remember { mutableFloatStateOf(currentSettings.fontScale) }
    var headerText by remember { mutableStateOf(currentSettings.headerText) }
    var footerText by remember { mutableStateOf(currentSettings.footerText) }
    var showHeader by remember { mutableStateOf(currentSettings.showHeader) }
    var showFooter by remember { mutableStateOf(currentSettings.showFooter) }
    var showPageNumbers by remember { mutableStateOf(currentSettings.showPageNumbers) }
    var showBorderFrame by remember { mutableStateOf(currentSettings.showBorderFrame) }
    var showAnswerPoints by remember { mutableStateOf(currentSettings.showAnswerPoints) }
    var grayscale by remember { mutableStateOf(currentSettings.grayscale) }
    var flashcardGrid by remember { mutableStateOf(currentSettings.flashcardGrid) }
    var flashcardShowHeader by remember { mutableStateOf(currentSettings.flashcardShowHeader) }
    var flashcardPrintMode by remember { mutableStateOf(currentSettings.flashcardPrintMode) }
    var flashcardDuplexFlip by remember { mutableStateOf(currentSettings.flashcardDuplexFlip) }
    var headerStyle by remember { mutableStateOf(currentSettings.headerStyle) }
    var showBismillah by remember { mutableStateOf(currentSettings.showBismillah) }
    var questionSpacingPt by remember { mutableFloatStateOf(currentSettings.questionSpacingPt) }
    var questionStyle by remember { mutableStateOf(currentSettings.questionStyle) }
    var showAppBrandingInFooter by remember { mutableStateOf(currentSettings.showAppBrandingInFooter) }

    var bgPath by remember { mutableStateOf(currentSettings.backgroundAssetPath) }
    var bgOpacity by remember { mutableFloatStateOf(currentSettings.backgroundAssetOpacity) }
    var bgMode by remember { mutableStateOf(currentSettings.backgroundAssetMode) }
    var bgStatus by remember { mutableStateOf<String?>(null) }
    var showAssetPicker by remember { mutableStateOf(false) }

    var bgThumb by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(bgPath) {
        bgThumb = if (bgPath.isBlank()) null else withContext(Dispatchers.IO) {
            if (bgPath.endsWith(".pdf", ignoreCase = true)) {
                StudioAssetsManager.renderPdfPageToBitmap(context, bgPath, maxSidePx = 320)
            } else {
                StudioAssetsManager.loadAssetBitmap(context, bgPath, maxSidePx = 320)
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching { StudioAssetsManager.importImageFromUri(context, uri) }
                }
                res.onSuccess {
                    bgPath = it.filePath
                    bgStatus = "تصویر پس‌زمینه انتخاب شد."
                }.onFailure {
                    bgStatus = it.message ?: "خطا در افزودن تصویر."
                }
            }
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching { StudioAssetsManager.importReferencePdfFromUri(context, uri) }
                }
                res.onSuccess {
                    bgPath = it.filePath
                    bgStatus = "صفحه اول PDF به عنوان پس‌زمینه/سربرگ انتخاب شد."
                }.onFailure {
                    bgStatus = it.message ?: "خطا در افزودن PDF."
                }
            }
        }
    }

    val bgModeOptions = listOf(
        "watermark" to "واترمارک وسط",
        "letterhead" to "سربرگ بالا",
        "full_page" to "تمام‌صفحه"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("تنظیمات چاپ، تم بصری و پس‌زمینه", fontWeight = FontWeight.Bold, fontSize = 15.sp) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // انتخاب تم بصری
                Text("تم بصری و روح طراحی صفحه", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.GoldLight)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioVisualTheme.entries.forEach { t ->
                        val selected = visualTheme == t
                        val primary = runCatching { Color(android.graphics.Color.parseColor(t.primaryHex)) }.getOrDefault(MoalemYarColors.Emerald)
                        val accent = runCatching { Color(android.graphics.Color.parseColor(t.accentHex)) }.getOrDefault(MoalemYarColors.Gold)
                        val bg = runCatching { Color(android.graphics.Color.parseColor(t.headerBgHex)) }.getOrDefault(Color.White)
                        Column(
                            modifier = Modifier
                                .width(104.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) MoalemYarColors.Emerald else MoalemYarColors.Forest.copy(alpha = 0.7f))
                                .border(if (selected) 2.dp else 1.dp, if (selected) MoalemYarColors.Gold else MoalemYarColors.DividerGold, RoundedCornerShape(10.dp))
                                .clickable { visualTheme = t }
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(16.dp).clip(CircleShape).background(primary).border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape))
                                Box(Modifier.size(14.dp).clip(CircleShape).background(accent))
                                Box(Modifier.size(12.dp).clip(CircleShape).background(bg).border(0.5.dp, primary, CircleShape))
                            }
                            Text(
                                t.persianLabel,
                                fontSize = 9.5.sp,
                                color = Color.White,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                lineHeight = 12.sp
                            )
                        }
                    }
                }
                Text(visualTheme.description, fontSize = 10.sp, color = MoalemYarColors.Ivory.copy(alpha = 0.78f))

                // پس‌زمینه دلخواه (تصویر یا PDF سربرگ)
                Text("تصویر یا سربرگ PDF پس‌زمینه دلخواه", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.GoldLight)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    bgThumb?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "پیش‌نمایش پس‌زمینه",
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)).border(1.dp, MoalemYarColors.Gold, RoundedCornerShape(8.dp))
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(
                                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp), tint = MoalemYarColors.GoldLight)
                                Spacer(Modifier.size(4.dp))
                                Text("تصویر", fontSize = 10.5.sp, color = MoalemYarColors.GoldLight)
                            }
                            OutlinedButton(
                                onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp), tint = MoalemYarColors.GoldLight)
                                Spacer(Modifier.size(4.dp))
                                Text("PDF", fontSize = 10.5.sp, color = MoalemYarColors.GoldLight)
                            }
                            OutlinedButton(
                                onClick = { showAssetPicker = true },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("از گالری استودیو", fontSize = 10.sp, color = MoalemYarColors.GoldLight)
                            }
                        }
                        bgStatus?.let { Text(it, fontSize = 10.sp, color = MoalemYarColors.GoldLight) }
                    }
                    if (bgPath.isNotBlank()) {
                        IconButton(onClick = { bgPath = ""; bgStatus = "پس‌زمینه حذف شد." }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف پس‌زمینه", tint = Color(0xFFFFAB91))
                        }
                    }
                }
                if (bgPath.isNotBlank()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        bgModeOptions.forEach { (code, label) ->
                            FilterChip(
                                selected = bgMode == code,
                                onClick = { bgMode = code },
                                label = { Text(label, fontSize = 10.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Text("شفافیت پس‌زمینه: ${(bgOpacity * 100).toInt().toPersianDigits()}٪", fontSize = 11.sp, color = MoalemYarColors.Ivory)
                    Slider(
                        value = bgOpacity,
                        onValueChange = { bgOpacity = it },
                        valueRange = 0.05f..0.95f,
                        colors = SliderDefaults.colors(thumbColor = MoalemYarColors.Gold, activeTrackColor = MoalemYarColors.Gold)
                    )
                }

                // اندازه و جهت صفحه
                EditableDropdownField(
                    value = pageSize.persianLabel,
                    onValueChange = { label ->
                        StudioPageSizePreset.entries.firstOrNull { it.persianLabel == label }?.let { pageSize = it }
                    },
                    label = "اندازه صفحه",
                    options = StudioPageSizePreset.entries.map { it.persianLabel },
                    modifier = Modifier.fillMaxWidth()
                )
                if (pageSize == StudioPageSizePreset.CUSTOM) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customWText,
                            onValueChange = { customWText = it.filter(Char::isDigit).take(4) },
                            label = { Text("عرض (pt)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = myClassFieldColors(),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customHText,
                            onValueChange = { customHText = it.filter(Char::isDigit).take(4) },
                            label = { Text("ارتفاع (pt)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = myClassFieldColors(),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                EditableDropdownField(
                    value = orientation.persianLabel,
                    onValueChange = { label ->
                        StudioPageOrientation.entries.firstOrNull { it.persianLabel == label }?.let { orientation = it }
                    },
                    label = "جهت صفحه",
                    options = StudioPageOrientation.entries.map { it.persianLabel },
                    modifier = Modifier.fillMaxWidth()
                )

                // مقیاس فونت و حاشیه‌ها
                Text("مقیاس اندازه متن: ${(fontScale * 100).toInt().toPersianDigits()}٪", fontSize = 11.sp, color = MoalemYarColors.Ivory)
                Slider(
                    value = fontScale,
                    onValueChange = { fontScale = it },
                    valueRange = 0.8f..1.4f,
                    colors = SliderDefaults.colors(thumbColor = MoalemYarColors.Gold, activeTrackColor = MoalemYarColors.Gold)
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "فشرده" to Triple(20f, 28f, 20f),
                        "استاندارد" to Triple(32f, 44f, 30f),
                        "عریض" to Triple(46f, 56f, 42f)
                    ).forEach { (label, vals) ->
                        val active = kotlin.math.abs(marginTop - vals.first) < 3f && kotlin.math.abs(marginSide - vals.third) < 3f
                        FilterChip(
                            selected = active,
                            onClick = { marginTop = vals.first; marginBottom = vals.second; marginSide = vals.third },
                            label = { Text("حاشیه $label", fontSize = 10.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // متن دلخواه سربرگ و پانویس
                OutlinedTextField(
                    value = headerText,
                    onValueChange = { headerText = it },
                    label = { Text("برچسب سفارشی سربرگ (اختیاری)") },
                    colors = myClassFieldColors(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = footerText,
                    onValueChange = { footerText = it },
                    label = { Text("متن سفارشی پانویس (اختیاری)") },
                    colors = myClassFieldColors(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (editorKind == StudioEditorKind.FLASHCARD) {
                    Text("تنظیمات چاپ فلش‌کارت", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.GoldLight)
                    Text("حالت چاپ کارت‌ها", fontSize = 11.sp, color = MoalemYarColors.Ivory)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "duplex" to "پشت‌ورو آینه‌ای",
                            "foldable" to "تاکردنی کنار هم",
                            "single" to "فقط روی کارت"
                        ).forEach { (code, lbl) ->
                            FilterChip(
                                selected = flashcardPrintMode == code,
                                onClick = { flashcardPrintMode = code },
                                label = { Text(lbl, fontSize = 9.5.sp, maxLines = 1) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("flashcard_print_mode_$code")
                            )
                        }
                    }
                    Text(
                        text = when (flashcardPrintMode) {
                            "foldable" -> "یک‌رو چاپ می‌شود؛ دور کادر را ببرید، از خط‌چین وسط تا بزنید و بچسبانید (نیاز به چاپگر دورو نیست)."
                            "single" -> "فقط روی کارت‌ها چاپ می‌شود؛ مناسب بازی‌های حافظه یا نوشتن دستی پاسخ."
                            else -> "صفحه روی کارت و پشت کارت به‌صورت دقیق و آینه‌ای برای چاپگر دورو تولید می‌شوند."
                        },
                        fontSize = 10.sp,
                        color = MoalemYarColors.Ivory.copy(alpha = 0.8f)
                    )
                    if (flashcardPrintMode == "duplex") {
                        Text("جهت برگرداندن کاغذ در چاپگر", fontSize = 11.sp, color = MoalemYarColors.Ivory)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("long_edge" to "لبه بلند", "short_edge" to "لبه کوتاه").forEach { (code, lbl) ->
                                FilterChip(
                                    selected = flashcardDuplexFlip == code,
                                    onClick = { flashcardDuplexFlip = code },
                                    label = { Text(lbl, fontSize = 10.5.sp) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("flashcard_duplex_flip_$code")
                                )
                            }
                        }
                        val isLandscape = orientation == StudioPageOrientation.LANDSCAPE
                        val mirrorTip = if ((!isLandscape && flashcardDuplexFlip == "long_edge") || (isLandscape && flashcardDuplexFlip == "short_edge")) {
                            "پیشنهاد برای حالت فعلی: ستون‌ها به‌طور خودکار آینه‌ای می‌شوند."
                        } else {
                            "پیشنهاد برای حالت فعلی: ردیف‌ها به‌طور خودکار آینه‌ای می‌شوند."
                        }
                        Text(mirrorTip, fontSize = 10.sp, color = MoalemYarColors.GoldLight.copy(alpha = 0.9f))
                    }
                    Text(
                        text = if (flashcardPrintMode == "foldable") "تعداد جفت کارت در هر صفحه" else "شبکه کارت‌ها در هر صفحه",
                        fontSize = 11.sp,
                        color = MoalemYarColors.Ivory
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val gridOptions = if (flashcardPrintMode == "foldable") {
                            listOf("2x3" to "۳ جفت (بزرگ)", "2x4" to "۴ جفت (استاندارد)", "3x3" to "۵ جفت (فشرده)")
                        } else {
                            listOf("2x4" to "۲×۴ (۸ کارت)", "2x3" to "۲×۳ (۶ کارت)", "3x3" to "۳×۳ (۹ کارت)")
                        }
                        gridOptions.forEach { (code, lbl) ->
                            FilterChip(
                                selected = flashcardGrid == code,
                                onClick = { flashcardGrid = code },
                                label = { Text(lbl, fontSize = 9.5.sp, maxLines = 1) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            )
                        }
                    }
                    SettingsToggleRow("نمایش سربرگ روی صفحه فلش‌کارت", flashcardShowHeader) { flashcardShowHeader = it }
                }

                // نوع سربرگ هوشمند متناسب با برگه
                val resolvedHeader = headerStyle.resolveFor(category)
                Text("الگوی سربرگ صفحه", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.GoldLight)
                EditableDropdownField(
                    value = headerStyle.persianLabel,
                    onValueChange = { label ->
                        ir.moalemyar.app.data.local.StudioHeaderStyle.entries
                            .firstOrNull { it.persianLabel == label }
                            ?.let { headerStyle = it }
                    },
                    label = "سبک سربرگ",
                    options = ir.moalemyar.app.data.local.StudioHeaderStyle.entries.map { it.persianLabel },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = if (headerStyle == ir.moalemyar.app.data.local.StudioHeaderStyle.AUTO) {
                        "برای «${category.persianTitle}»، به‌صورت خودکار «${resolvedHeader.persianLabel}» اعمال می‌شود."
                    } else {
                        headerStyle.description
                    },
                    fontSize = 10.5.sp,
                    color = MoalemYarColors.Ivory.copy(alpha = 0.8f)
                )

                // فاصله و جداکننده سؤالات (مناسب کاربرگ، ریاضی و خواندن)
                if (editorKind in setOf(StudioEditorKind.WORKSHEET, StudioEditorKind.MATH, StudioEditorKind.READING)) {
                    Text(
                        "فاصله بین سؤالات: ${questionSpacingPt.toInt().toPersianDigits()} واحد",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MoalemYarColors.GoldLight
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("فشرده" to 8f, "استاندارد" to 14f, "باز" to 22f).forEach { (lbl, valPt) ->
                            FilterChip(
                                selected = kotlin.math.abs(questionSpacingPt - valPt) < 2f,
                                onClick = { questionSpacingPt = valPt },
                                label = { Text(lbl, fontSize = 10.sp) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            )
                        }
                    }
                    Slider(
                        value = questionSpacingPt.coerceIn(4f, 32f),
                        onValueChange = { questionSpacingPt = it },
                        valueRange = 4f..32f,
                        colors = SliderDefaults.colors(thumbColor = MoalemYarColors.Gold, activeTrackColor = MoalemYarColors.Gold)
                    )
                    Text("جداسازی بصری پرسش‌ها", fontSize = 11.sp, color = MoalemYarColors.Ivory)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("clean" to "ساده", "divider" to "خط جداکننده", "card" to "کادر مجزا").forEach { (code, lbl) ->
                            FilterChip(
                                selected = questionStyle == code,
                                onClick = { questionStyle = code },
                                label = { Text(lbl, fontSize = 10.sp) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                SettingsToggleRow("چاپ سربرگ", showHeader) { showHeader = it }
                if (showHeader && resolvedHeader in setOf(
                        ir.moalemyar.app.data.local.StudioHeaderStyle.SCHOOL_FORMAL,
                        ir.moalemyar.app.data.local.StudioHeaderStyle.LITERACY_COMPACT
                    )
                ) {
                    SettingsToggleRow("نمایش «باسمه تعالی» بالای سربرگ", showBismillah) { showBismillah = it }
                }
                SettingsToggleRow("چاپ متن پانویس", showFooter) { showFooter = it }
                if (showFooter && footerText.isBlank()) {
                    SettingsToggleRow("درج نام «معلم‌یار» در پانویس خالی", showAppBrandingInFooter) { showAppBrandingInFooter = it }
                }
                SettingsToggleRow("چاپ شماره صفحه", showPageNumbers) { showPageNumbers = it }
                SettingsToggleRow("کادر تزئینی دور صفحه", showBorderFrame) { showBorderFrame = it }
                SettingsToggleRow("نمایش امتیاز کنار پرسش‌ها", showAnswerPoints) { showAnswerPoints = it }
                SettingsToggleRow("حالت سیاه و سفید (اقتصادی)", grayscale) { grayscale = it }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val customW = customWText.toFloatOrNull()?.coerceIn(300f, 1400f) ?: currentSettings.customWidthPt
                    val customH = customHText.toFloatOrNull()?.coerceIn(300f, 1800f) ?: currentSettings.customHeightPt
                    onSave(
                        currentSettings.copy(
                            visualTheme = visualTheme,
                            pageSize = pageSize,
                            customWidthPt = customW,
                            customHeightPt = customH,
                            orientation = orientation,
                            marginTopPt = marginTop,
                            marginBottomPt = marginBottom,
                            marginStartPt = marginSide,
                            marginEndPt = marginSide,
                            fontScale = fontScale,
                            headerText = headerText.trim(),
                            footerText = footerText.trim(),
                            showHeader = showHeader,
                            showFooter = showFooter,
                            showPageNumbers = showPageNumbers,
                            showBorderFrame = showBorderFrame,
                            showAnswerPoints = showAnswerPoints,
                            grayscale = grayscale,
                            flashcardGrid = flashcardGrid,
                            flashcardShowHeader = flashcardShowHeader,
                            flashcardPrintMode = flashcardPrintMode,
                            flashcardDuplexFlip = flashcardDuplexFlip,
                            backgroundAssetPath = bgPath,
                            backgroundAssetOpacity = bgOpacity,
                            backgroundAssetMode = bgMode,
                            headerStyle = headerStyle,
                            showBismillah = showBismillah,
                            questionSpacingPt = questionSpacingPt,
                            questionStyle = questionStyle,
                            showAppBrandingInFooter = showAppBrandingInFooter
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("اعمال تنظیمات", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )

    if (showAssetPicker) {
        val allAssets = remember { StudioAssetsManager.getAllAssets(context) }
        AlertDialog(
            onDismissRequest = { showAssetPicker = false },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("انتخاب از دارایی‌های استودیو", fontWeight = FontWeight.Bold) },
            text = {
                if (allAssets.isEmpty()) {
                    Text("هنوز تصویر یا PDF مرجعی در استودیو بارگذاری نشده است.", fontSize = 12.sp)
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allAssets.forEach { asset: StudioAssetRecord ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MoalemYarColors.Forest)
                                    .clickable {
                                        bgPath = asset.filePath
                                        bgStatus = "انتخاب شد: ${asset.displayName}"
                                        showAssetPicker = false
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    if (asset.assetType == "pdf_reference") Icons.Default.PictureAsPdf else Icons.Default.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = MoalemYarColors.GoldLight,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(asset.displayName, fontSize = 12.sp, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAssetPicker = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("بستن", color = MoalemYarColors.GoldLight)
                }
            }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.sp, color = MoalemYarColors.Ivory, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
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
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان قالب") },
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("توضیحات قالب") },
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title.trim().ifBlank { defaultTitle }, description.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("ذخیره در قالب‌ها", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}
