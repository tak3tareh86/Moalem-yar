package ir.moalemyar.app.ui.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ir.moalemyar.app.data.local.ExamQuestionDetailRecord
import ir.moalemyar.app.data.local.ExamRecord
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.ExamPdfSettings
import ir.moalemyar.app.util.TeacherPdfAndShareUtils
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private fun copyLogoToInternalStorage(context: Context, uri: Uri): String {
    val target = File(context.filesDir, "exam_school_logo.png")
    val input = context.contentResolver.openInputStream(uri)
        ?: error("امکان خواندن تصویر لوگو وجود ندارد.")
    input.use { stream ->
        FileOutputStream(target).use { out ->
            stream.copyTo(out)
        }
    }
    return target.absolutePath
}

private fun decodeLogoThumb(rawPath: String): Bitmap? {
    if (rawPath.isBlank()) return null
    return runCatching {
        val file = File(rawPath)
        if (!file.exists()) return@runCatching null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var sample = 1
        while (bounds.outWidth / sample > 240 || bounds.outHeight / sample > 240) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample.coerceAtLeast(1) }
        BitmapFactory.decodeFile(file.absolutePath, opts)
    }.getOrNull()
}

private fun questionTypeLabel(type: String): String = when (type) {
    "mcq" -> "تستی"
    "short" -> "کوتاه‌پاسخ"
    "essay" -> "تشریحی"
    "true_false" -> "صحیح/غلط"
    else -> "سؤال"
}

