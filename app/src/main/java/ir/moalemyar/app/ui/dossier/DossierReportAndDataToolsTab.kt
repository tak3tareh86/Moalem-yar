package ir.moalemyar.app.ui.dossier

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.DossierReportOptions
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.data.local.StudentComprehensiveDossier
import ir.moalemyar.app.data.local.StudentDossierCsvManager
import ir.moalemyar.app.data.local.StudentDossierPresets
import ir.moalemyar.app.ui.home.EditableDropdownField
import ir.moalemyar.app.ui.home.InlineDropdownChipTray
import ir.moalemyar.app.ui.home.PdfPreviewRequest
import ir.moalemyar.app.ui.home.PersianDatePickerField
import ir.moalemyar.app.ui.home.UnifiedPdfPreviewDialog
import ir.moalemyar.app.ui.home.lightCardFieldColors
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.StudentDossierPdfGenerator
import ir.moalemyar.app.util.TeacherPdfAndShareUtils

@Composable
internal fun DossierReportsAndDataTab(
    dossier: StudentComprehensiveDossier,
    classStudents: List<LocalStudent>,
    teacherName: String,
    schoolName: String,
    todayShamsi: String,
    onClassDataImported: (String) -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    var options by remember(dossier.identity.studentId) { mutableStateOf(DossierReportOptions()) }
    var showHealthExportConfirm by remember { mutableStateOf(false) }
    var pendingCsvPreview by remember { mutableStateOf<StudentDossierCsvManager.CsvImportPreviewResult?>(null) }

    val subjectOptions = remember(dossier) {
        (listOf("") + dossier.baseDossier.reportCard.classSubjects + StudentDossierPresets.elementarySubjects)
            .map { it.trim() }.distinct()
    }
    val yearOptions = remember(dossier) {
        (listOf("") + dossier.enrollments.map { it.academicYear } + listOf(dossier.identity.academicYear, dossier.currentClass.schoolYear))
            .map { it.trim() }.distinct()
    }

    var pendingPdfPreview by remember { mutableStateOf<PdfPreviewRequest?>(null) }
    var yearFilterExpanded by remember { mutableStateOf(false) }
    var subjectFilterExpanded by remember { mutableStateOf(false) }

    val saveSingleCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val csv = StudentDossierCsvManager.buildSingleStudentCsv(dossier, includeHealthSensitive = options.includeHealthEmergency)
                TeacherPdfAndShareUtils.exportTextToUri(context, uri, csv)
            }.onSuccess {
                onFeedback("فایل CSV پرونده دانش‌آموز ذخیره شد.")
            }.onFailure {
                onFeedback(it.message ?: "ذخیره فایل CSV انجام نشد.")
            }
        }
    }

    val saveClassCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val csv = StudentDossierCsvManager.buildClassComprehensiveCsv(context, dossier.currentClass, classStudents)
                TeacherPdfAndShareUtils.exportTextToUri(context, uri, csv)
            }.onSuccess {
                onFeedback("فایل جامع CSV کل کلاس «${dossier.currentClass.title}» ذخیره شد.")
            }.onFailure {
                onFeedback(it.message ?: "ذخیره فایل CSV کلاس انجام نشد.")
            }
        }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                StudentDossierCsvManager.previewCsvImport(context, uri, classStudents)
            }.onSuccess { preview ->
                pendingCsvPreview = preview
            }.onFailure {
                onFeedback(it.message ?: "خواندن فایل CSV انجام نشد.")
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // فیلترهای گزارش
        DossierSectionCard(
            title = "فیلترهای گزارش پرونده (PDF)",
            subtitle = "گزارش را بر اساس سال تحصیلی، درس یا بازه تاریخ سفارشی‌سازی کنید"
        ) {
            val colors = lightCardFieldColors()
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EditableDropdownField(
                    value = options.academicYearFilter,
                    onValueChange = { options = options.copy(academicYearFilter = it) },
                    label = "سال تحصیلی (همه)",
                    options = yearOptions.filter { it.isNotBlank() },
                    isLightSurface = true,
                    horizontalScrollMenu = true,
                    suppressInlineMenu = true,
                    expandedOverride = yearFilterExpanded,
                    onExpandedChange = { next ->
                        yearFilterExpanded = next
                        if (next) subjectFilterExpanded = false
                    },
                    displayPersianDigits = true,
                    labelFontSize = 10.5.sp,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                EditableDropdownField(
                    value = options.subjectFilter,
                    onValueChange = { options = options.copy(subjectFilter = it) },
                    label = "فیلتر درس (همه)",
                    options = subjectOptions.filter { it.isNotBlank() },
                    isLightSurface = true,
                    horizontalScrollMenu = true,
                    suppressInlineMenu = true,
                    expandedOverride = subjectFilterExpanded,
                    onExpandedChange = { next ->
                        subjectFilterExpanded = next
                        if (next) yearFilterExpanded = false
                    },
                    labelFontSize = 10.5.sp,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
            InlineDropdownChipTray(
                visible = yearFilterExpanded,
                options = listOf("همه") + yearOptions.filter { it.isNotBlank() },
                selectedValue = options.academicYearFilter.ifBlank { "همه" },
                onSelect = { sel ->
                    options = options.copy(academicYearFilter = if (sel == "همه") "" else sel)
                    yearFilterExpanded = false
                },
                isLightSurface = true,
                displayPersianDigits = true
            )
            InlineDropdownChipTray(
                visible = subjectFilterExpanded,
                options = listOf("همه") + subjectOptions.filter { it.isNotBlank() },
                selectedValue = options.subjectFilter.ifBlank { "همه" },
                onSelect = { sel ->
                    options = options.copy(subjectFilter = if (sel == "همه") "" else sel)
                    subjectFilterExpanded = false
                },
                isLightSurface = true
            )
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PersianDatePickerField(
                    value = options.fromDateShamsi,
                    onValueChange = { options = options.copy(fromDateShamsi = it) },
                    label = "از تاریخ (اختیاری)",
                    fieldColors = colors,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                PersianDatePickerField(
                    value = options.toDateShamsi,
                    onValueChange = { options = options.copy(toDateShamsi = it) },
                    label = "تا تاریخ (اختیاری)",
                    fieldColors = colors,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }

        // انتخاب بخش‌های گزارش PDF
        DossierSectionCard(
            title = "انتخاب بخش‌های گزارش چاپی و PDF",
            subtitle = "بخش‌های دلخواه برای گنجاندن در گزارش رسمی را تیک بزنید"
        ) {
            ReportCheckRow("۱. مشخصات هویتی و سوابق ثبت‌نام", options.includeIdentity) {
                options = options.copy(includeIdentity = it)
            }
            ReportCheckRow("۲. اطلاعات اولیا و سرپرستان", options.includeGuardians) {
                options = options.copy(includeGuardians = it)
            }
            ReportCheckRow("۳. پروفایل آموزشی و مهارت دروس", options.includeLearningAndSkills) {
                options = options.copy(includeLearningAndSkills = it)
            }
            ReportCheckRow("۴. عملکرد تحصیلی و کارنامه توصیفی", options.includeAcademicsAndReportCard) {
                options = options.copy(includeAcademicsAndReportCard = it)
            }
            ReportCheckRow("۵. گزارش و آمار حضور و غیاب", options.includeAttendance) {
                options = options.copy(includeAttendance = it)
            }
            ReportCheckRow("۶. مشاهدات رفتاری و رشدی", options.includeBehavior) {
                options = options.copy(includeBehavior = it)
            }
            ReportCheckRow("۷. برنامه‌های حمایتی و مداخله", options.includeSupportPlans) {
                options = options.copy(includeSupportPlans = it)
            }
            ReportCheckRow("۸. سوابق ارتباط با اولیا", options.includeCommunications) {
                options = options.copy(includeCommunications = it)
            }
            ReportCheckRow("۹. افتخارات، ستاره‌ها و جایگاه کلاسی", options.includeAchievements) {
                options = options.copy(includeAchievements = it)
            }
            ReportCheckRow("۱۰. یادداشت‌های عمومی (غیرمحرمانه)", options.includeNonSensitiveNotes) {
                options = options.copy(includeNonSensitiveNotes = it)
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.error.copy(alpha = 0.25f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.error.copy(alpha = 0.07f))
                    .clickable {
                        if (options.includeHealthEmergency) {
                            options = options.copy(includeHealthEmergency = false)
                        } else {
                            showHealthExportConfirm = true
                        }
                    }
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = options.includeHealthEmergency,
                    onCheckedChange = { wantEnable ->
                        if (!wantEnable) options = options.copy(includeHealthEmergency = false)
                        else showHealthExportConfirm = true
                    },
                    colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.error)
                )
                Text(
                    text = "گنجاندن اطلاعات محرمانه سلامت و اضطراری (پیش‌فرض خاموش)",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.size(2.dp))
            Button(
                onClick = {
                    val stuName = "${dossier.identity.firstName} ${dossier.identity.lastName}".trim()
                    val safeName = "${dossier.identity.firstName}_${dossier.identity.lastName}".trim()
                    val optsCopy = options
                    pendingPdfPreview = PdfPreviewRequest(
                        title = "پرونده جامع — $stuName",
                        suggestedFileName = "پرونده_$safeName.pdf",
                        badgeText = "پرونده دانش‌آموز",
                        successMessage = "گزارش جامع PDF پرونده ذخیره شد."
                    ) { ctx, uri ->
                        StudentDossierPdfGenerator.exportDossierPdf(
                            context = ctx,
                            destination = uri,
                            dossier = dossier,
                            options = optsCopy,
                            teacherName = teacherName,
                            schoolName = schoolName,
                            dateShamsi = todayShamsi
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Gold,
                    contentColor = MoalemYarColors.ForestDeep
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("dossier_export_full_pdf")
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.size(5.dp))
                Text("پیش‌نمایش و ذخیره PDF پرونده", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        runCatching {
                            StudentDossierPdfGenerator.printDossierPdf(
                                context, dossier, options, teacherName, schoolName, todayShamsi
                            )
                        }.onFailure { onFeedback(it.message ?: "خطا در آماده‌سازی چاپ") }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dossier_print_full_pdf")
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("چاپ مستقیم", color = MoalemYarColors.ForestDeep, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        runCatching {
                            StudentDossierPdfGenerator.shareDossierPdf(
                                context, dossier, options, teacherName, schoolName, todayShamsi
                            )
                        }.onFailure { onFeedback(it.message ?: "خطا در اشتراک‌گذاری PDF") }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dossier_share_full_pdf")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("اشتراک PDF", color = MoalemYarColors.Emerald, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // ابزارهای CSV آفلاین (فردی و کلاسی)
        DossierSectionCard(
            title = "خروجی و ورود اطلاعات اکسل (CSV آفلاین)",
            subtitle = "کاملاً سازگار با اکسل (UTF-8 BOM) • بدون اطلاعات سلامت در خروجی جمعی کلاس"
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val safeName = "${dossier.identity.firstName}_${dossier.identity.lastName}".trim()
                        saveSingleCsvLauncher.launch("پرونده_$safeName.csv")
                    },
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dossier_single_csv_save")
                ) {
                    Icon(Icons.Default.TableChart, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("ذخیره CSV دانش‌آموز", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        val csv = StudentDossierCsvManager.buildSingleStudentCsv(dossier, includeHealthSensitive = options.includeHealthEmergency)
                        TeacherPdfAndShareUtils.shareCacheCsv(context, "dossier_${dossier.identity.studentId}", csv)
                    },
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.weight(0.85f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("ارسال CSV", color = MoalemYarColors.ForestDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        saveClassCsvLauncher.launch("پرونده_کلاس_${dossier.currentClass.title}.csv")
                    },
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dossier_class_csv_save")
                ) {
                    Icon(Icons.Default.TableChart, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("CSV کل کلاس", color = MoalemYarColors.ForestDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*")) },
                    shape = RoundedCornerShape(11.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dossier_class_csv_import")
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("ورود گروهی CSV", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showHealthExportConfirm) {
        AlertDialog(
            onDismissRequest = { showHealthExportConfirm = false },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            icon = { Icon(Icons.Default.WarningAmber, contentDescription = null, tint = MoalemYarColors.Gold) },
            title = { Text("هشدار محرمانگی اطلاعات سلامت", fontWeight = FontWeight.ExtraBold) },
            text = {
                Text(
                    "اطلاعات سلامت و اضطراری جزء داده‌های حساس و محرمانه دانش‌آموز است. آیا مطمئن هستید که می‌خواهید این بخش در فایل PDF/خروجی این دانش‌آموز درج شود؟"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        options = options.copy(includeHealthEmergency = true)
                        showHealthExportConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MoalemYarColors.OnDark)
                ) { Text("بله، با مسئولیت خودم درج شود", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showHealthExportConfirm = false }) {
                    Text("انصراف", color = MoalemYarColors.Ivory)
                }
            }
        )
    }

    pendingCsvPreview?.let { preview ->
        ClassCsvImportPreviewDialog(
            localClass = dossier.currentClass,
            preview = preview,
            onDismiss = { pendingCsvPreview = null },
            onConfirm = { updateDuplicates ->
                val (added, updated) = StudentDossierCsvManager.commitCsvImport(
                    context = context,
                    classItem = dossier.currentClass,
                    rows = preview.rows,
                    updateDuplicates = updateDuplicates
                )
                pendingCsvPreview = null
                onClassDataImported(
                    "${added.toPersianDigits()} دانش‌آموز جدید ثبت و ${updated.toPersianDigits()} پرونده به‌روزرسانی شد."
                )
            }
        )
    }

    pendingPdfPreview?.let { req ->
        UnifiedPdfPreviewDialog(
            request = req,
            onDismiss = { pendingPdfPreview = null },
            onFeedback = onFeedback
        )
    }
}

@Composable
private fun ReportCheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onChange,
            colors = CheckboxDefaults.colors(checkedColor = MoalemYarColors.Emerald)
        )
        Text(label, color = MoalemYarColors.Ink, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun ClassCsvImportPreviewDialog(
    localClass: LocalClass,
    preview: StudentDossierCsvManager.CsvImportPreviewResult,
    onDismiss: () -> Unit,
    onConfirm: (updateDuplicates: Boolean) -> Unit
) {
    var updateDuplicates by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("پیش‌نمایش ورود CSV به «${localClass.title}»", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "مورد جدید: ${preview.validNewCount.toPersianDigits()} | تکراری احتمالی: ${preview.duplicateCount.toPersianDigits()} | ناقص (نادیده): ${preview.invalidCount.toPersianDigits()}",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                if (preview.duplicateCount > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { updateDuplicates = !updateDuplicates },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = updateDuplicates,
                            onCheckedChange = { updateDuplicates = it },
                            colors = CheckboxDefaults.colors(checkedColor = MoalemYarColors.Gold, checkmarkColor = MoalemYarColors.ForestDeep)
                        )
                        Text("به‌روزرسانی پرونده‌های تکراری با داده‌های جدید CSV", fontSize = 11.5.sp, color = MoalemYarColors.Ivory)
                    }
                }
                HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))
                preview.rows.take(35).forEach { r ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MoalemYarColors.Forest)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            "${r.rowIndex.toPersianDigits()}. ${r.firstName} ${r.lastName}".trim(),
                            color = MoalemYarColors.GoldLight,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (r.guardianName.isNotBlank() || r.guardianPhone.isNotBlank()) {
                            Text("ولی: ${r.guardianName.ifBlank { "—" }} • ${r.guardianPhone.toPersianDigits()}", color = MoalemYarColors.Ivory, fontSize = 10.sp)
                        }
                        if (r.warning.isNotBlank()) {
                            Text(r.warning, color = MoalemYarColors.Gold, fontSize = 10.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(updateDuplicates) },
                enabled = preview.validNewCount > 0 || (updateDuplicates && preview.duplicateCount > 0),
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("تأیید و ثبت اطلاعات", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}
