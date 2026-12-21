package ir.moalemyar.app.ui.calendar

import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.AcademicMilestoneRecord
import ir.moalemyar.app.data.local.AcademicYearRecord
import ir.moalemyar.app.data.local.CalendarCategoryRecord
import ir.moalemyar.app.data.local.CalendarHolidayRecord
import ir.moalemyar.app.data.local.CalendarPersonalizationPrefs
import ir.moalemyar.app.data.local.CalendarViewMode
import ir.moalemyar.app.data.local.PersianCalendarRecurrence
import ir.moalemyar.app.data.local.WeeklyTemplateRecord
import ir.moalemyar.app.ui.home.PersianDatePickerField
import ir.moalemyar.app.ui.home.myClassFieldColors
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.CalendarPdfReportType
import ir.moalemyar.app.util.TeacherPdfAndShareUtils
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val CATEGORY_COLOR_PALETTE = listOf(
    "#006B58", "#00897B", "#C9A23F", "#C62828", "#D97706",
    "#2E7D32", "#0277BD", "#6A1B9A", "#00838F", "#8D6E63", "#B71C1C"
)

@Composable
internal fun CalendarPersonalizationDialog(
    initialPrefs: CalendarPersonalizationPrefs,
    categories: List<CalendarCategoryRecord>,
    onSavePrefs: (CalendarPersonalizationPrefs) -> Unit,
    onUpdateCategoryColor: (Long, String) -> Unit,
    onAddCategory: (String, String) -> Unit,
    onDeleteCategory: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var defaultView by remember { mutableStateOf(initialPrefs.defaultView) }
    var showWeekends by remember { mutableStateOf(initialPrefs.showWeekends) }
    var showOfficialHolidays by remember { mutableStateOf(initialPrefs.showOfficialHolidays) }
    var compactLayout by remember { mutableStateOf(initialPrefs.compactLayout) }
    var hideNotifDetails by remember { mutableStateOf(initialPrefs.hideSensitiveNotificationDetails) }

    var newCatTitle by remember { mutableStateOf("") }
    var newCatColor by remember { mutableStateOf(CATEGORY_COLOR_PALETTE.first()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("شخصی‌سازی و دسته‌بندی تقویم", fontWeight = FontWeight.Bold, fontSize = 15.5.sp) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("نمای پیش‌فرض هنگام ورود:", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CalendarViewMode.entries.forEach { vm ->
                        val active = defaultView == vm
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.8.dp, if (active) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable { defaultView = vm }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(vm.label, color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                CalendarPrefSwitchRow("نمایش برجسته آخر هفته (جمعه)", showWeekends) { showWeekends = it }
                CalendarPrefSwitchRow("نمایش تعطیلات رسمی تقویم ایران", showOfficialHolidays) { showOfficialHolidays = it }
                CalendarPrefSwitchRow("چیدمان فشرده در نماهای تقویم", compactLayout) { compactLayout = it }
                CalendarPrefSwitchRow("حفظ حریم خصوصی متن اعلان در صفحه قفل", hideNotifDetails) { hideNotifDetails = it }

                Text("رنگ و مدیریت دسته‌بندی‌ها:", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                categories.forEach { cat ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(11.dp))
                            .background(MoalemYarColors.Forest)
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                CategoryDot(cat.colorHex, 12)
                                Text(cat.title, color = MoalemYarColors.Ivory, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            if (!cat.isDefault) {
                                IconButton(onClick = { onDeleteCategory(cat.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف دسته", tint = Color(0xFFFFB4AB), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CATEGORY_COLOR_PALETTE.forEach { hex ->
                                val picked = cat.colorHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(parseCalendarHexColor(hex))
                                        .border(if (picked) 2.2.dp else 0.7.dp, if (picked) Color.White else Color.White.copy(alpha = 0.35f), CircleShape)
                                        .clickable { onUpdateCategoryColor(cat.id, hex) }
                                )
                            }
                        }
                    }
                }

                Text("افزودن دسته‌بندی سفارشی:", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = newCatTitle,
                    onValueChange = { newCatTitle = it; errorMsg = null },
                    label = { Text("نام دسته‌بندی جدید") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CATEGORY_COLOR_PALETTE.forEach { hex ->
                        val picked = newCatColor == hex
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(parseCalendarHexColor(hex))
                                .border(if (picked) 2.2.dp else 0.7.dp, if (picked) Color.White else Color.White.copy(alpha = 0.35f), CircleShape)
                                .clickable { newCatColor = hex }
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        if (newCatTitle.isBlank()) errorMsg = "نام دسته‌بندی جدید را وارد کنید."
                        else {
                            onAddCategory(newCatTitle.trim(), newCatColor)
                            newCatTitle = ""
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = MoalemYarColors.GoldLight)
                    Spacer(Modifier.width(4.dp))
                    Text("افزودن دسته‌بندی", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold)
                }
                errorMsg?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSavePrefs(
                        CalendarPersonalizationPrefs(
                            defaultView = defaultView,
                            showWeekends = showWeekends,
                            showOfficialHolidays = showOfficialHolidays,
                            compactLayout = compactLayout,
                            hideSensitiveNotificationDetails = hideNotifDetails
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp).testTag("cal_save_prefs_btn")
            ) { Text("ذخیره تنظیمات", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("بستن", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
private fun CalendarPrefSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MoalemYarColors.Forest)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = MoalemYarColors.Ivory, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = MoalemYarColors.ForestDeep, checkedTrackColor = MoalemYarColors.Gold)
        )
    }
}

@Composable
internal fun CalendarExportAndPrintDialog(
    initialType: CalendarPdfReportType,
    initialStartShamsi: String,
    initialEndShamsi: String,
    onBuildPreviewFile: (CalendarPdfReportType, String, String) -> File,
    onExportPdfToUri: (CalendarPdfReportType, String, String) -> Unit,
    onExportCsvToUri: (CalendarPdfReportType, String, String) -> Unit,
    onSharePdfFile: (File, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reportType by remember { mutableStateOf(initialType) }
    var startDate by remember { mutableStateOf(initialStartShamsi) }
    var endDate by remember { mutableStateOf(initialEndShamsi) }
    var showPreview by remember { mutableStateOf(false) }
    var previewFile by remember { mutableStateOf<File?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pageIndex by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var errMsg by remember { mutableStateOf<String?>(null) }
    val createdFiles = remember { mutableListOf<File>() }

    DisposableEffect(Unit) {
        onDispose {
            createdFiles.forEach { runCatching { it.delete() } }
        }
    }

    LaunchedEffect(showPreview, pageIndex, reportType, startDate, endDate) {
        if (!showPreview) return@LaunchedEffect
        val err = PersianCalendarRecurrence.validateDateRange(startDate, endDate, allowBlankEnd = false)
        if (err != null) {
            errMsg = err
            return@LaunchedEffect
        }
        busy = true
        errMsg = null
        val res = withContext(Dispatchers.IO) {
            runCatching {
                val file = previewFile?.takeIf { it.exists() } ?: onBuildPreviewFile(reportType, startDate, endDate).also {
                    createdFiles += it
                    previewFile = it
                }
                TeacherPdfAndShareUtils.renderExamPreviewPage(file, pageIndex)
            }
        }
        res.onSuccess { (bmp, total) ->
            previewBitmap = bmp
            pageCount = total
        }.onFailure {
            errMsg = it.message ?: "خطا در پیش‌نمایش PDF"
        }
        busy = false
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("خروجی PDF، چاپ و CSV تقویم", fontWeight = FontWeight.Bold, fontSize = 15.5.sp) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("نوع گزارش:", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CalendarPdfReportType.entries.forEach { rt ->
                        val active = reportType == rt
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .border(0.8.dp, if (active) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .clickable {
                                    reportType = rt
                                    previewFile = null
                                    pageIndex = 0
                                }
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(rt.label, color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                PersianDatePickerField(
                    value = startDate,
                    onValueChange = { startDate = it; previewFile = null; errMsg = null },
                    label = "از تاریخ شمسی",
                    modifier = Modifier.fillMaxWidth()
                )
                PersianDatePickerField(
                    value = endDate,
                    onValueChange = { endDate = it; previewFile = null; errMsg = null },
                    label = "تا تاریخ شمسی",
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        previewFile = null
                        pageIndex = 0
                        showPreview = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("cal_preview_pdf_btn")
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null, tint = MoalemYarColors.GoldLight)
                    Spacer(Modifier.width(6.dp))
                    Text("پیش‌نمایش برگه A4 قبل از چاپ", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold)
                }

                if (showPreview) {
                    if (busy && previewBitmap == null) {
                        Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = MoalemYarColors.Gold)
                        }
                    }
                    previewBitmap?.let { bmp ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "پیش‌نمایش صفحه PDF",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (pageCount > 1) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    IconButton(onClick = { pageIndex = (pageIndex - 1).coerceAtLeast(0) }, enabled = pageIndex > 0) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "صفحه قبل", tint = MoalemYarColors.ForestDeep)
                                    }
                                    Text(
                                        "صفحه ${(pageIndex + 1).toPersianDigits()} از ${pageCount.toPersianDigits()}",
                                        color = MoalemYarColors.ForestDeep,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(onClick = { pageIndex = (pageIndex + 1).coerceAtMost(pageCount - 1) }, enabled = pageIndex < pageCount - 1) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "صفحه بعد", tint = MoalemYarColors.ForestDeep)
                                    }
                                }
                            }
                        }
                    }
                }

                errMsg?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.sp) }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            val err = PersianCalendarRecurrence.validateDateRange(startDate, endDate, allowBlankEnd = false)
                            if (err != null) errMsg = err
                            else {
                                scope.launch {
                                    val f = withContext(Dispatchers.IO) {
                                        previewFile?.takeIf { it.exists() } ?: onBuildPreviewFile(reportType, startDate, endDate).also {
                                            createdFiles += it
                                            previewFile = it
                                        }
                                    }
                                    TeacherPdfAndShareUtils.printExamPdf(context, f, reportType.label)
                                }
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = "چاپ", tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("چاپ", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            val err = PersianCalendarRecurrence.validateDateRange(startDate, endDate, allowBlankEnd = false)
                            if (err != null) errMsg = err
                            else {
                                scope.launch {
                                    val f = withContext(Dispatchers.IO) {
                                        previewFile?.takeIf { it.exists() } ?: onBuildPreviewFile(reportType, startDate, endDate).also {
                                            createdFiles += it
                                            previewFile = it
                                        }
                                    }
                                    onSharePdfFile(f, reportType.label)
                                }
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "اشتراک", tint = MoalemYarColors.Ivory, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("اشتراک", color = MoalemYarColors.Ivory, fontSize = 11.sp)
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = {
                        val err = PersianCalendarRecurrence.validateDateRange(startDate, endDate, allowBlankEnd = false)
                        if (err != null) errMsg = err else onExportPdfToUri(reportType, startDate, endDate)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("cal_save_pdf_btn")
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("ذخیره PDF", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                }
                OutlinedButton(
                    onClick = {
                        val err = PersianCalendarRecurrence.validateDateRange(startDate, endDate, allowBlankEnd = false)
                        if (err != null) errMsg = err else onExportCsvToUri(reportType, startDate, endDate)
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("cal_save_csv_btn")
                ) {
                    Icon(Icons.Default.TableChart, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("CSV", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("بستن", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
internal fun AcademicYearDialog(
    existing: AcademicYearRecord?,
    defaultStartShamsi: String,
    defaultEndShamsi: String,
    onDismiss: () -> Unit,
    onSave: (AcademicYearRecord) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var startDate by remember(existing) { mutableStateOf(existing?.startDateShamsi ?: defaultStartShamsi) }
    var endDate by remember(existing) { mutableStateOf(existing?.endDateShamsi ?: defaultEndShamsi) }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var isActive by remember(existing) { mutableStateOf(existing?.isActive ?: true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "تعریف سال تحصیلی" else "ویرایش سال تحصیلی", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it; errorMsg = null }, label = { Text("عنوان (مثلاً ۱۴۰۵-۱۴۰۶)") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                PersianDatePickerField(startDate, { startDate = it; errorMsg = null }, "تاریخ شروع سال تحصیلی", modifier = Modifier.fillMaxWidth())
                PersianDatePickerField(endDate, { endDate = it; errorMsg = null }, "تاریخ پایان سال تحصیلی", modifier = Modifier.fillMaxWidth())
                CalendarPrefSwitchRow("انتخاب به‌عنوان سال تحصیلی فعال", isActive) { isActive = it }
                OutlinedTextField(notes, { notes = it }, label = { Text("یادداشت (اختیاری)") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                errorMsg?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val rangeErr = PersianCalendarRecurrence.validateDateRange(startDate, endDate, allowBlankEnd = false)
                    when {
                        title.isBlank() -> errorMsg = "عنوان سال تحصیلی را وارد کنید."
                        rangeErr != null -> errorMsg = rangeErr
                        else -> onSave(
                            AcademicYearRecord(
                                id = existing?.id ?: 0L,
                                title = title.trim(),
                                startDateShamsi = startDate,
                                endDateShamsi = endDate,
                                isActive = isActive,
                                notes = notes.trim()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("ذخیره", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("انصراف", color = MoalemYarColors.Ivory) }
        }
    )
}

@Composable
internal fun AcademicMilestoneDialog(
    existing: AcademicMilestoneRecord?,
    academicYearId: Long,
    defaultGoalType: String = "annual",
    defaultMonthIndex: Int = 0,
    defaultWeekStart: String = "",
    defaultDateShamsi: String = "",
    onDismiss: () -> Unit,
    onSave: (AcademicMilestoneRecord) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var goalType by remember(existing) { mutableStateOf(existing?.goalType ?: defaultGoalType) }
    var termTitle by remember(existing) { mutableStateOf(existing?.termTitle ?: "نوبت اول") }
    var targetDate by remember(existing) { mutableStateOf(existing?.targetDateShamsi ?: defaultDateShamsi) }
    var category by remember(existing) { mutableStateOf(existing?.category ?: "برنامه سالانه") }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "ثبت هدف / نقطه عطف" else "ویرایش هدف", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it; errorMsg = null }, label = { Text("عنوان هدف یا نقطه عطف *") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("annual" to "سالانه", "term" to "نوبت/ترم", "monthly" to "ماهانه", "weekly" to "هفتگی", "curriculum" to "سرفصل درسی").forEach { (code, lbl) ->
                        val active = goalType == code
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .clickable { goalType = code }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(lbl, color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp) }
                    }
                }
                OutlinedTextField(termTitle, { termTitle = it }, label = { Text("نوبت / بخش (مثلاً نوبت اول)") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                PersianDatePickerField(targetDate, { targetDate = it; errorMsg = null }, "تاریخ هدف (اختیاری)", modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("توضیحات") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                errorMsg?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) errorMsg = "عنوان هدف الزامی است."
                    else onSave(
                        AcademicMilestoneRecord(
                            id = existing?.id ?: 0L,
                            academicYearId = existing?.academicYearId ?: academicYearId,
                            termTitle = termTitle.trim(),
                            monthIndex = existing?.monthIndex ?: defaultMonthIndex,
                            goalType = goalType,
                            title = title.trim(),
                            targetDateShamsi = targetDate,
                            category = category,
                            status = existing?.status ?: "planned",
                            notes = notes.trim(),
                            weekStartShamsi = existing?.weekStartShamsi ?: defaultWeekStart,
                            completed = existing?.completed ?: false
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("ذخیره", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("انصراف", color = MoalemYarColors.Ivory) }
        }
    )
}

@Composable
internal fun CustomHolidayDialog(
    existing: CalendarHolidayRecord?,
    defaultDateShamsi: String,
    onDismiss: () -> Unit,
    onSave: (CalendarHolidayRecord) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var dateShamsi by remember(existing) { mutableStateOf(existing?.dateShamsi ?: defaultDateShamsi) }
    var endDateShamsi by remember(existing) { mutableStateOf(existing?.endDateShamsi.orEmpty()) }
    var holidayType by remember(existing) { mutableStateOf(existing?.holidayType ?: "school") }
    var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "ثبت تعطیلی یا تاریخ مهم" else "ویرایش تعطیلی / تاریخ مهم", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it; errorMsg = null }, label = { Text("عنوان *") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("school" to "تعطیلی مدرسه", "teacher" to "تعطیلی شخصی", "important" to "تاریخ مهم", "celebration" to "جشن / مناسبت").forEach { (code, lbl) ->
                        val active = holidayType == code
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MoalemYarColors.Emerald else MoalemYarColors.Forest)
                                .clickable { holidayType = code }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) { Text(lbl, color = if (active) MoalemYarColors.GoldLight else MoalemYarColors.Ivory, fontSize = 11.sp) }
                    }
                }
                PersianDatePickerField(dateShamsi, { dateShamsi = it; errorMsg = null }, "تاریخ شروع *", modifier = Modifier.fillMaxWidth())
                PersianDatePickerField(endDateShamsi, { endDateShamsi = it; errorMsg = null }, "تاریخ پایان (اختیاری)", modifier = Modifier.fillMaxWidth())
                OutlinedTextField(description, { description = it }, label = { Text("توضیحات") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                errorMsg?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val rangeErr = PersianCalendarRecurrence.validateDateRange(dateShamsi, endDateShamsi, allowBlankEnd = true)
                    when {
                        title.isBlank() -> errorMsg = "عنوان را وارد کنید."
                        rangeErr != null -> errorMsg = rangeErr
                        else -> onSave(
                            CalendarHolidayRecord(
                                id = existing?.id ?: 0L,
                                title = title.trim(),
                                dateShamsi = dateShamsi,
                                endDateShamsi = endDateShamsi,
                                holidayType = holidayType,
                                description = description.trim()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("ذخیره", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("انصراف", color = MoalemYarColors.Ivory) }
        }
    )
}

@Composable
internal fun WeeklyTemplateManagerDialog(
    templates: List<WeeklyTemplateRecord>,
    onSaveCurrentWeekAsTemplate: (String, String) -> Unit,
    onApplyTemplate: (Long) -> Unit,
    onDeleteTemplate: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var errMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("الگوهای برنامه‌ریزی هفتگی", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ذخیره هفته فعلی به‌عنوان الگو:", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(title, { title = it; errMsg = null }, label = { Text("نام الگو (مثلاً هفته امتحانات)") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(desc, { desc = it }, label = { Text("توضیح کوتاه") }, singleLine = true, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        if (title.isBlank()) errMsg = "نام الگو را وارد کنید."
                        else {
                            onSaveCurrentWeekAsTemplate(title.trim(), desc.trim())
                            title = ""
                            desc = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("ذخیره هفته جاری در الگوها", fontWeight = FontWeight.Bold) }
                errMsg?.let { Text(it, color = Color(0xFFFFB4AB), fontSize = 11.sp) }

                Text("الگوهای ذخیره‌شده (${templates.size.toPersianDigits()}):", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                if (templates.isEmpty()) {
                    Text("هنوز الگویی ذخیره نشده است.", color = MoalemYarColors.Ivory.copy(alpha = 0.78f), fontSize = 11.sp)
                } else {
                    templates.forEach { tpl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MoalemYarColors.Forest)
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tpl.title, color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${tpl.items.size.toPersianDigits()} برنامه در الگو", color = MoalemYarColors.Ivory.copy(alpha = 0.75f), fontSize = 10.sp)
                            }
                            OutlinedButton(onClick = { onApplyTemplate(tpl.id) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                Text("اعمال", color = MoalemYarColors.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = { onDeleteTemplate(tpl.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف الگو", tint = Color(0xFFFFB4AB), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text("بستن", color = MoalemYarColors.Ivory) }
        }
    )
}