@Composable
internal fun ExamPreviewDialog(
    exam: ExamRecord,
    questions: List<ExamQuestionDetailRecord>,
    classTitle: String,
    onDismiss: () -> Unit,
    onExportedMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) {
        context.getSharedPreferences("exam_pdf_settings", Context.MODE_PRIVATE)
    }

    var schoolName by remember { mutableStateOf(prefs.getString("school_name", "").orEmpty()) }
    var debouncedSchoolName by remember { mutableStateOf(schoolName) }
    var logoUri by remember { mutableStateOf(prefs.getString("logo_uri", "").orEmpty()) }
    var fontScale by remember { mutableFloatStateOf(prefs.getFloat("font_scale", 1f).coerceIn(0.9f, 1.2f)) }
    var grayscale by remember { mutableStateOf(prefs.getBoolean("grayscale", false)) }
    var compactMargins by remember { mutableStateOf(prefs.getBoolean("compact_margins", false)) }

    val hasAnswers = remember(questions) { questions.any { it.answerText.isNotBlank() } }
    var previewAnswerKey by remember(hasAnswers) { mutableStateOf(false) }
    var activeTab by remember { mutableIntStateOf(0) } // 0=پیش‌نمایش, 1=تنظیمات چاپ, 2=فهرست سؤال‌ها
    var zoomedIn by remember { mutableStateOf(false) }

    var previewFile by remember { mutableStateOf<File?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewPage by remember { mutableIntStateOf(0) }
    var previewPageCount by remember { mutableIntStateOf(0) }
    var previewError by remember { mutableStateOf<String?>(null) }
    var previewLoading by remember { mutableStateOf(false) }
    var pageRendering by remember { mutableStateOf(false) }
    var retryToken by remember { mutableIntStateOf(0) }
    var actionBusy by remember { mutableStateOf(false) }
    var localStatus by remember { mutableStateOf<Pair<String, Boolean>?>(null) } // message to isError

    val renderMutex = remember { Mutex() }
    val createdFiles = remember { mutableListOf<File>() }
    val logoThumb = remember(logoUri) { decodeLogoThumb(logoUri) }

    // تأخیر کوتاه هنگام تایپ نام مدرسه تا بازسازی پیش‌نمایش روان باشد
    LaunchedEffect(schoolName) {
        delay(300L)
        debouncedSchoolName = schoolName
    }

    // ذخیره خودکار تنظیمات چاپ هنگام تغییر
    LaunchedEffect(debouncedSchoolName, logoUri, fontScale, grayscale, compactMargins) {
        prefs.edit()
            .putString("school_name", debouncedSchoolName.trim())
            .putString("logo_uri", logoUri)
            .putFloat("font_scale", fontScale)
            .putBoolean("grayscale", grayscale)
            .putBoolean("compact_margins", compactMargins)
            .apply()
    }

    // پاکسازی پیام وضعیت داخلی پس از چند ثانیه
    LaunchedEffect(localStatus) {
        if (localStatus != null) {
            delay(4000L)
            localStatus = null
        }
    }

    // ساخت فایل PDF و رندر اولین صفحه (بدون recycle دستی روی Bitmap نمایش‌داده‌شده در Compose)
    val effectiveSettings = remember(debouncedSchoolName, logoUri, fontScale, grayscale, compactMargins) {
        ExamPdfSettings(
            schoolName = debouncedSchoolName.trim(),
            logoUri = logoUri,
            fontScale = fontScale,
            grayscale = grayscale,
            compactMargins = compactMargins
        )
    }

    LaunchedEffect(exam.id, exam.title, exam.subject, exam.examDateShamsi, exam.durationMinutes, exam.totalScore, exam.instructions, questions, effectiveSettings, previewAnswerKey, retryToken) {
        if (questions.isEmpty()) {
            previewLoading = false
            pageRendering = false
            previewBitmap = null
            previewFile = null
            previewPageCount = 0
            previewPage = 0
            previewError = null
            return@LaunchedEffect
        }
        previewLoading = true
        previewError = null
        val targetPage = previewPage
        val buildResult = withContext(Dispatchers.IO) {
            renderMutex.withLock {
                runCatching {
                    val file = TeacherPdfAndShareUtils.createExamPreviewFile(
                        context = context,
                        title = exam.title,
                        subject = exam.subject,
                        classTitle = classTitle,
                        examDate = exam.examDateShamsi,
                        durationMinutes = exam.durationMinutes,
                        totalScore = exam.totalScore,
                        instructions = exam.instructions,
                        questions = questions,
                        includeAnswerKey = previewAnswerKey && hasAnswers,
                        settings = effectiveSettings
                    )
                    val (bmp, count) = TeacherPdfAndShareUtils.renderExamPreviewPage(file, targetPage)
                    Triple(file, bmp, count)
                }
            }
        }
        buildResult.onSuccess { (file, bmp, count) ->
            synchronized(createdFiles) { createdFiles.add(file) }
            previewFile = file
            previewBitmap = bmp
            previewPageCount = count
            previewPage = targetPage.coerceIn(0, (count - 1).coerceAtLeast(0))
            previewError = null
        }.onFailure { err ->
            previewError = err.message ?: "ساخت پیش‌نمایش PDF ممکن نشد."
        }
        previewLoading = false
    }

    // رندر مجدد هنگام ورق زدن بین صفحات
    LaunchedEffect(previewPage) {
        val file = previewFile ?: return@LaunchedEffect
        if (previewLoading || !file.exists()) return@LaunchedEffect
        pageRendering = true
        previewError = null
        val renderRes = withContext(Dispatchers.IO) {
            renderMutex.withLock {
                runCatching {
                    TeacherPdfAndShareUtils.renderExamPreviewPage(file, previewPage)
                }
            }
        }
        renderRes.onSuccess { (bmp, count) ->
            previewBitmap = bmp
            previewPageCount = count
            previewError = null
        }.onFailure { err ->
            previewError = err.message ?: "نمایش این صفحه ممکن نشد."
        }
        pageRendering = false
    }

    // پاکسازی فایل‌های موقت هنگام بسته شدن دیالوگ
    DisposableEffect(Unit) {
        onDispose {
            synchronized(createdFiles) {
                createdFiles.forEach { runCatching { it.delete() } }
                createdFiles.clear()
            }
        }
    }

    fun currentExportSettings() = ExamPdfSettings(
        schoolName = schoolName.trim(),
        logoUri = logoUri,
        fontScale = fontScale,
        grayscale = grayscale,
        compactMargins = compactMargins
    )

    fun persistSettingsNow(s: ExamPdfSettings) {
        prefs.edit()
            .putString("school_name", s.schoolName)
            .putString("logo_uri", s.logoUri)
            .putFloat("font_scale", s.fontScale)
            .putBoolean("grayscale", s.grayscale)
            .putBoolean("compact_margins", s.compactMargins)
            .apply()
    }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val copyRes = withContext(Dispatchers.IO) {
                    runCatching { copyLogoToInternalStorage(context, uri) }
                }
                copyRes.onSuccess { savedPath ->
                    logoUri = savedPath
                    localStatus = "لوگوی مدرسه انتخاب و روی برگه اعمال شد." to false
                }.onFailure { err ->
                    localStatus = (err.message ?: "بارگذاری تصویر لوگو ممکن نشد.") to true
                }
            }
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) {
            val isTeacher = previewAnswerKey && hasAnswers
            val settings = currentExportSettings()
            persistSettingsNow(settings)
            actionBusy = true
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        TeacherPdfAndShareUtils.exportExamPdf(
                            context = context,
                            destination = uri,
                            title = exam.title,
                            subject = exam.subject,
                            classTitle = classTitle,
                            examDate = exam.examDateShamsi,
                            durationMinutes = exam.durationMinutes,
                            totalScore = exam.totalScore,
                            instructions = exam.instructions,
                            questions = questions,
                            includeAnswerKey = isTeacher,
                            settings = settings
                        )
                    }
                }
                actionBusy = false
                res.onSuccess {
                    val msg = if (isTeacher) {
                        "نسخه آموزگار (با پاسخ‌نامه) با موفقیت ذخیره شد."
                    } else {
                        "نسخه دانش‌آموز (بدون پاسخ‌نامه) با موفقیت ذخیره شد."
                    }
                    localStatus = msg to false
                    onExportedMessage(msg)
                }.onFailure { err ->
                    val msg = err.message ?: "ذخیره فایل PDF انجام نشد."
                    localStatus = msg to true
                }
            }
        }
    }

    fun handleSharePdf() {
        if (questions.isEmpty() || actionBusy) return
        val isTeacher = previewAnswerKey && hasAnswers
        val settings = currentExportSettings()
        persistSettingsNow(settings)
        actionBusy = true
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val fileName = "moalemyar_exam_${exam.id}_${if (isTeacher) "teacher" else "student"}.pdf"
                    TeacherPdfAndShareUtils.shareCachePdf(context, fileName) { outUri ->
                        TeacherPdfAndShareUtils.exportExamPdf(
                            context = context,
                            destination = outUri,
                            title = exam.title,
                            subject = exam.subject,
                            classTitle = classTitle,
                            examDate = exam.examDateShamsi,
                            durationMinutes = exam.durationMinutes,
                            totalScore = exam.totalScore,
                            instructions = exam.instructions,
                            questions = questions,
                            includeAnswerKey = isTeacher,
                            settings = settings
                        )
                    }
                }
            }
            actionBusy = false
            res.onFailure { err ->
                localStatus = (err.message ?: "اشتراک‌گذاری PDF انجام نشد.") to true
            }
        }
    }

    fun handlePrintPdf() {
        if (questions.isEmpty() || actionBusy) return
        val isTeacher = previewAnswerKey && hasAnswers
        val settings = currentExportSettings()
        persistSettingsNow(settings)
        actionBusy = true
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching {
                    val freshFile = TeacherPdfAndShareUtils.createExamPreviewFile(
                        context = context,
                        title = exam.title,
                        subject = exam.subject,
                        classTitle = classTitle,
                        examDate = exam.examDateShamsi,
                        durationMinutes = exam.durationMinutes,
                        totalScore = exam.totalScore,
                        instructions = exam.instructions,
                        questions = questions,
                        includeAnswerKey = isTeacher,
                        settings = settings
                    )
                    synchronized(createdFiles) { createdFiles.add(freshFile) }
                    freshFile
                }
            }
            actionBusy = false
            res.onSuccess { file ->
                runCatching {
                    val jobTitle = "${exam.title}_${if (isTeacher) "معلم" else "دانش‌آموز"}"
                    TeacherPdfAndShareUtils.printExamPdf(context, file, jobTitle)
                }.onFailure { err ->
                    localStatus = (err.message ?: "باز کردن صفحه چاپ انجام نشد.") to true
                }
            }.onFailure { err ->
                localStatus = (err.message ?: "آماده‌سازی فایل چاپ انجام نشد.") to true
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 520.dp)
                .fillMaxHeight(0.92f)
                .shadow(
                    elevation = 18.dp,
                    shape = RoundedCornerShape(26.dp),
                    ambientColor = MoalemYarColors.Gold.copy(alpha = 0.25f),
                    spotColor = MoalemYarColors.ForestDeep.copy(alpha = 0.45f)
                )
                .testTag("exam_preview_dialog"),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.2.dp, MoalemYarColors.Gold.copy(alpha = 0.72f), RoundedCornerShape(26.dp))
            ) {
                // هدر زمردی-طلایی
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MoalemYarGradients.darkSurface)
                        .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MoalemYarColors.Gold.copy(alpha = 0.2f))
                                    .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.PictureAsPdf,
                                    contentDescription = null,
                                    tint = MoalemYarColors.GoldLight,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = exam.title,
                                    color = MoalemYarColors.GoldLight,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val meta = listOfNotNull(
                                    exam.subject.ifBlank { "عمومی" },
                                    classTitle.ifBlank { null },
                                    exam.durationMinutes.takeIf { it > 0 }?.let { "${it.toPersianDigits()} دقیقه" },
                                    "${exam.totalScore.toString().removeSuffix(".0").toPersianDigits()} نمره"
                                ).joinToString(" • ")
                                Text(
                                    text = meta,
                                    color = MoalemYarColors.OnDark.copy(alpha = 0.8f),
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("exam_preview_close_button")
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "بستن پیش‌نمایش",
                                tint = MoalemYarColors.GoldLight,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    // سوئیچ نسخه دانش‌آموز / نسخه معلم
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(MoalemYarColors.ForestDeep.copy(alpha = 0.52f))
                            .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(13.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        VersionToggleSegment(
                            label = "نسخه دانش‌آموز",
                            selected = !previewAnswerKey,
                            enabled = true,
                            testTag = "exam_preview_student_toggle",
                            onClick = { previewAnswerKey = false },
                            modifier = Modifier.weight(1f)
                        )
                        VersionToggleSegment(
                            label = if (hasAnswers) "نسخه معلم (با پاسخ)" else "نسخه معلم (بدون پاسخ)",
                            selected = previewAnswerKey && hasAnswers,
                            enabled = hasAnswers,
                            testTag = "exam_preview_teacher_toggle",
                            onClick = {
                                if (hasAnswers) {
                                    previewAnswerKey = true
                                } else {
                                    localStatus = "برای این آزمون هنوز پاسخی ثبت نشده است." to true
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // تب‌بندی ۳گانه مدرن: پیش‌نمایش، تنظیمات چاپ، فهرست سؤال‌ها
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MoalemYarColors.Cream)
                        .border(0.6.dp, MoalemYarColors.Gold.copy(alpha = 0.25f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PreviewTabButton(
                        icon = Icons.Default.Visibility,
                        label = "پیش‌نمایش",
                        selected = activeTab == 0,
                        testTag = "exam_preview_tab_sheet",
                        onClick = { activeTab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    PreviewTabButton(
                        icon = Icons.Default.Settings,
                        label = "تنظیمات چاپ",
                        selected = activeTab == 1,
                        testTag = "exam_preview_tab_settings",
                        onClick = { activeTab = 1 },
                        modifier = Modifier.weight(1f)
                    )
                    PreviewTabButton(
                        icon = Icons.Default.FormatListNumbered,
                        label = "سؤال‌ها (${questions.size.toPersianDigits()})",
                        selected = activeTab == 2,
                        testTag = "exam_preview_tab_questions",
                        onClick = { activeTab = 2 },
                        modifier = Modifier.weight(1f)
                    )
                }

                // پیام وضعیت داخلی
                AnimatedVisibility(visible = localStatus != null) {
                    localStatus?.let { (msg, isError) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isError) Color(0xFFFDECEC) else Color(0xFFE6F4EE))
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isError) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = if (isError) Color(0xFFB3261E) else MoalemYarColors.Emerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = msg,
                                color = if (isError) Color(0xFF8C1D18) else MoalemYarColors.ForestDeep,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // بدنه اصلی تب‌ها
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(if (activeTab == 0) Color(0xFFE4EBE8) else MoalemYarColors.IvoryLight)
                ) {
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "exam_preview_tab_content"
                    ) { tab ->
                        when (tab) {
                            0 -> ExamSheetPreviewPane(
                                questionsEmpty = questions.isEmpty(),
                                bitmap = previewBitmap,
                                isLoading = previewLoading,
                                isPageRendering = pageRendering,
                                error = previewError,
                                currentPage = previewPage,
                                pageCount = previewPageCount,
                                zoomedIn = zoomedIn,
                                onToggleZoom = { zoomedIn = !zoomedIn },
                                onRetry = { retryToken++ },
                                onPrevPage = { previewPage = (previewPage - 1).coerceAtLeast(0) },
                                onNextPage = { previewPage = (previewPage + 1).coerceAtMost((previewPageCount - 1).coerceAtLeast(0)) }
                            )

                            1 -> ExamPrintSettingsPane(
                                schoolName = schoolName,
                                onSchoolNameChange = { schoolName = it },
                                logoUri = logoUri,
                                logoThumb = logoThumb,
                                onPickLogo = {
                                    logoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onClearLogo = {
                                    runCatching {
                                        val f = File(context.filesDir, "exam_school_logo.png")
                                        if (f.exists()) f.delete()
                                    }
                                    logoUri = ""
                                    localStatus = "لوگوی مدرسه حذف شد." to false
                                },
                                fontScale = fontScale,
                                onFontScaleChange = { fontScale = it },
                                grayscale = grayscale,
                                onGrayscaleChange = { grayscale = it },
                                compactMargins = compactMargins,
                                onCompactMarginsChange = { compactMargins = it },
                                onResetDefaults = {
                                    schoolName = ""
                                    logoUri = ""
                                    fontScale = 1f
                                    grayscale = false
                                    compactMargins = false
                                    localStatus = "تنظیمات چاپ به حالت پیش‌فرض برگشت." to false
                                }
                            )

                            else -> ExamQuestionsListPane(
                                exam = exam,
                                questions = questions,
                                showAnswers = previewAnswerKey && hasAnswers
                            )
                        }
                    }
                }

                // فوتر ثابت عملیات اصلی: ذخیره PDF، چاپ و اشتراک‌گذاری
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MoalemYarColors.IvoryLight)
                        .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.35f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                val suffix = if (previewAnswerKey && hasAnswers) "نسخه_معلم" else "نسخه_دانش‌آموز"
                                savePdfLauncher.launch("${exam.title}_$suffix.pdf")
                            },
                            enabled = questions.isNotEmpty() && !actionBusy,
                            shape = RoundedCornerShape(13.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MoalemYarColors.Emerald,
                                contentColor = MoalemYarColors.GoldLight
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1.45f)
                                .heightIn(min = 48.dp)
                                .testTag("exam_save_pdf_button")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (previewAnswerKey && hasAnswers) "ذخیره PDF معلم" else "ذخیره PDF دانش‌آموز",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = { handlePrintPdf() },
                            enabled = questions.isNotEmpty() && !actionBusy,
                            shape = RoundedCornerShape(13.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("exam_print_pdf_button")
                        ) {
                            Icon(
                                Icons.Default.Print,
                                contentDescription = "چاپ آزمون",
                                tint = MoalemYarColors.ForestDeep,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("چاپ", color = MoalemYarColors.ForestDeep, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { handleSharePdf() },
                            enabled = questions.isNotEmpty() && !actionBusy,
                            shape = RoundedCornerShape(13.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("exam_share_pdf_button")
                        ) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = "اشتراک‌گذاری PDF",
                                tint = MoalemYarColors.Emerald,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    if (actionBusy) {
                        Text(
                            text = "در حال آماده‌سازی فایل PDF…",
                            color = MoalemYarColors.MutedInk,
                            fontSize = 10.5.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VersionToggleSegment(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) MoalemYarColors.Gold else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = when {
                selected -> MoalemYarColors.ForestDeep
                enabled -> MoalemYarColors.OnDark.copy(alpha = 0.88f)
                else -> MoalemYarColors.OnDark.copy(alpha = 0.45f)
            },
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PreviewTabButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MoalemYarColors.Emerald else MoalemYarColors.IvoryLight)
            .border(
                width = 0.9.dp,
                color = if (selected) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.3f),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            color = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ExamSheetPreviewPane(
    questionsEmpty: Boolean,
    bitmap: Bitmap?,
    isLoading: Boolean,
    isPageRendering: Boolean,
    error: String?,
    currentPage: Int,
    pageCount: Int,
    zoomedIn: Boolean,
    onToggleZoom: () -> Unit,
    onRetry: () -> Unit,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when {
            questionsEmpty -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MoalemYarColors.Cream)
                            .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.4f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.PictureAsPdf,
                            contentDescription = null,
                            tint = MoalemYarColors.Emerald,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "هنوز سؤالی به این آزمون اضافه نشده است",
                        color = MoalemYarColors.ForestDeep,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "برای ساخت برگه چاپی و پیش‌نمایش PDF، ابتدا از دکمه ویرایش آزمون سؤال‌ها را انتخاب کنید.",
                        color = MoalemYarColors.MutedInk,
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            error != null -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = Color(0xFFB3261E),
                        modifier = Modifier.size(42.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = error,
                        color = Color(0xFF8C1D18),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onRetry,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MoalemYarColors.Emerald,
                            contentColor = MoalemYarColors.GoldLight
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("تلاش مجدد", fontWeight = FontWeight.Bold)
                    }
                }
            }

            isLoading && bitmap == null -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(
                        color = MoalemYarColors.Emerald,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "در حال ساخت پیش‌نمایش واقعی برگه A4…",
                        color = MoalemYarColors.ForestDeep,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            bitmap != null -> {
                val verticalScroll = rememberScrollState()
                val horizontalScroll = rememberScrollState()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFD8E1DD))
                        .border(0.8.dp, MoalemYarColors.ForestDeep.copy(alpha = 0.12f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(verticalScroll)
                            .then(if (zoomedIn) Modifier.horizontalScroll(horizontalScroll) else Modifier)
                            .padding(12.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "پیش‌نمایش صفحه ${(currentPage + 1).toPersianDigits()} آزمون",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .then(
                                    if (zoomedIn) Modifier.width(580.dp)
                                    else Modifier.fillMaxWidth()
                                )
                                .aspectRatio(595f / 842f)
                                .shadow(8.dp, RoundedCornerShape(6.dp))
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White)
                                .clickable { onToggleZoom() }
                        )
                    }

                    if (isLoading || isPageRendering) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 12.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MoalemYarColors.ForestDeep.copy(alpha = 0.88f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = MoalemYarColors.GoldLight,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    "در حال به‌روزرسانی برگه…",
                                    color = MoalemYarColors.GoldLight,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // دکمه شناور بزرگنمایی
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .size(48.dp)
                            .shadow(4.dp, CircleShape)
                            .clip(CircleShape)
                            .background(MoalemYarColors.ForestDeep)
                            .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.6f), CircleShape)
                            .clickable { onToggleZoom() }
                            .testTag("exam_preview_zoom_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (zoomedIn) Icons.Default.ZoomOut else Icons.Default.ZoomIn,
                            contentDescription = if (zoomedIn) "کوچک‌نمایی برگه" else "بزرگنمایی برگه",
                            tint = MoalemYarColors.GoldLight,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // نوار ورق‌زدن بین صفحات
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MoalemYarColors.IvoryLight)
                        .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onPrevPage,
                        enabled = currentPage > 0 && !isPageRendering,
                        modifier = Modifier.testTag("exam_preview_prev_page")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "صفحه قبل",
                            tint = if (currentPage > 0) MoalemYarColors.ForestDeep else MoalemYarColors.MutedInk.copy(alpha = 0.4f)
                        )
                    }
                    Text(
                        text = "صفحه ${(currentPage + 1).toPersianDigits()} از ${pageCount.coerceAtLeast(1).toPersianDigits()}  •  برگه A4",
                        color = MoalemYarColors.ForestDeep,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = onNextPage,
                        enabled = currentPage + 1 < pageCount && !isPageRendering,
                        modifier = Modifier.testTag("exam_preview_next_page")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "صفحه بعد",
                            tint = if (currentPage + 1 < pageCount) MoalemYarColors.ForestDeep else MoalemYarColors.MutedInk.copy(alpha = 0.4f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamPrintSettingsPane(
    schoolName: String,
    onSchoolNameChange: (String) -> Unit,
    logoUri: String,
    logoThumb: Bitmap?,
    onPickLogo: () -> Unit,
    onClearLogo: () -> Unit,
    fontScale: Float,
    onFontScaleChange: (Float) -> Unit,
    grayscale: Boolean,
    onGrayscaleChange: (Boolean) -> Unit,
    compactMargins: Boolean,
    onCompactMarginsChange: (Boolean) -> Unit,
    onResetDefaults: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // بخش سربرگ مدرسه و لوگو
        SettingsSectionCard(title = "سربرگ و مشخصات مدرسه") {
            OutlinedTextField(
                value = schoolName,
                onValueChange = onSchoolNameChange,
                label = { Text("نام مدرسه (اختیاری)") },
                placeholder = { Text("مثلاً دبستان شهید بهشتی") },
                singleLine = true,
                colors = lightCardFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exam_pdf_school_name_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MoalemYarColors.Cream)
                        .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (logoThumb != null) {
                        Image(
                            bitmap = logoThumb.asImageBitmap(),
                            contentDescription = "لوگوی انتخاب‌شده مدرسه",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                        )
                    } else {
                        Icon(
                            Icons.Default.Image,
                            contentDescription = null,
                            tint = MoalemYarColors.MutedInk,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Button(
                        onClick = onPickLogo,
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MoalemYarColors.Emerald,
                            contentColor = MoalemYarColors.GoldLight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("exam_pdf_pick_logo_button")
                    ) {
                        Text(
                            if (logoUri.isBlank()) "انتخاب لوگوی مدرسه" else "تغییر لوگوی مدرسه",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (logoUri.isNotBlank()) {
                        TextButton(
                            onClick = onClearLogo,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = Color(0xFFB3261E), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("حذف لوگو", color = Color(0xFFB3261E), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // بخش اندازه قلم و حاشیه
        SettingsSectionCard(title = "اندازه نوشته و حاشیه صفحه") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("اندازه نوشته سؤالات", color = MoalemYarColors.ForestDeep, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MoalemYarColors.Emerald)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        "${(fontScale * 100).toInt().toPersianDigits()}٪",
                        color = MoalemYarColors.GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Slider(
                value = fontScale,
                onValueChange = onFontScaleChange,
                valueRange = 0.9f..1.2f,
                steps = 2,
                colors = SliderDefaults.colors(
                    thumbColor = MoalemYarColors.Emerald,
                    activeTrackColor = MoalemYarColors.Emerald,
                    inactiveTrackColor = MoalemYarColors.Gold.copy(alpha = 0.3f)
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("کوچک" to 0.9f, "عادی" to 1.0f, "درشت" to 1.1f, "خیلی درشت" to 1.2f).forEach { (label, s) ->
                    val picked = kotlin.math.abs(fontScale - s) < 0.03f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.IvoryLight)
                            .border(
                                0.9.dp,
                                if (picked) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onFontScaleChange(s) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
                            fontSize = 10.sp,
                            fontWeight = if (picked) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))

            Text("حاشیه اطراف برگه A4", color = MoalemYarColors.ForestDeep, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MarginOptionCard(
                    title = "استاندارد",
                    subtitle = "مناسب چاپ رسمی",
                    selected = !compactMargins,
                    onClick = { onCompactMarginsChange(false) },
                    modifier = Modifier.weight(1f)
                )
                MarginOptionCard(
                    title = "کم (فشرده)",
                    subtitle = "صفحات کمتر",
                    selected = compactMargins,
                    onClick = { onCompactMarginsChange(true) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // بخش رنگ چاپ
        SettingsSectionCard(title = "حالت رنگ چاپ") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "چاپ سیاه‌وسفید",
                        color = MoalemYarColors.ForestDeep,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "مناسب دستگاه‌های تکثیر و صرفه‌جویی در تونر",
                        color = MoalemYarColors.MutedInk,
                        fontSize = 10.5.sp
                    )
                }
                Switch(
                    checked = grayscale,
                    onCheckedChange = onGrayscaleChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MoalemYarColors.GoldLight,
                        checkedTrackColor = MoalemYarColors.Emerald
                    )
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "تغییرات به‌صورت زنده ذخیره و روی پیش‌نمایش اعمال می‌شوند.",
                color = MoalemYarColors.MutedInk,
                fontSize = 10.5.sp,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onResetDefaults,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.RestartAlt, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("بازنشانی", color = MoalemYarColors.Emerald, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MoalemYarColors.Cream)
            .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = title,
            color = MoalemYarColors.ForestDeep,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.ExtraBold
        )
        content()
    }
}

@Composable
private fun MarginOptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) MoalemYarColors.Emerald else MoalemYarColors.IvoryLight)
            .border(
                1.dp,
                if (selected) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f),
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            title,
            color = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            subtitle,
            color = if (selected) MoalemYarColors.OnDark.copy(alpha = 0.8f) else MoalemYarColors.MutedInk,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun ExamQuestionsListPane(
    exam: ExamRecord,
    questions: List<ExamQuestionDetailRecord>,
    showAnswers: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (exam.instructions.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MoalemYarColors.Cream)
                    .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("دستورالعمل آزمون", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(exam.instructions, color = MoalemYarColors.Ink, fontSize = 11.5.sp)
            }
        }

        if (questions.isEmpty()) {
            Text(
                "هنوز سؤالی به این آزمون متصل نشده است.",
                color = MoalemYarColors.MutedInk,
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 24.dp)
            )
        } else {
            questions.forEachIndexed { idx, q ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp))
                        .background(MoalemYarColors.Cream)
                        .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.3f), RoundedCornerShape(15.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(MoalemYarColors.Emerald),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    (idx + 1).toPersianDigits(),
                                    color = MoalemYarColors.GoldLight,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                questionTypeLabel(q.questionType),
                                color = MoalemYarColors.MutedInk,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MoalemYarColors.Gold.copy(alpha = 0.25f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                "${q.score.toString().removeSuffix(".0").toPersianDigits()} نمره",
                                color = MoalemYarColors.ForestDeep,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = q.questionText.trim(),
                        color = MoalemYarColors.Ink,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )

                    if (q.questionType == "mcq" && q.optionsText.isNotBlank()) {
                        val opts = q.optionsText.split(Regex("[\\n|]+")).map { it.trim() }.filter { it.isNotBlank() }
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            opts.forEach { opt ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .border(1.dp, MoalemYarColors.Emerald, CircleShape)
                                    )
                                    Text(opt, color = MoalemYarColors.MutedInk, fontSize = 11.5.sp)
                                }
                            }
                        }
                    }

                    if (showAnswers && q.answerText.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFE3F2EC))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text("پاسخ:", color = MoalemYarColors.Emerald, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                            Text(q.answerText.trim(), color = MoalemYarColors.ForestDeep, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
