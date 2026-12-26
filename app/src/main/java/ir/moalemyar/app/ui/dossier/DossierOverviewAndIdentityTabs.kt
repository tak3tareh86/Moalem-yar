package ir.moalemyar.app.ui.dossier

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.MedicalInformation
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.DossierSection
import ir.moalemyar.app.data.local.FieldPresetOptions
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.data.local.StudentComprehensiveDossier
import ir.moalemyar.app.data.local.StudentDossierPresets
import ir.moalemyar.app.data.local.StudentIdentityProfile
import ir.moalemyar.app.ui.home.EditableDropdownField
import ir.moalemyar.app.ui.home.InlineDropdownChipTray
import ir.moalemyar.app.ui.home.PersianDatePickerField
import ir.moalemyar.app.ui.home.lightCardFieldColors
import ir.moalemyar.app.ui.home.myClassFieldColors
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.StudentAvatar

@Composable
internal fun DossierOverviewTab(
    dossier: StudentComprehensiveDossier,
    onChangePhotoClick: () -> Unit,
    onNavigateSection: (DossierSection) -> Unit,
    onCallPhone: (String) -> Unit,
    onSmsPhone: (String, String) -> Unit,
    onOpenTransferDialog: () -> Unit,
    onAwardStarClick: () -> Unit,
    onRequestDeleteStudent: () -> Unit
) {
    val id = dossier.identity
    val primaryGuardian = dossier.guardians.firstOrNull { it.isPrimary } ?: dossier.guardians.firstOrNull()
    val phone = primaryGuardian?.mobilePhone?.ifBlank { primaryGuardian.altPhone }.orEmpty()
        .ifBlank { id.parentPhone }
    val activeSupportPlans = dossier.supportPlans.count {
        it.status.code == "in_progress" || it.status.code == "needs_review"
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // کارت معرفی دانش‌آموز
        DossierSectionCard(
            title = "${id.firstName} ${id.lastName}",
            subtitle = "کلاس ${dossier.currentClass.title} (${dossier.currentClass.grade}) • سال ${id.academicYear.ifBlank { dossier.currentClass.schoolYear }}"
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clickable(onClick = onChangePhotoClick)
                        .testTag("dossier_overview_photo")
                ) {
                    StudentAvatar(
                        photoPath = id.photoPath,
                        firstName = id.firstName,
                        size = 64.dp,
                        borderColor = MoalemYarColors.Emerald,
                        fontSizeSp = 22
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(22.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MoalemYarColors.Gold)
                            .border(1.dp, MoalemYarColors.ForestDeep, RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.AddAPhoto,
                            contentDescription = "تغییر عکس دانش‌آموز",
                            tint = MoalemYarColors.ForestDeep,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DossierBadgePill(id.enrollmentStatus.ifBlank { "در حال تحصیل" })
                        if (id.studentNumber.isNotBlank()) {
                            DossierBadgePill(
                                text = "ردیف ${id.studentNumber}",
                                backgroundColor = MoalemYarColors.Gold.copy(alpha = 0.2f),
                                contentColor = MoalemYarColors.ForestDeep
                            )
                        }
                    }
                    Text(
                        text = buildList {
                            if (dossier.groupTitle.isNotBlank()) add("گروه: ${dossier.groupTitle}")
                            if (dossier.seatLabel.isNotBlank()) add("صندلی: ${dossier.seatLabel}")
                            add("${dossier.starCount.toPersianDigits()} ستاره")
                        }.joinToString(" • "),
                        color = MoalemYarColors.Ink,
                        fontSize = 11.5.sp
                    )
                    if (id.studentCode.isNotBlank() || id.nationalId.isNotBlank()) {
                        Text(
                            text = buildList {
                                if (id.studentCode.isNotBlank()) add("کد دانش‌آموزی: ${id.studentCode.toPersianDigits()}")
                                if (id.nationalId.isNotBlank()) add("کد ملی: ${id.nationalId.toPersianDigits()}")
                            }.joinToString(" • "),
                            color = MoalemYarColors.MutedInk,
                            fontSize = 10.5.sp
                        )
                    }
                }
            }

            // نشانگر غیرصریح ایمنی سلامت (بدون افشای جزئیات حساس در نمای کلی)
            if (dossier.healthProfile.hasEmergencyAlert) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.08f))
                        .border(0.8.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f), RoundedCornerShape(11.dp))
                        .clickable { onNavigateSection(DossierSection.HEALTH) }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.HealthAndSafety,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "یادداشت ایمنی سلامت ثبت شده است — برای مشاهده محرمانه بخش سلامت را باز کنید.",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (dossier.attendanceAnalytics.consecutiveAbsences >= 2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(MoalemYarColors.Gold.copy(alpha = 0.16f))
                        .border(0.8.dp, MoalemYarColors.GoldDeep, RoundedCornerShape(11.dp))
                        .clickable { onNavigateSection(DossierSection.ATTENDANCE) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "هشدار: ${dossier.attendanceAnalytics.consecutiveAbsences.toPersianDigits()} غیبت متوالی اخیر ثبت شده است.",
                        color = MoalemYarColors.ForestDeep,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // کارت ولی اصلی و دسترسی سریع تماس
        DossierSectionCard(
            title = "ولی اصلی و ارتباط فوری",
            subtitle = primaryGuardian?.let { "${it.fullName} (${it.relationship})" }
                ?: id.parentName.ifBlank { "هنوز ولی ثبت نشده است" },
            trailingContent = {
                TextButton(
                    onClick = { onNavigateSection(DossierSection.GUARDIANS) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("همه اولیا (${dossier.guardians.size.toPersianDigits()})", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        ) {
            if (phone.isNotBlank()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onCallPhone(phone) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dossier_quick_call")
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("تماس (${phone.toPersianDigits()})", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onSmsPhone(phone, primaryGuardian?.fullName ?: id.parentName) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(0.85f).heightIn(min = 48.dp).testTag("dossier_quick_sms")
                    ) {
                        Icon(Icons.Default.Sms, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("پیامک", color = MoalemYarColors.ForestDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                OutlinedButton(
                    onClick = { onNavigateSection(DossierSection.GUARDIANS) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("ثبت اطلاعات ولی و شماره تماس", color = MoalemYarColors.Emerald, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        // شاخص‌های کلیدی پرونده
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DossierStatTile(
                    title = "درصد حضور",
                    value = "${dossier.attendanceAnalytics.attendancePercent}٪",
                    icon = Icons.Default.HowToReg,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateSection(DossierSection.ATTENDANCE) }
                )
                DossierStatTile(
                    title = "ستاره تشویقی",
                    value = dossier.starCount.toString(),
                    icon = Icons.Default.Star,
                    accent = MoalemYarColors.GoldDeep,
                    modifier = Modifier.weight(1f),
                    onClick = onAwardStarClick
                )
                DossierStatTile(
                    title = "آزمون و ارزیابی",
                    value = (dossier.baseDossier.examResults.size + dossier.baseDossier.evaluations.size).toString(),
                    icon = Icons.Default.Assignment,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateSection(DossierSection.ACADEMICS) }
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DossierStatTile(
                    title = "حمایتی فعال",
                    value = activeSupportPlans.toString(),
                    icon = Icons.Default.SupportAgent,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateSection(DossierSection.SUPPORT) }
                )
                DossierStatTile(
                    title = "مدارک پیوست",
                    value = dossier.documents.size.toString(),
                    icon = Icons.Default.FolderOpen,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateSection(DossierSection.DOCUMENTS) }
                )
                DossierStatTile(
                    title = "افتخارات",
                    value = dossier.achievements.size.toString(),
                    icon = Icons.Default.EmojiEvents,
                    accent = MoalemYarColors.GoldDeep,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateSection(DossierSection.ACHIEVEMENTS) }
                )
            }
        }

        // عملیات مدیریتی پرونده
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onOpenTransferDialog,
                shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Emerald,
                    contentColor = MoalemYarColors.GoldLight
                ),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dossier_transfer_btn")
            ) {
                Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.size(5.dp))
                Text("انتقال / ارتقای کلاس", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { onNavigateSection(DossierSection.REPORTS) },
                shape = RoundedCornerShape(13.dp),
                border = BorderStroke(1.dp, MoalemYarColors.Gold),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(17.dp))
                Spacer(Modifier.size(5.dp))
                Text("گزارش PDF / اکسل", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        OutlinedButton(
            onClick = onRequestDeleteStudent,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("dossier_delete_student_btn")
        ) {
            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(5.dp))
            Text("حذف کامل پرونده این دانش‌آموز", color = MaterialTheme.colorScheme.error, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun DossierIdentityTab(
    dossier: StudentComprehensiveDossier,
    allClasses: List<LocalClass>,
    onSaveIdentity: (StudentIdentityProfile) -> Unit,
    onTransferStudent: (
        targetClass: LocalClass,
        newAcademicYear: String,
        newStudentNumber: String,
        transferDateShamsi: String,
        reason: String,
        newStatus: String
    ) -> Unit
) {
    val src = dossier.identity
    var firstName by remember(src) { mutableStateOf(src.firstName) }
    var lastName by remember(src) { mutableStateOf(src.lastName) }
    var gender by remember(src) { mutableStateOf(src.gender) }
    var birthDate by remember(src) { mutableStateOf(src.birthDate) }
    var birthPlace by remember(src) { mutableStateOf(src.birthPlace) }
    var nationality by remember(src) { mutableStateOf(src.nationality) }
    var nationalId by remember(src) { mutableStateOf(src.nationalId) }
    var studentCode by remember(src) { mutableStateOf(src.studentCode) }
    var homeAddress by remember(src) { mutableStateOf(src.homeAddress) }
    var postalCode by remember(src) { mutableStateOf(src.postalCode) }
    var academicYear by remember(src) { mutableStateOf(src.academicYear.ifBlank { dossier.currentClass.schoolYear }) }
    var studentNumber by remember(src) { mutableStateOf(src.studentNumber) }
    var enrollmentDate by remember(src) { mutableStateOf(src.enrollmentDate) }
    var previousSchool by remember(src) { mutableStateOf(src.previousSchool) }
    var previousGrade by remember(src) { mutableStateOf(src.previousGrade) }
    var enrollmentStatus by remember(src) { mutableStateOf(src.enrollmentStatus.ifBlank { "در حال تحصیل" }) }
    var notes by remember(src) { mutableStateOf(src.notes) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showTransferDialog by remember { mutableStateOf(false) }
    var genderExpanded by remember { mutableStateOf(false) }
    var academicYearExpanded by remember { mutableStateOf(false) }
    var statusExpanded by remember { mutableStateOf(false) }
    var prevGradeExpanded by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DossierSectionCard(
            title = "۱. اطلاعات هویتی و تماس دانش‌آموز",
            subtitle = "فقط نام و نام خانوادگی الزامی است؛ سایر فیلدها کاملاً اختیاری هستند."
        ) {
            val colors = lightCardFieldColors()
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = firstName,
                    onValueChange = { firstName = it; errorMsg = null },
                    label = { Text("نام *", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    colors = colors,
                    modifier = Modifier.weight(1f).fillMaxHeight().testTag("dossier_id_first")
                )
                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it; errorMsg = null },
                    label = { Text("نام خانوادگی *", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    colors = colors,
                    modifier = Modifier.weight(1f).fillMaxHeight().testTag("dossier_id_last")
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EditableDropdownField(
                    value = gender,
                    onValueChange = { gender = it },
                    label = "جنسیت",
                    options = StudentDossierPresets.genders,
                    isLightSurface = true,
                    horizontalScrollMenu = true,
                    suppressInlineMenu = true,
                    expandedOverride = genderExpanded,
                    onExpandedChange = { genderExpanded = it },
                    modifier = Modifier.weight(0.85f).fillMaxHeight()
                )
                PersianDatePickerField(
                    value = birthDate,
                    onValueChange = { birthDate = it },
                    label = "تاریخ تولد (شمسی)",
                    fieldColors = colors,
                    modifier = Modifier.weight(1.15f).fillMaxHeight()
                )
            }
            InlineDropdownChipTray(
                visible = genderExpanded,
                options = StudentDossierPresets.genders,
                selectedValue = gender,
                onSelect = { gender = it; genderExpanded = false },
                isLightSurface = true
            )
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nationalId,
                    onValueChange = { nationalId = it },
                    label = { Text("کد ملی", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = colors,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                OutlinedTextField(
                    value = studentCode,
                    onValueChange = { studentCode = it },
                    label = { Text("شناسه دانش‌آموزی", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = colors,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
            if (nationalId.isNotBlank() && nationalId.toAsciiDigits().length != 10) {
                Text(
                    text = "توجه: کد ملی معتبر معمولاً ۱۰ رقم است.",
                    color = MoalemYarColors.GoldDeep,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = birthPlace,
                    onValueChange = { birthPlace = it },
                    label = { Text("محل تولد", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    colors = colors,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                OutlinedTextField(
                    value = nationality,
                    onValueChange = { nationality = it },
                    label = { Text("ملیت", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    colors = colors,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
            OutlinedTextField(
                value = homeAddress,
                onValueChange = { homeAddress = it },
                label = { Text("نشانی منزل") },
                minLines = 2,
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = postalCode,
                onValueChange = { postalCode = it },
                label = { Text("کد پستی") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
        }

        DossierSectionCard(
            title = "۲. اطلاعات ثبت‌نام و وضعیت تحصیلی",
            subtitle = "کلاس فعلی: ${dossier.currentClass.title} (${dossier.currentClass.grade})"
        ) {
            val colors = lightCardFieldColors()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EditableDropdownField(
                    value = academicYear,
                    onValueChange = { academicYear = it },
                    label = "سال تحصیلی",
                    options = FieldPresetOptions.schoolYears,
                    isLightSurface = true,
                    horizontalScrollMenu = true,
                    suppressInlineMenu = true,
                    expandedOverride = academicYearExpanded,
                    onExpandedChange = { academicYearExpanded = it },
                    displayPersianDigits = true,
                    labelFontSize = 11.sp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                OutlinedTextField(
                    value = studentNumber,
                    onValueChange = { studentNumber = it },
                    label = {
                        Text(
                            text = "شماره دانش‌آموز در کلاس",
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = colors,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
            InlineDropdownChipTray(
                visible = academicYearExpanded,
                options = FieldPresetOptions.schoolYears,
                selectedValue = academicYear,
                onSelect = { academicYear = it; academicYearExpanded = false },
                isLightSurface = true,
                displayPersianDigits = true
            )
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PersianDatePickerField(
                    value = enrollmentDate,
                    onValueChange = { enrollmentDate = it },
                    label = "تاریخ ثبت‌نام",
                    fieldColors = colors,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                EditableDropdownField(
                    value = enrollmentStatus,
                    onValueChange = { enrollmentStatus = it },
                    label = "وضعیت ثبت‌نام",
                    options = StudentDossierPresets.enrollmentStatuses,
                    isLightSurface = true,
                    horizontalScrollMenu = true,
                    suppressInlineMenu = true,
                    expandedOverride = statusExpanded,
                    onExpandedChange = { statusExpanded = it },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
            InlineDropdownChipTray(
                visible = statusExpanded,
                options = StudentDossierPresets.enrollmentStatuses,
                selectedValue = enrollmentStatus,
                onSelect = { enrollmentStatus = it; statusExpanded = false },
                isLightSurface = true
            )
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = previousSchool,
                    onValueChange = { previousSchool = it },
                    label = { Text("مدرسه قبلی", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    colors = colors,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                EditableDropdownField(
                    value = previousGrade,
                    onValueChange = { previousGrade = it },
                    label = "پایه قبلی",
                    options = FieldPresetOptions.grades,
                    isLightSurface = true,
                    horizontalScrollMenu = true,
                    suppressInlineMenu = true,
                    expandedOverride = prevGradeExpanded,
                    onExpandedChange = { prevGradeExpanded = it },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
            InlineDropdownChipTray(
                visible = prevGradeExpanded,
                options = FieldPresetOptions.grades,
                selectedValue = previousGrade,
                onSelect = { previousGrade = it; prevGradeExpanded = false },
                isLightSurface = true
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("توضیحات تکمیلی فردی") },
                minLines = 2,
                colors = colors,
                modifier = Modifier.fillMaxWidth()
            )
            errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 11.5.sp, fontWeight = FontWeight.Bold) }
            Button(
                onClick = {
                    if (firstName.isBlank() || lastName.isBlank()) {
                        errorMsg = "نام و نام خانوادگی نمی‌تواند خالی باشد."
                    } else {
                        onSaveIdentity(
                            src.copy(
                                firstName = firstName.trim(),
                                lastName = lastName.trim(),
                                gender = gender.trim(),
                                birthDate = birthDate.trim(),
                                birthPlace = birthPlace.trim(),
                                nationality = nationality.trim(),
                                nationalId = nationalId.trim(),
                                studentCode = studentCode.trim(),
                                homeAddress = homeAddress.trim(),
                                postalCode = postalCode.trim(),
                                academicYear = academicYear.trim(),
                                studentNumber = studentNumber.trim(),
                                enrollmentDate = enrollmentDate.trim(),
                                previousSchool = previousSchool.trim(),
                                previousGrade = previousGrade.trim(),
                                enrollmentStatus = enrollmentStatus.ifBlank { "در حال تحصیل" },
                                notes = notes.trim()
                            )
                        )
                    }
                },
                shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Emerald,
                    contentColor = MoalemYarColors.GoldLight
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("dossier_save_identity")
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.size(6.dp))
                Text("ذخیره مشخصات هویتی و ثبت‌نام", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
            }
        }

        // تاریخچه ثبت‌نام و جابجایی بین کلاس‌ها
        DossierSectionCard(
            title = "تاریخچه ثبت‌نام و انتقال‌های کلاسی",
            subtitle = "سوابق دوره‌های قبلی بدون حذف اطلاعات تحصیلی و حضوروغیاب نگهداری می‌شوند",
            trailingContent = {
                OutlinedButton(
                    onClick = { showTransferDialog = true },
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("dossier_open_transfer_dialog")
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("انتقال / ارتقا", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        ) {
            if (dossier.enrollments.isEmpty()) {
                Text("سابقه ثبت‌نام جداگانه‌ای ثبت نشده است.", color = MoalemYarColors.MutedInk, fontSize = 11.5.sp)
            } else {
                dossier.enrollments.forEachIndexed { idx, e ->
                    if (idx > 0) HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "کلاس ${e.classTitle.ifBlank { "—" }} (${e.gradeLevel.ifBlank { "—" }}) — ${e.academicYear.ifBlank { "—" }.toPersianDigits()}",
                                color = MoalemYarColors.ForestDeep,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            DossierBadgePill(
                                text = if (e.isCurrent) "دوره فعلی" else e.status,
                                backgroundColor = if (e.isCurrent) MoalemYarColors.Emerald.copy(alpha = 0.14f) else MoalemYarColors.Cream,
                                contentColor = if (e.isCurrent) MoalemYarColors.Emerald else MoalemYarColors.MutedInk
                            )
                        }
                        if (e.enrollmentDate.isNotBlank() || e.transferDate.isNotBlank() || e.transferReason.isNotBlank()) {
                            Text(
                                text = buildList {
                                    if (e.enrollmentDate.isNotBlank()) add("شروع: ${e.enrollmentDate.toPersianDigits()}")
                                    if (e.transferDate.isNotBlank()) add("انتقال: ${e.transferDate.toPersianDigits()}")
                                    if (e.transferReason.isNotBlank()) add("علت: ${e.transferReason}")
                                }.joinToString(" • "),
                                color = MoalemYarColors.MutedInk,
                                fontSize = 10.5.sp
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTransferDialog) {
        StudentTransferDialog(
            currentClass = dossier.currentClass,
            allClasses = allClasses,
            currentAcademicYear = academicYear,
            currentStudentNumber = studentNumber,
            onDismiss = { showTransferDialog = false },
            onConfirmTransfer = { targetCls, year, num, date, reason, status ->
                onTransferStudent(targetCls, year, num, date, reason, status)
                showTransferDialog = false
            }
        )
    }
}

@Composable
internal fun StudentTransferDialog(
    currentClass: LocalClass,
    allClasses: List<LocalClass>,
    currentAcademicYear: String,
    currentStudentNumber: String,
    onDismiss: () -> Unit,
    onConfirmTransfer: (
        targetClass: LocalClass,
        newAcademicYear: String,
        newStudentNumber: String,
        transferDateShamsi: String,
        reason: String,
        newStatus: String
    ) -> Unit
) {
    var targetClass by remember { mutableStateOf(allClasses.firstOrNull { it.id != currentClass.id } ?: currentClass) }
    var newYear by remember { mutableStateOf(targetClass.schoolYear.ifBlank { currentAcademicYear }) }
    var newNumber by remember { mutableStateOf(currentStudentNumber) }
    var transferDate by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("ارتقای پایه / انتقال کلاسی") }
    var newStatus by remember { mutableStateOf("در حال تحصیل") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("انتقال یا ارتقای کلاس دانش‌آموز", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Text(
                    "تمام سوابق قبلی (حضوروغیاب، آزمون‌ها، کارنامه‌ها و یادداشت‌ها) دست‌نخورده باقی می‌مانند و یک دوره ثبت‌نام جدید باز می‌شود.",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                    fontSize = 11.sp
                )
                Text("انتخاب کلاس مقصد:", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                allClasses.forEach { cls ->
                    val picked = cls.id == targetClass.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (picked) MoalemYarColors.Gold else MoalemYarColors.Forest)
                            .clickable {
                                targetClass = cls
                                if (cls.schoolYear.isNotBlank()) newYear = cls.schoolYear
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "${cls.title} (${cls.grade})",
                            color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        if (cls.id == currentClass.id) {
                            Text("فعلی", color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.GoldLight, fontSize = 10.sp)
                        }
                    }
                }
                OutlinedTextField(
                    value = newYear,
                    onValueChange = { newYear = it },
                    label = { Text("سال تحصیلی دوره جدید") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newNumber,
                    onValueChange = { newNumber = it },
                    label = { Text("شماره در کلاس جدید (اختیاری)") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                PersianDatePickerField(
                    value = transferDate,
                    onValueChange = { transferDate = it },
                    label = "تاریخ انتقال / ثبت‌نام",
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("علت انتقال یا توضیح") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                EditableDropdownField(
                    value = newStatus,
                    onValueChange = { newStatus = it },
                    label = "وضعیت جدید",
                    options = StudentDossierPresets.enrollmentStatuses,
                    horizontalScrollMenu = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmTransfer(targetClass, newYear, newNumber, transferDate, reason, newStatus) },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp).testTag("dossier_confirm_transfer")
            ) {
                Text("ثبت انتقال با حفظ سوابق", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}
