package ir.moalemyar.app.ui.dossier

import android.content.Intent
import android.icu.util.Calendar
import android.icu.util.ULocale
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ir.moalemyar.app.data.local.DossierSection
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.data.local.LocalTeacherOpsRepository
import ir.moalemyar.app.data.local.LocalTeacherRepository
import ir.moalemyar.app.data.local.StudentDossierRepository
import ir.moalemyar.app.ui.home.ModernFeedbackBanner
import ir.moalemyar.app.ui.home.PdfPreviewRequest
import ir.moalemyar.app.ui.home.UnifiedPdfPreviewDialog
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.formatNumericPersianDate
import ir.moalemyar.app.ui.theme.parseNumericPersianDate
import ir.moalemyar.app.ui.theme.toAsciiDigits
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.StudentAvatar
import ir.moalemyar.app.util.StudentPhotoUtils
import ir.moalemyar.app.util.TeacherPdfAndShareUtils

private fun newDossierPersianCal(): Calendar =
    Calendar.getInstance(ULocale("fa_IR@calendar=persian"))

/**
 * صفحه جامع مدیریت پرونده دانش‌آموز (۱۵ بخش یکپارچه، کاملاً آفلاین و جدا از گاوصندوق اسناد معلم).
 */
@Composable
internal fun StudentDossierDashboardScreen(
    studentId: Long,
    fallbackClass: LocalClass,
    allClasses: List<LocalClass>,
    classStudents: List<LocalStudent>,
    termTitle: String,
    term1Month: String,
    term2Month: String,
    onSetTermMonth: (term: String, month: String) -> Unit,
    onSelectTerm: (String) -> Unit,
    schoolName: String,
    teacherName: String,
    onAwardStar: (LocalStudent) -> Unit,
    onStudentDeleted: (LocalStudent) -> Unit,
    onDataUpdated: () -> Unit,
    onNavigateToModule: (menu: Int, moduleTable: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val dossierRepo = remember { StudentDossierRepository(context) }
    val teacherRepo = remember { LocalTeacherRepository(context) }
    val opsRepo = remember { LocalTeacherOpsRepository(context) }
    val todayShamsi = remember { formatNumericPersianDate(newDossierPersianCal()) }

    var localTick by remember { mutableIntStateOf(0) }
    var selectedSection by remember(studentId) { mutableStateOf(DossierSection.OVERVIEW) }
    var showAllSectionsDialog by remember(studentId) { mutableStateOf(false) }
    var showTransferFromOverview by remember(studentId) { mutableStateOf(false) }
    var showDeleteConfirm by remember(studentId) { mutableStateOf(false) }
    var preselectedGuardianId by remember(studentId) { mutableStateOf<Long?>(null) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    val dossier = remember(studentId, fallbackClass.id, termTitle, localTick) {
        dossierRepo.loadComprehensiveDossier(studentId, fallbackClass, termTitle)
    }

    BackHandler {
        when {
            showAllSectionsDialog -> showAllSectionsDialog = false
            selectedSection != DossierSection.OVERVIEW -> selectedSection = DossierSection.OVERVIEW
            else -> onDismiss()
        }
    }

    if (dossier == null) {
        onDismiss()
        return
    }

    val refreshAll: () -> Unit = {
        localTick++
        onDataUpdated()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = StudentPhotoUtils.savePhotoFromUri(context, uri, dossier.identity.studentId)
            if (savedPath != null) {
                if (dossier.identity.photoPath.isNotBlank() && dossier.identity.photoPath != savedPath) {
                    StudentPhotoUtils.deletePhotoFile(dossier.identity.photoPath)
                }
                teacherRepo.updateStudentPhoto(dossier.identity.studentId, savedPath)
                refreshAll()
                feedbackMessage = "عکس دانش‌آموز در پرونده به‌روزرسانی شد."
            } else {
                feedbackMessage = "امکان خواندن تصویر انتخاب‌شده وجود ندارد."
            }
        }
    }

    var pendingPdfPreview by remember { mutableStateOf<PdfPreviewRequest?>(null) }

    fun callPhone(phone: String) {
        val clean = phone.toAsciiDigits().trim()
        runCatching {
            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")))
        }.onFailure { feedbackMessage = "امکان باز کردن شماره‌گیر گوشی وجود ندارد." }
    }

    fun smsPhone(phone: String, guardianName: String) {
        val clean = phone.toAsciiDigits().trim()
        val stuName = "${dossier.identity.firstName} ${dossier.identity.lastName}".trim()
        val greeting = if (guardianName.isNotBlank()) "با سلام و احترام ${guardianName.trim()} گرامی؛" else "با سلام و احترام؛"
        val body = "$greeting در خصوص دانش‌آموز «$stuName» پیام ارسال شد.\nبا تشکر، ${teacherName.ifBlank { "آموزگار کلاس" }}"
        runCatching {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$clean")).apply {
                putExtra("sms_body", body)
            }
            context.startActivity(intent)
        }.onFailure { feedbackMessage = "امکان باز کردن برنامه پیامک وجود ندارد." }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 14.dp)
                .widthIn(max = 700.dp),
            shape = RoundedCornerShape(24.dp),
            color = MoalemYarColors.ForestDeep
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.2.dp, MoalemYarColors.Gold.copy(alpha = 0.75f), RoundedCornerShape(24.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // هدر ثابت پرونده
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudentAvatar(
                        photoPath = dossier.identity.photoPath,
                        firstName = dossier.identity.firstName,
                        size = 48.dp,
                        borderColor = MoalemYarColors.Gold,
                        fontSizeSp = 17
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${dossier.identity.firstName} ${dossier.identity.lastName}",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "کلاس ${dossier.currentClass.title} • ${dossier.currentClass.grade} • ${dossier.identity.enrollmentStatus}",
                            color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { showAllSectionsDialog = true },
                        modifier = Modifier.testTag("dossier_all_sections_btn")
                    ) {
                        Icon(Icons.Default.Apps, contentDescription = "فهرست همه بخش‌های پرونده", tint = MoalemYarColors.GoldLight)
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("dossier_close_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "بستن پرونده", tint = MoalemYarColors.Ivory)
                    }
                }

                // نوار تب‌های افقی ۱۵ بخش
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DossierSection.entries.forEach { sec ->
                        val picked = selectedSection == sec
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    when {
                                        picked -> MoalemYarColors.Gold
                                        sec.isSensitive -> MoalemYarColors.Forest.copy(alpha = 0.9f)
                                        else -> MoalemYarColors.Forest
                                    }
                                )
                                .border(
                                    width = if (picked) 1.dp else 0.7.dp,
                                    color = if (picked) MoalemYarColors.GoldLight else MoalemYarColors.Gold.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    selectedSection = sec
                                    feedbackMessage = null
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("dossier_tab_${sec.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (sec.isSensitive) {
                                Icon(
                                    Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.GoldLight,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = sec.shortTitle,
                                color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                fontSize = 11.5.sp,
                                fontWeight = if (picked) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                feedbackMessage?.let { msg ->
                    ModernFeedbackBanner(msg) { feedbackMessage = null }
                }

                HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))

                // بدنه اسکرول‌شونده بخش فعال
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (selectedSection) {
                        DossierSection.OVERVIEW -> DossierOverviewTab(
                            dossier = dossier,
                            onChangePhotoClick = {
                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onNavigateSection = { selectedSection = it },
                            onCallPhone = ::callPhone,
                            onSmsPhone = ::smsPhone,
                            onOpenTransferDialog = { showTransferFromOverview = true },
                            onAwardStarClick = { onAwardStar(dossier.baseDossier.student) },
                            onRequestDeleteStudent = { showDeleteConfirm = true }
                        )

                        DossierSection.IDENTITY -> DossierIdentityTab(
                            dossier = dossier,
                            allClasses = allClasses,
                            onSaveIdentity = { updated ->
                                dossierRepo.updateStudentIdentity(updated)
                                refreshAll()
                                feedbackMessage = "مشخصات هویتی و ثبت‌نام «${updated.firstName} ${updated.lastName}» ذخیره شد."
                            },
                            onTransferStudent = { targetCls, year, num, date, reason, status ->
                                dossierRepo.transferOrAdvanceStudent(
                                    studentId = dossier.identity.studentId,
                                    targetClass = targetCls,
                                    newAcademicYear = year,
                                    newStudentNumber = num,
                                    transferDateShamsi = date,
                                    transferReason = reason,
                                    newStatus = status
                                )
                                refreshAll()
                                feedbackMessage = "دانش‌آموز با حفظ کامل سوابق به کلاس «${targetCls.title}» منتقل شد."
                            }
                        )

                        DossierSection.GUARDIANS -> DossierGuardiansTab(
                            dossier = dossier,
                            onSaveGuardian = { id, name, rel, primary, mob, alt, hw, occ, addr, method, emerg, notes ->
                                dossierRepo.saveGuardian(
                                    id, dossier.identity.studentId, name, rel, primary, mob, alt, hw, occ, addr, method, emerg, notes
                                )
                                refreshAll()
                                feedbackMessage = "اطلاعات ولی «$name» ذخیره شد."
                            },
                            onDeleteGuardian = { g ->
                                dossierRepo.deleteGuardian(dossier.identity.studentId, g.id)
                                refreshAll()
                                feedbackMessage = "ولی «${g.fullName}» حذف شد."
                            },
                            onCallPhone = ::callPhone,
                            onSmsPhone = ::smsPhone,
                            onLogCommWithGuardian = { g ->
                                preselectedGuardianId = g.id
                                selectedSection = DossierSection.COMMUNICATION
                            }
                        )

                        DossierSection.HEALTH -> DossierHealthTab(
                            dossier = dossier,
                            onSaveHealth = { profile ->
                                dossierRepo.saveHealthProfile(profile)
                                refreshAll()
                                feedbackMessage = "اطلاعات محرمانه سلامت و ایمنی ذخیره شد."
                            },
                            onOpenDocumentsTab = { selectedSection = DossierSection.DOCUMENTS }
                        )

                        DossierSection.EDUCATION -> DossierEducationTab(
                            dossier = dossier,
                            onSaveLearningProfile = { lp ->
                                dossierRepo.saveLearningProfile(lp)
                                refreshAll()
                                feedbackMessage = "پروفایل یادگیری دانش‌آموز ذخیره شد."
                            },
                            onSaveSubjectSkill = { skill ->
                                dossierRepo.saveSubjectSkill(skill)
                                refreshAll()
                                feedbackMessage = "مهارت درس «${skill.subjectName}» ذخیره شد."
                            },
                            onDeleteSubjectSkill = { id ->
                                dossierRepo.deleteSubjectSkill(id)
                                refreshAll()
                                feedbackMessage = "رکورد مهارت درس حذف شد."
                            }
                        )

                        DossierSection.ACADEMICS -> DossierAcademicsTab(
                            dossier = dossier,
                            termTitle = termTitle,
                            term1Month = term1Month,
                            term2Month = term2Month,
                            onSetTermMonth = onSetTermMonth,
                            schoolName = schoolName,
                            teacherName = teacherName,
                            onSelectTerm = onSelectTerm,
                            onSaveReportCardEntry = { subj, level, comment ->
                                opsRepo.saveReportCardEntry(dossier.identity.studentId, dossier.currentClass.id, termTitle, subj, level, comment)
                                refreshAll()
                            },
                            onSaveTermRemarks = { disc, coop, hyg, general ->
                                opsRepo.saveStudentTermRemarks(dossier.identity.studentId, dossier.currentClass.id, termTitle, disc, coop, hyg, general)
                                refreshAll()
                            },
                            onExportReportCardPdf = {
                                val stu = dossier.identity
                                val rcData = dossier.baseDossier.reportCard
                                val term = termTitle
                                val tMonth = if (termTitle == "نوبت دوم") term2Month else term1Month
                                val stuName = "${stu.firstName} ${stu.lastName}".trim()
                                pendingPdfPreview = PdfPreviewRequest(
                                    title = "کارنامه $term — $stuName",
                                    suggestedFileName = "کارنامه_${stu.firstName}_${stu.lastName}_$term.pdf",
                                    badgeText = "کارنامه رسمی",
                                    successMessage = "کارنامه رسمی PDF دانش‌آموز ذخیره شد."
                                ) { ctx, uri ->
                                    TeacherPdfAndShareUtils.exportOfficialReportCardPdf(
                                        context = ctx,
                                        destination = uri,
                                        data = rcData,
                                        termTitle = term,
                                        termMonth = tMonth,
                                        teacherName = teacherName,
                                        schoolName = schoolName
                                    )
                                }
                            },
                            onShareReportCardPdf = {
                                runCatching {
                                    TeacherPdfAndShareUtils.shareCachePdf(context, "report_card_${dossier.identity.studentId}") { uri ->
                                        TeacherPdfAndShareUtils.exportOfficialReportCardPdf(
                                            context = context,
                                            destination = uri,
                                            data = dossier.baseDossier.reportCard,
                                            termTitle = termTitle,
                                            termMonth = if (termTitle == "نوبت دوم") term2Month else term1Month,
                                            teacherName = teacherName,
                                            schoolName = schoolName
                                        )
                                    }
                                }.onFailure { feedbackMessage = it.message ?: "ارسال کارنامه انجام نشد." }
                            },
                            onOpenSourceModule = { menu, moduleTable ->
                                onDismiss()
                                onNavigateToModule(menu, moduleTable)
                            }
                        )

                        DossierSection.ATTENDANCE -> DossierAttendanceTab(
                            dossier = dossier,
                            onOpenAttendanceModule = {
                                onDismiss()
                                onNavigateToModule(1, "attendance")
                            }
                        )

                        DossierSection.BEHAVIOR -> DossierBehaviorTab(
                            dossier = dossier,
                            todayShamsi = todayShamsi,
                            onSaveBehavior = { rec ->
                                dossierRepo.saveBehavioralRecord(rec, todayShamsi)
                                refreshAll()
                                feedbackMessage = "مشاهده رفتاری ذخیره شد."
                            },
                            onDeleteBehavior = { id ->
                                dossierRepo.deleteBehavioralRecord(id)
                                refreshAll()
                                feedbackMessage = "مشاهده رفتاری حذف شد."
                            }
                        )

                        DossierSection.SUPPORT -> DossierSupportTab(
                            dossier = dossier,
                            todayShamsi = todayShamsi,
                            onSavePlan = { plan ->
                                dossierRepo.saveSupportPlan(plan)
                                refreshAll()
                                feedbackMessage = "برنامه حمایتی «${plan.subjectOrArea}» ذخیره شد."
                            },
                            onDeletePlan = { id ->
                                dossierRepo.deleteSupportPlan(id)
                                refreshAll()
                                feedbackMessage = "برنامه حمایتی حذف شد."
                            }
                        )

                        DossierSection.DOCUMENTS -> DossierDocumentsTab(
                            dossier = dossier,
                            schoolName = schoolName,
                            todayShamsi = todayShamsi,
                            onAddDocument = { title, cat, desc, imported ->
                                dossierRepo.addDocument(dossier.identity.studentId, title, cat, desc, imported)
                                refreshAll()
                                feedbackMessage = "مدرک «$title» در پرونده دانش‌آموز ذخیره شد."
                            },
                            onDeleteDocument = { doc ->
                                dossierRepo.deleteDocument(doc)
                                refreshAll()
                                feedbackMessage = "مدرک «${doc.title}» حذف شد."
                            },
                            onFeedback = { feedbackMessage = it }
                        )

                        DossierSection.COMMUNICATION -> DossierCommunicationTab(
                            dossier = dossier,
                            todayShamsi = todayShamsi,
                            preselectedGuardianId = preselectedGuardianId,
                            onClearPreselectedGuardian = { preselectedGuardianId = null },
                            onAddCommunicationLog = { gId, contact, method, subject, details, agreement, hapDate, followUp, status ->
                                opsRepo.saveCommunicationLog(
                                    id = null,
                                    studentId = dossier.identity.studentId,
                                    contactName = contact,
                                    method = method,
                                    subject = subject,
                                    details = details,
                                    followUpDateShamsi = followUp,
                                    status = status,
                                    guardianId = gId,
                                    happenedDateShamsi = hapDate,
                                    agreement = agreement
                                )
                                refreshAll()
                                feedbackMessage = "سابقه ارتباط با اولیا ثبت و با بخش اولیا همگام شد."
                            },
                            onOpenParentsModule = {
                                onDismiss()
                                onNavigateToModule(4, "communication_logs")
                            }
                        )

                        DossierSection.ACHIEVEMENTS -> DossierAchievementsTab(
                            dossier = dossier,
                            schoolName = schoolName,
                            teacherName = teacherName,
                            todayShamsi = todayShamsi,
                            onAwardStarClick = { onAwardStar(dossier.baseDossier.student) },
                            onSaveAchievement = { ac ->
                                dossierRepo.saveAchievement(ac)
                                refreshAll()
                                feedbackMessage = "افتخار «${ac.title}» ذخیره شد."
                            },
                            onDeleteAchievement = { id ->
                                dossierRepo.deleteAchievement(id)
                                refreshAll()
                                feedbackMessage = "افتخار حذف شد."
                            }
                        )

                        DossierSection.TIMELINE -> DossierTimelineTab(dossier = dossier)

                        DossierSection.NOTES -> DossierNotesTab(
                            dossier = dossier,
                            todayShamsi = todayShamsi,
                            onSaveNote = { note ->
                                dossierRepo.saveDossierNote(note)
                                refreshAll()
                                feedbackMessage = "یادداشت در پرونده ذخیره شد."
                            },
                            onDeleteNote = { id ->
                                dossierRepo.deleteDossierNote(id)
                                refreshAll()
                                feedbackMessage = "یادداشت حذف شد."
                            },
                            onConvertToReminder = { note ->
                                val targetDate = note.followUpDate.ifBlank { todayShamsi }
                                val dueMillis = runCatching {
                                    parseNumericPersianDate(targetDate).apply {
                                        set(Calendar.HOUR_OF_DAY, 8)
                                        set(Calendar.MINUTE, 30)
                                    }.timeInMillis
                                }.getOrElse { System.currentTimeMillis() + 86_400_000L }
                                val fullName = "${dossier.identity.firstName} ${dossier.identity.lastName}".trim()
                                teacherRepo.addReminder(
                                    title = "پیگیری پرونده $fullName: ${note.title}",
                                    dueAt = dueMillis,
                                    description = if (note.isSensitive) "مورد ثبت‌شده در پرونده دانش‌آموز (جهت مشاهده به یادداشت پرونده مراجعه شود)" else note.content,
                                    category = "دانش‌آموزی",
                                    priority = note.priority
                                )
                                refreshAll()
                                feedbackMessage = "یادآور برای تاریخ ${targetDate.toPersianDigits()} ثبت شد."
                            }
                        )

                        DossierSection.REPORTS -> DossierReportsAndDataTab(
                            dossier = dossier,
                            classStudents = classStudents,
                            teacherName = teacherName,
                            schoolName = schoolName,
                            todayShamsi = todayShamsi,
                            onClassDataImported = { msg ->
                                refreshAll()
                                feedbackMessage = msg
                            },
                            onFeedback = { feedbackMessage = it }
                        )
                    }
                }
            }
        }
    }

    if (showAllSectionsDialog) {
        AlertDialog(
            onDismissRequest = { showAllSectionsDialog = false },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("فهرست بخش‌های پرونده دانش‌آموز", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    DossierSection.entries.forEach { sec ->
                        val picked = selectedSection == sec
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (picked) MoalemYarColors.Gold else MoalemYarColors.Forest)
                                .clickable {
                                    selectedSection = sec
                                    showAllSectionsDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${(sec.index + 1).toPersianDigits()}. ${sec.title}",
                                color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (sec.isSensitive) {
                                Icon(
                                    Icons.Default.Lock,
                                    contentDescription = "محرمانه",
                                    tint = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.GoldLight,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAllSectionsDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("بستن", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showTransferFromOverview) {
        StudentTransferDialog(
            currentClass = dossier.currentClass,
            allClasses = allClasses,
            currentAcademicYear = dossier.identity.academicYear.ifBlank { dossier.currentClass.schoolYear },
            currentStudentNumber = dossier.identity.studentNumber,
            onDismiss = { showTransferFromOverview = false },
            onConfirmTransfer = { targetCls, year, num, date, reason, status ->
                dossierRepo.transferOrAdvanceStudent(
                    studentId = dossier.identity.studentId,
                    targetClass = targetCls,
                    newAcademicYear = year,
                    newStudentNumber = num,
                    transferDateShamsi = date,
                    transferReason = reason,
                    newStatus = status
                )
                showTransferFromOverview = false
                refreshAll()
                feedbackMessage = "انتقال دانش‌آموز به «${targetCls.title}» با حفظ کامل سوابق ثبت شد."
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("حذف کامل پرونده دانش‌آموز", fontWeight = FontWeight.ExtraBold) },
            text = {
                Text("تمام اطلاعات، سوابق حضور، آزمون‌ها، اولیا و مدارک پیوست «${dossier.identity.firstName} ${dossier.identity.lastName}» برای همیشه حذف می‌شوند. ادامه می‌دهید؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onStudentDeleted(dossier.baseDossier.student)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MoalemYarColors.OnDark),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("حذف دائمی پرونده", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("انصراف", color = MoalemYarColors.Ivory)
                }
            }
        )
    }

    pendingPdfPreview?.let { req ->
        UnifiedPdfPreviewDialog(
            request = req,
            onDismiss = { pendingPdfPreview = null },
            onFeedback = { feedbackMessage = it }
        )
    }
}
