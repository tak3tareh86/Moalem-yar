package ir.moalemyar.app.ui.home

import android.graphics.Bitmap
import android.icu.util.Calendar
import android.icu.util.ULocale
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.R
import ir.moalemyar.app.data.local.CalendarRepository
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.data.local.LocalClassToolsRepository
import ir.moalemyar.app.data.local.LocalEducationRepository
import ir.moalemyar.app.data.local.LocalFeatureRepository
import ir.moalemyar.app.data.local.LocalTeacherOpsRepository
import ir.moalemyar.app.data.local.LocalTeacherRepository
import ir.moalemyar.app.ui.components.EmeraldGoldSection
import ir.moalemyar.app.ui.components.EmeraldIconBadge
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.formatFullPersianDate
import ir.moalemyar.app.ui.theme.formatNumericPersianDate
import ir.moalemyar.app.ui.theme.formatShortPersianDate
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.ui.studio.StudioWorkspaceScreen
import ir.moalemyar.app.ui.vault.DocumentVaultScreen
import ir.moalemyar.app.util.StudentPhotoUtils
import ir.moalemyar.app.vault.core.VaultSessionManager

internal fun newPersianCalendar(): Calendar =
    Calendar.getInstance(ULocale("fa_IR@calendar=persian"))

private data class HomeAction(
    val title: String,
    val iconRes: Int,
    val targetMenu: Int,
    val targetModuleTable: String,
    val testTag: String
)

private data class HomeStat(
    val title: String,
    val value: String,
    val detail: String,
    val iconRes: Int,
    val targetMenu: Int,
    val targetModuleTable: String,
    val testTag: String
)

private val homeActions = listOf(
    HomeAction("دانش‌آموزان", R.drawable.students, 1, "students", "action_students"),
    HomeAction("حضور و غیاب", R.drawable.attendance, 1, "attendance", "action_attendance"),
    HomeAction("تکالیف", R.drawable.assignments, 2, "assignments", "action_assignments"),
    HomeAction("ارزشیابی", R.drawable.evaluation, 2, "evaluations", "action_evaluation"),
    HomeAction("طرح درس", R.drawable.lesson_plan, 2, "lesson_plans", "action_lesson_plan"),
    HomeAction("آزمون", R.drawable.exams, 2, "exams", "action_exams"),
    HomeAction("اولیا", R.drawable.parent_communication, 4, "communication_logs", "action_parents"),
    HomeAction("منابع درسی", R.drawable.learning_resources, 2, "learning_resources", "action_resources")
)

@Composable
fun MoalemYarHomeScreen(
    isDarkTheme: Boolean = false,
    onToggleDarkTheme: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val teacherRepository = remember { LocalTeacherRepository(context) }
    val featureRepository = remember { LocalFeatureRepository(context) }
    val educationRepository = remember { LocalEducationRepository(context) }
    val opsRepository = remember { LocalTeacherOpsRepository(context) }

    var selectedMenu by remember { mutableIntStateOf(0) }
    var moreActiveTab by remember { mutableIntStateOf(0) }
    var requestedModuleTable by remember { mutableStateOf<String?>(null) }
    var settingsTrigger by remember { mutableIntStateOf(0) }
    var dataVersion by remember { mutableIntStateOf(0) }
    var savedClassId by remember {
        mutableStateOf(featureRepository.getPreference("selected_class_id").toLongOrNull())
    }
    var teacherName by remember(dataVersion) {
        mutableStateOf(featureRepository.getPreference("teacher_name"))
    }
    var teacherSchool by remember(dataVersion) {
        mutableStateOf(featureRepository.getPreference("teacher_school"))
    }
    var teacherRole by remember(dataVersion) {
        mutableStateOf(featureRepository.getPreference("teacher_role"))
    }
    var teacherPhotoPath by remember(dataVersion) {
        mutableStateOf(featureRepository.getPreference("teacher_photo_path"))
    }
    var editingPhotoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showDocumentVault by remember { mutableStateOf(false) }
    var showContentStudio by remember { mutableStateOf(false) }
    var showOnboardingDialog by remember {
        mutableStateOf(
            featureRepository.getPreference("onboarding_done") != "1" &&
                teacherRepository.getClasses().isEmpty()
        )
    }

    val classes = remember(dataVersion) { teacherRepository.getClasses() }
    val activeClass = classes.firstOrNull { it.id == savedClassId } ?: classes.firstOrNull()

    if (showDocumentVault) {
        DocumentVaultScreen(
            onClose = {
                VaultSessionManager.lock(context, wipeShareFiles = true)
                showDocumentVault = false
            }
        )
        return
    }

    if (showContentStudio) {
        StudioWorkspaceScreen(
            selectedClassId = activeClass?.id,
            onClose = { showContentStudio = false }
        )
        return
    }

    val teacherPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            StudentPhotoUtils.loadPreviewBitmapFromUri(context, uri)?.let { bmp ->
                editingPhotoBitmap = bmp
            }
        }
    }

    val activeClassStudentCount = remember(activeClass?.id, dataVersion) {
        activeClass?.let { teacherRepository.getStudents(it.id).size } ?: 0
    }

    val selectClass: (Long) -> Unit = { classId ->
        savedClassId = classId
        featureRepository.savePreference("selected_class_id", classId.toString())
    }

    val navigateToModule: (Int, String?) -> Unit = { menu, moduleTable ->
        requestedModuleTable = moduleTable
        selectedMenu = menu
    }

    val openSettingsScreen: () -> Unit = {
        requestedModuleTable = "security"
        settingsTrigger++
        selectedMenu = 4
    }

    BackHandler(enabled = selectedMenu != 0) {
        requestedModuleTable = null
        selectedMenu = 0
    }

    val contextualHeader = remember(
        selectedMenu,
        activeClass?.id,
        activeClassStudentCount,
        dataVersion,
        moreActiveTab
    ) {
        val cal = newPersianCalendar()
        val shortDate = formatShortPersianDate(cal)
        val todayNumeric = formatNumericPersianDate(cal)
        when (selectedMenu) {
            1 -> {
                val subtitle = when {
                    activeClass == null -> "ثبت کلاس و مدیریت پرونده دانش‌آموزان"
                    activeClassStudentCount == 0 -> "افزودن دانش‌آموزان و تنظیم برنامه هفتگی"
                    else -> {
                        val recordedToday = teacherRepository.getAttendanceForDate(activeClass.id, todayNumeric).size
                        when {
                            recordedToday == 0 ->
                                "${activeClassStudentCount.toPersianDigits()} دانش‌آموز • حضور امروز ثبت نشده"
                            recordedToday < activeClassStudentCount ->
                                "${activeClassStudentCount.toPersianDigits()} دانش‌آموز • حضور امروز (${recordedToday.toPersianDigits()}/${activeClassStudentCount.toPersianDigits()})"
                            else ->
                                "${activeClassStudentCount.toPersianDigits()} دانش‌آموز • حضور امروز کامل ثبت شد"
                        }
                    }
                }
                ContextualHeaderUi(
                    title = "کلاس من",
                    subtitle = subtitle,
                    iconRes = R.drawable.students,
                    shortDateLabel = shortDate
                )
            }
            2 -> {
                val openAssignments = activeClass?.let {
                    educationRepository.getAssignments(it.id).count { a -> a.status != "closed" && a.status != "done" }
                } ?: 0
                val examsCount = educationRepository.getExams(activeClass?.id).size
                val plansCount = educationRepository.getLessonPlans(activeClass?.id).size
                val parts = buildList {
                    if (openAssignments > 0) add("${openAssignments.toPersianDigits()} تکلیف باز")
                    if (examsCount > 0) add("${examsCount.toPersianDigits()} آزمون")
                    if (plansCount > 0 && size < 2) add("${plansCount.toPersianDigits()} طرح درس")
                }
                ContextualHeaderUi(
                    title = "آموزش و یادگیری",
                    subtitle = if (parts.isNotEmpty()) parts.joinToString(" • ") else "طراحی درس، تکالیف و ارزشیابی توصیفی",
                    iconRes = R.drawable.lesson_plan,
                    shortDateLabel = shortDate
                )
            }
            3 -> ContextualHeaderUi(
                title = "جعبه‌ابزار معلم",
                subtitle = "ابزارهای دقیق و سریع برای مدیریت کلاس درس",
                iconRes = R.drawable.guide,
                shortDateLabel = shortDate
            )
            4 -> when (moreActiveTab) {
                0 -> {
                    val followUps = opsRepository.getCommunicationLogs(activeClass?.id).count { it.status == "follow_up" }
                    ContextualHeaderUi(
                        title = "ارتباط با اولیا",
                        subtitle = if (followUps > 0) "${followUps.toPersianDigits()} مورد نیازمند پیگیری" else "ثبت تماس‌ها، جلسات و قالب پیام",
                        iconRes = R.drawable.parent_communication,
                        shortDateLabel = shortDate
                    )
                }
                1 -> ContextualHeaderUi(
                    title = "گزارش‌ها و کارنامه",
                    subtitle = "کارنامه توصیفی و تحلیل پیشرفت تحصیلی",
                    iconRes = R.drawable.reports,
                    shortDateLabel = shortDate
                )
                2 -> ContextualHeaderUi(
                    title = "جستجوی سراسری",
                    subtitle = "جستجوی فوری در تمام سوابق آفلاین",
                    iconRes = R.drawable.guide,
                    shortDateLabel = shortDate
                )
                else -> ContextualHeaderUi(
                    title = "تنظیمات و امنیت",
                    subtitle = "قفل سه‌حالته، حالت شب و پشتیبان رمزنگاری",
                    iconRes = R.drawable.settings,
                    shortDateLabel = shortDate,
                    showSettingsButton = false
                )
            }
            5 -> {
                val pendingReminders = teacherRepository.getReminders(includeCompleted = false).size
                val openTasks = featureRepository.count("teacher_tasks", "completed = 0")
                ContextualHeaderUi(
                    title = "تقویم و برنامه‌ریزی",
                    subtitle = when {
                        pendingReminders > 0 && openTasks > 0 ->
                            "${pendingReminders.toPersianDigits()} یادآور • ${openTasks.toPersianDigits()} کار باز"
                        pendingReminders > 0 -> "${pendingReminders.toPersianDigits()} یادآور فعال در پیش رو"
                        openTasks > 0 -> "${openTasks.toPersianDigits()} کار در انتظار انجام"
                        else -> "تقویم شمسی، برنامه هفتگی و مدیریت زمان معلم"
                    },
                    iconRes = R.drawable.calendar,
                    shortDateLabel = shortDate
                )
            }
            else -> ContextualHeaderUi(
                title = "معلم‌یار",
                subtitle = "دستیار هوشمند و آفلاین آموزگار",
                iconRes = R.drawable.home,
                shortDateLabel = shortDate
            )
        }
    }

    Scaffold(
        containerColor = MoalemYarColors.ForestDeep,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (selectedMenu != 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MoalemYarGradients.background)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    MenuFloatingHeader(
                        header = contextualHeader,
                        onOpenSettings = openSettingsScreen
                    )
                }
            }
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .shadow(
                            elevation = 12.dp,
                            shape = RoundedCornerShape(22.dp),
                            ambientColor = MoalemYarColors.ForestDeep.copy(alpha = 0.45f),
                            spotColor = MoalemYarColors.Gold.copy(alpha = 0.20f)
                        )
                        .clip(RoundedCornerShape(22.dp))
                        .background(MoalemYarColors.ForestDeep)
                        .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.72f), RoundedCornerShape(22.dp))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf(
                        R.drawable.home to "خانه",
                        R.drawable.students to "کلاس من",
                        R.drawable.lesson_plan to "آموزش",
                        R.drawable.guide to "ابزارها",
                        R.drawable.reports to "بیشتر",
                        R.drawable.calendar to "تقویم"
                    ).forEachIndexed { index, item ->
                        val isSelected = selectedMenu == index
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isSelected) MoalemYarColors.Emerald else Color.Transparent)
                                .clickable {
                                    requestedModuleTable = null
                                    selectedMenu = index
                                }
                                .testTag("nav_tab_$index"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Image(
                                painter = painterResource(item.first),
                                contentDescription = item.second,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.second,
                                color = if (isSelected) MoalemYarColors.Gold else MoalemYarColors.Ivory,
                                fontSize = 9.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }
            }
        }
    ) { scaffoldPadding ->
        if (selectedMenu == 0) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MoalemYarGradients.background)
                    .padding(scaffoldPadding)
                    .statusBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    HomeProfileStrip(
                        onOpenSettings = openSettingsScreen
                    )
                }
                item {
                    TeacherProfileHeroCard(
                        teacherName = teacherName,
                        teacherSchool = teacherSchool,
                        teacherRole = teacherRole,
                        teacherPhotoPath = teacherPhotoPath,
                        activeClass = activeClass,
                        classCount = classes.size,
                        studentCount = activeClassStudentCount,
                        onPickPhoto = {
                            teacherPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onAdjustCurrentPhoto = {
                            val current = StudentPhotoUtils.loadBitmap(teacherPhotoPath)
                            if (current != null) {
                                editingPhotoBitmap = current
                            } else {
                                teacherPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        },
                        onDeletePhoto = {
                            if (teacherPhotoPath.isNotBlank()) {
                                StudentPhotoUtils.deletePhotoFile(teacherPhotoPath)
                            }
                            teacherPhotoPath = ""
                            featureRepository.savePreference("teacher_photo_path", "")
                            dataVersion++
                        },
                        onEditProfile = { showProfileDialog = true }
                    )
                }
                item {
                    ActiveClassSelectorBar(
                        classes = classes,
                        activeClass = activeClass,
                        onSelectClass = selectClass,
                        onAddClassClick = { navigateToModule(1, "classes") }
                    )
                }
                item {
                    DailyOverview(
                        activeClass = activeClass,
                        dataVersion = dataVersion,
                        onNavigate = navigateToModule
                    )
                }
                item { QuickActionsSection(onNavigate = navigateToModule) }
                item {
                    DocumentVaultEntryCard(
                        onClick = { showDocumentVault = true }
                    )
                }
                item {
                    StudioContentStudioEntryCard(
                        onClick = { showContentStudio = true }
                    )
                }
                item { TodayHubSection(activeClass = activeClass, dataVersion = dataVersion, onNavigate = navigateToModule) }
                item { FooterMotto() }
            }
        } else {
            MainMenuContent(
                menuIndex = selectedMenu,
                modifier = Modifier
                    .fillMaxSize()
                    .background(MoalemYarGradients.background)
                    .padding(scaffoldPadding),
                selectedClassId = activeClass?.id,
                onSelectClass = selectClass,
                dataVersion = dataVersion,
                onDataChanged = { dataVersion++ },
                requestedModuleTable = requestedModuleTable,
                isDarkTheme = isDarkTheme,
                onToggleDarkTheme = onToggleDarkTheme,
                onOpenOnboarding = { showOnboardingDialog = true },
                onOpenMyClass = { navigateToModule(1, "classes") },
                onOpenDocumentVault = { showDocumentVault = true },
                onOpenContentStudio = { showContentStudio = true },
                settingsTrigger = settingsTrigger,
                onMoreTabChanged = { moreActiveTab = it },
                onNavigateToModule = navigateToModule
            )
        }
    }

    val photoBitmapToEdit: Bitmap? = editingPhotoBitmap
    if (photoBitmapToEdit != null) {
        val bmp: Bitmap = photoBitmapToEdit
        TeacherPhotoEditorDialog(
            sourceBitmap = bmp,
            onPickAnotherPhoto = {
                teacherPhotoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onDeletePhoto = {
                if (teacherPhotoPath.isNotBlank()) {
                    StudentPhotoUtils.deletePhotoFile(teacherPhotoPath)
                }
                teacherPhotoPath = ""
                featureRepository.savePreference("teacher_photo_path", "")
                dataVersion++
                editingPhotoBitmap = null
            },
            onDismiss = { editingPhotoBitmap = null },
            onSave = { rotation: Float, zoom: Float, offsetX: Float, offsetY: Float ->
                val newPath = StudentPhotoUtils.saveTransformedPhoto(
                    context = context,
                    source = bmp,
                    rotationDegrees = rotation,
                    zoom = zoom,
                    offsetXFraction = offsetX,
                    offsetYFraction = offsetY,
                    filePrefix = "teacher"
                )
                if (newPath != null) {
                    if (teacherPhotoPath.isNotBlank() && teacherPhotoPath != newPath) {
                        StudentPhotoUtils.deletePhotoFile(teacherPhotoPath)
                    }
                    teacherPhotoPath = newPath
                    featureRepository.savePreference("teacher_photo_path", newPath)
                    dataVersion++
                }
                editingPhotoBitmap = null
            }
        )
    }

    if (showProfileDialog) {
        TeacherProfileInfoDialog(
            initialName = teacherName,
            initialSchool = teacherSchool,
            initialRole = teacherRole,
            onDismiss = { showProfileDialog = false },
            onSave = { newName: String, newSchool: String, newRole: String ->
                teacherName = newName
                teacherSchool = newSchool
                teacherRole = newRole
                featureRepository.savePreference("teacher_name", teacherName)
                featureRepository.savePreference("teacher_school", teacherSchool)
                featureRepository.savePreference("teacher_role", teacherRole)
                dataVersion++
                showProfileDialog = false
            }
        )
    }

    if (showOnboardingDialog) {
        MoalemYarOnboardingDialog(
            onStartWithDemo = {
                val opsRepo = LocalTeacherOpsRepository(context)
                val eduRepo = LocalEducationRepository(context)
                val toolsRepo = LocalClassToolsRepository(context)
                val todayShamsi = formatNumericPersianDate(newPersianCalendar())
                val demoId = opsRepo.loadDemoClassSample(teacherRepository, eduRepo, toolsRepo, todayShamsi)
                featureRepository.savePreference("onboarding_done", "1")
                selectClass(demoId)
                dataVersion++
                showOnboardingDialog = false
            },
            onStartEmpty = {
                featureRepository.savePreference("onboarding_done", "1")
                showOnboardingDialog = false
            },
            onDismiss = {
                featureRepository.savePreference("onboarding_done", "1")
                showOnboardingDialog = false
            }
        )
    }
}

@Composable
private fun HomeProfileStrip(
    onOpenSettings: () -> Unit
) {
    val calendar = remember { newPersianCalendar() }
    val fullPersianDate = remember { formatFullPersianDate(calendar) }
    val subtitle = "دستیار هوشمند و آفلاین آموزگار"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MoalemYarColors.ForestDeep.copy(alpha = 0.94f))
            .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.72f), RoundedCornerShape(20.dp))
            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
            .testTag("home_profile_strip"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MoalemYarColors.Emerald)
                .border(1.2.dp, MoalemYarColors.Gold, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.home),
                contentDescription = "نشان برنامه معلم‌یار",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(28.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = "معلم‌یار",
                color = MoalemYarColors.GoldLight,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(MoalemYarColors.Emerald)
                .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                .padding(horizontal = 9.dp, vertical = 5.dp)
        ) {
            Text(
                text = fullPersianDate,
                color = MoalemYarColors.GoldLight,
                fontSize = 9.8.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .testTag("home_settings_button")
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "تنظیمات برنامه",
                tint = MoalemYarColors.GoldLight,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
internal fun ActiveClassSelectorBar(
    classes: List<LocalClass>,
    activeClass: LocalClass?,
    onSelectClass: (Long) -> Unit,
    onAddClassClick: (() -> Unit)? = null,
    dropdownTestTag: String = "active_class_dropdown",
    itemTestTagPrefix: String = "class_dropdown_item",
    addButtonTestTag: String = "add_class_quick_button",
    emptyPromptTestTag: String = "empty_class_prompt",
    emptySubtitle: String = "برای نمایش آمار، اولین کلاس را اضافه کنید"
) {
    var expanded by remember { mutableStateOf(false) }
    var anchorWidthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "class_dropdown_chevron"
    )

    if (classes.isEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .shadow(4.dp, RoundedCornerShape(16.dp), ambientColor = MoalemYarColors.ForestDeep.copy(alpha = 0.25f))
                .clip(RoundedCornerShape(16.dp))
                .background(MoalemYarGradients.ivoryCard)
                .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.78f), RoundedCornerShape(16.dp))
                .then(
                    if (onAddClassClick != null) Modifier.clickable(onClick = onAddClassClick)
                    else Modifier
                )
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag(emptyPromptTestTag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(MoalemYarColors.Emerald)
                    .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.65f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.School,
                    contentDescription = null,
                    tint = MoalemYarColors.GoldLight,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "هنوز کلاسی ثبت نشده است",
                    color = MoalemYarColors.Ink,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (onAddClassClick != null) emptySubtitle else "برای ثبت کلاس، وارد بخش «کلاس من» شوید",
                    color = MoalemYarColors.MutedInk,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onAddClassClick != null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MoalemYarColors.Emerald)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "ثبت کلاس",
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "ثبت کلاس",
                        color = MoalemYarColors.GoldLight,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        return
    }

    val selected = activeClass ?: classes.first()
    val selectedSubtitle = listOf(selected.grade, "\u2066${selected.schoolYear}\u2069")
        .filter { it.isNotBlank() }
        .joinToString(" • ")
        .toPersianDigits()

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .onSizeChanged { anchorWidthPx = it.width }
                .shadow(4.dp, RoundedCornerShape(16.dp), ambientColor = MoalemYarColors.ForestDeep.copy(alpha = 0.25f))
                .clip(RoundedCornerShape(16.dp))
                .background(MoalemYarGradients.ivoryCard)
                .border(
                    width = if (expanded) 1.4.dp else 1.dp,
                    color = if (expanded) MoalemYarColors.Emerald else MoalemYarColors.Gold.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(16.dp)
                )
                .clickable { expanded = !expanded }
                .padding(horizontal = 12.dp, vertical = 9.dp)
                .testTag(dropdownTestTag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(MoalemYarColors.Emerald)
                    .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.65f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.School,
                    contentDescription = null,
                    tint = MoalemYarColors.GoldLight,
                    modifier = Modifier.size(19.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = "کلاس فعال: ${selected.title}",
                    color = MoalemYarColors.Ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (selectedSubtitle.isNotBlank()) {
                    Text(
                        text = selectedSubtitle,
                        color = MoalemYarColors.MutedInk,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (classes.size > 1) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MoalemYarColors.Cream)
                        .border(0.7.dp, MoalemYarColors.Emerald.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${classes.size.toPersianDigits()} کلاس",
                        color = MoalemYarColors.Emerald,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MoalemYarColors.Emerald.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "بستن فهرست کلاس‌ها" else "انتخاب کلاس",
                    tint = MoalemYarColors.Emerald,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(chevronRotation)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = MoalemYarColors.ForestDeep,
            modifier = Modifier
                .then(
                    if (anchorWidthPx > 0) Modifier.width(with(density) { anchorWidthPx.toDp() })
                    else Modifier.fillMaxWidth(0.9f)
                )
                .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
        ) {
            classes.forEach { classItem ->
                val isSelected = classItem.id == selected.id
                val itemSubtitle = listOf(classItem.grade, "\u2066${classItem.schoolYear}\u2069")
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                    .toPersianDigits()

                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onSelectClass(classItem.id)
                    },
                    modifier = Modifier
                        .background(
                            if (isSelected) MoalemYarColors.Emerald.copy(alpha = 0.55f)
                            else Color.Transparent
                        )
                        .testTag("${itemTestTagPrefix}_${classItem.id}"),
                    leadingIcon = {
                        Icon(
                            imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.School,
                            contentDescription = if (isSelected) "کلاس انتخاب‌شده" else null,
                            tint = if (isSelected) MoalemYarColors.GoldLight else MoalemYarColors.TurquoiseLight,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = classItem.title,
                                color = if (isSelected) MoalemYarColors.GoldLight else MoalemYarColors.OnDark,
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (itemSubtitle.isNotBlank()) {
                                Text(
                                    text = itemSubtitle,
                                    color = MoalemYarColors.Ivory.copy(alpha = 0.72f),
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                )
            }

            if (onAddClassClick != null) {
                HorizontalDivider(
                    color = MoalemYarColors.Gold.copy(alpha = 0.25f),
                    thickness = 0.7.dp,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                DropdownMenuItem(
                    onClick = {
                        expanded = false
                        onAddClassClick()
                    },
                    modifier = Modifier.testTag(addButtonTestTag),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "افزودن کلاس جدید",
                            tint = MoalemYarColors.GoldLight,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    text = {
                        Text(
                            text = "ثبت کلاس جدید",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                )
            }
        }
    }
}



@Composable
private fun DailyOverview(
    activeClass: LocalClass?,
    dataVersion: Int,
    onNavigate: (Int, String?) -> Unit
) {
    val context = LocalContext.current
    val teacherRepository = remember { LocalTeacherRepository(context) }
    val featureRepository = remember { LocalFeatureRepository(context) }
    val calendar = remember { newPersianCalendar() }
    val today = remember { formatNumericPersianDate(calendar) }

    val stats = remember(activeClass?.id, dataVersion) {
        if (activeClass == null) {
            listOf(
                HomeStat("دانش‌آموز", "۰", "بدون کلاس", R.drawable.students, 1, "classes", "stat_students"),
                HomeStat("حاضر امروز", "۰", "بدون کلاس", R.drawable.attendance, 1, "attendance", "stat_attendance"),
                HomeStat("تکالیف", "۰", "بدون کلاس", R.drawable.assignments, 2, "assignments", "stat_assignments"),
                HomeStat("ارزشیابی", "۰", "بدون کلاس", R.drawable.evaluation, 2, "evaluations", "stat_evaluations")
            )
        } else {
            val studentCount = teacherRepository.getStudents(activeClass.id).size
            val (present, absent) = teacherRepository.getAttendanceCounts(activeClass.id, today)
            val assignmentTotal = featureRepository.countForClass("assignments", activeClass.id)
            val openAssignments = featureRepository.countForClass("assignments", activeClass.id, "status = 'open'")
            val evaluationCount = featureRepository.countForClass("evaluations", activeClass.id)

            listOf(
                HomeStat(
                    "دانش‌آموز",
                    studentCount.toPersianDigits(),
                    activeClass.grade.ifBlank { "در این کلاس" }.toPersianDigits(),
                    R.drawable.students,
                    1,
                    "students",
                    "stat_students"
                ),
                HomeStat(
                    "حاضر امروز",
                    present.toPersianDigits(),
                    "${absent.toPersianDigits()} غایب",
                    R.drawable.attendance,
                    1,
                    "attendance",
                    "stat_attendance"
                ),
                HomeStat(
                    "تکالیف",
                    assignmentTotal.toPersianDigits(),
                    if (openAssignments > 0) "${openAssignments.toPersianDigits()} باز" else "ثبت‌شده",
                    R.drawable.assignments,
                    2,
                    "assignments",
                    "stat_assignments"
                ),
                HomeStat(
                    "ارزشیابی",
                    evaluationCount.toPersianDigits(),
                    "ثبت‌شده",
                    R.drawable.evaluation,
                    2,
                    "evaluations",
                    "stat_evaluations"
                )
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CompactSectionHeading(
            title = "خلاصه وضعیت امروز",
            icon = Icons.Default.Assessment,
            badgeText = activeClass?.title
        )
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            if (maxWidth >= 310.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    stats.forEach { stat ->
                        CompactStatCard(
                            stat = stat,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(stat.targetMenu, stat.targetModuleTable) }
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    stats.chunked(2).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            row.forEach { stat ->
                                CompactStatCard(
                                    stat = stat,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onNavigate(stat.targetMenu, stat.targetModuleTable) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactStatCard(
    stat: HomeStat,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .height(94.dp)
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = MoalemYarColors.Gold.copy(alpha = 0.18f),
                spotColor = MoalemYarColors.ForestDeep.copy(alpha = 0.25f)
            )
            .clip(RoundedCornerShape(18.dp))
            .background(MoalemYarGradients.ivoryCard)
            .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 7.dp)
            .testTag(stat.testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        EmeraldIconBadge(modifier = Modifier.size(28.dp)) {
            Image(
                painter = painterResource(stat.iconRes),
                contentDescription = stat.title,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = stat.value,
            color = MoalemYarColors.ForestDeep,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Text(
            text = stat.title,
            color = MoalemYarColors.Ink,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = stat.detail,
            color = MoalemYarColors.MutedInk,
            fontSize = 8.5.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickActionsSection(onNavigate: (Int, String?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CompactSectionHeading("دسترسی سریع آموزشی", Icons.Default.Class)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            homeActions.chunked(4).forEach { rowActions ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowActions.forEach { action ->
                        QuickActionTile(
                            action = action,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(action.targetMenu, action.targetModuleTable) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    action: HomeAction,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .height(78.dp)
            .shadow(
                elevation = 5.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = MoalemYarColors.Gold.copy(alpha = 0.16f)
            )
            .clip(RoundedCornerShape(18.dp))
            .background(MoalemYarGradients.ivoryCard)
            .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.80f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 7.dp)
            .testTag(action.testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        EmeraldIconBadge(modifier = Modifier.size(34.dp)) {
            Image(
                painter = painterResource(action.iconRes),
                contentDescription = action.title,
                modifier = Modifier.size(23.dp)
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = action.title,
            color = MoalemYarColors.ForestDeep,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DocumentVaultEntryCard(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = MoalemYarColors.ForestDeep.copy(alpha = 0.35f)
            )
            .clip(RoundedCornerShape(18.dp))
            .background(MoalemYarGradients.darkSurface)
            .border(1.1.dp, MoalemYarColors.Gold.copy(alpha = 0.72f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("home_document_vault_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MoalemYarColors.Emerald)
                .border(1.dp, MoalemYarColors.Gold, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = "گاوصندوق اسناد",
                tint = MoalemYarColors.GoldLight,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = "گاوصندوق اسناد محرمانه",
                color = MoalemYarColors.GoldLight,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "قفل مستقل • رمزنگاری AES-256-GCM • کاملاً آفلاین",
                color = MoalemYarColors.Ivory.copy(alpha = 0.82f),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(MoalemYarColors.Gold)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = "ورود امن",
                color = MoalemYarColors.ForestDeep,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun TodayHubSection(
    activeClass: LocalClass?,
    dataVersion: Int,
    onNavigate: (Int, String?) -> Unit
) {
    val context = LocalContext.current
    val teacherRepo = remember { LocalTeacherRepository(context) }
    val featureRepo = remember { LocalFeatureRepository(context) }
    val calendarRepo = remember { CalendarRepository(context) }
    val weekday = remember { newPersianCalendar().get(Calendar.DAY_OF_WEEK) % 7 + 1 }

    val calendarSummary = remember(activeClass?.id, dataVersion) {
        calendarRepo.getHomeSummary(activeClass?.id)
    }

    val lessons = remember(activeClass?.id, weekday, dataVersion) {
        activeClass?.let { teacherRepo.getWeeklyLessons(it.id, weekday) }.orEmpty()
    }

    val pendingAssignments = remember(activeClass?.id, dataVersion) {
        activeClass?.let { featureRepo.countForClass("assignments", it.id, "status = 'open'") } ?: 0
    }
    val incompleteProfiles = remember(activeClass?.id, dataVersion) {
        activeClass?.let { teacherRepo.getIncompleteProfileCount(it.id) } ?: 0
    }
    val pendingTasks = remember(dataVersion) {
        featureRepo.count("teacher_tasks", "completed = 0")
    }
    val pendingReminders = remember(dataVersion) {
        featureRepo.count("reminders", "completed = 0")
    }
    val totalPending = pendingAssignments + incompleteProfiles + pendingTasks + pendingReminders

    var selectedTab by remember { mutableIntStateOf(0) }

    EmeraldGoldSection(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MoalemYarColors.ForestDeep.copy(alpha = 0.62f))
                    .clickable { onNavigate(5, "daily") }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("home_calendar_summary_strip"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = calendarSummary.todayFullLabel,
                        color = MoalemYarColors.GoldLight,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "${calendarSummary.todayEventsCount.toPersianDigits()} برنامه امروز • ${calendarSummary.upcomingDeadlinesCount.toPersianDigits()} سررسید پیش رو",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                        fontSize = 10.sp
                    )
                }
                if (calendarSummary.overdueCount > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFC62828))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${calendarSummary.overdueCount.toPersianDigits()} عقب‌افتاده",
                            color = Color.White,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            calendarSummary.nextImportantEntry?.let { nextEntry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MoalemYarColors.Emerald.copy(alpha = 0.55f))
                        .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .clickable {
                            onNavigate(
                                nextEntry.sourceModule.targetMenuIndex,
                                nextEntry.sourceModule.targetModuleTable ?: "daily"
                            )
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("home_next_calendar_entry"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "برنامه مهم بعدی: ${nextEntry.title}",
                            color = MoalemYarColors.GoldLight,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = buildList {
                            add(nextEntry.dateShamsi.toPersianDigits())
                            if (nextEntry.startTime.isNotBlank()) add("ساعت ${nextEntry.startTime.toPersianDigits()}")
                            add(nextEntry.category)
                        }.joinToString(" • ")
                        Text(
                            text = meta,
                            color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HomeCalQuickPill("+ رویداد", Icons.Default.Event, "home_cal_add_event") { onNavigate(5, "add_event") }
                HomeCalQuickPill("+ کار", Icons.Default.Add, "home_cal_add_task") { onNavigate(5, "add_task") }
                HomeCalQuickPill("+ یادآور", Icons.Default.Alarm, "home_cal_add_rem") { onNavigate(5, "add_reminder") }
                HomeCalQuickPill("هفتگی", Icons.Default.CalendarMonth, "home_cal_weekly") { onNavigate(5, "weekly") }
                HomeCalQuickPill("ماهانه", Icons.Default.CalendarMonth, "home_cal_monthly") { onNavigate(5, "monthly") }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MoalemYarColors.ForestDeep.copy(alpha = 0.72f))
                    .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HubTabButton(
                    title = "برنامه امروز",
                    icon = Icons.Default.CalendarMonth,
                    selected = selectedTab == 0,
                    badgeCount = lessons.size,
                    modifier = Modifier.weight(1f).testTag("hub_tab_schedule"),
                    onClick = { selectedTab = 0 }
                )
                HubTabButton(
                    title = "نیازمند رسیدگی",
                    icon = Icons.Default.PendingActions,
                    selected = selectedTab == 1,
                    badgeCount = totalPending,
                    modifier = Modifier.weight(1f).testTag("hub_tab_attention"),
                    onClick = { selectedTab = 1 }
                )
            }

            AnimatedContent(
                targetState = Triple(selectedTab, activeClass?.id, dataVersion),
                transitionSpec = {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(150))
                },
                label = "today_hub_content"
            ) { (tab, _, _) ->
                if (tab == 0) {
                    if (lessons.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = activeClass?.let { "برای امروز در ${it.title} برنامه‌ای ثبت نشده است." }
                                    ?: "ابتدا یک کلاس ثبت کنید تا برنامه امروز نمایش داده شود.",
                                color = MoalemYarColors.Ivory,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            lessons.take(4).forEach { lesson ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MoalemYarColors.ForestDeep.copy(alpha = 0.55f))
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(MoalemYarColors.Emerald)
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = lesson.startTime.ifBlank { "زنگ ${lesson.period}" }.toPersianDigits(),
                                            color = MoalemYarColors.GoldLight,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp
                                        )
                                    }
                                    Text(
                                        text = lesson.subject,
                                        color = MoalemYarColors.OnDark,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else {
                    if (totalPending == 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = activeClass?.let { "در ${it.title} مورد بازی برای رسیدگی وجود ندارد." }
                                    ?: "همه موارد رسیدگی شده‌اند؛ مورد بازی وجود ندارد.",
                                color = MoalemYarColors.Ivory,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            if (pendingAssignments > 0 && activeClass != null) {
                                AttentionRow(R.drawable.assignments, "${pendingAssignments.toPersianDigits()} تکلیف باز", "در کلاس ${activeClass.title}") {
                                    onNavigate(2, "assignments")
                                }
                            }
                            if (incompleteProfiles > 0 && activeClass != null) {
                                AttentionRow(R.drawable.students, "${incompleteProfiles.toPersianDigits()} پرونده ناقص", "اطلاعات ولی در ${activeClass.title}") {
                                    onNavigate(1, "students")
                                }
                            }
                            if (pendingTasks > 0) {
                                AttentionRow(R.drawable.profile, "${pendingTasks.toPersianDigits()} کار روزانه باز", "فهرست کارهای شخصی معلم") {
                                    onNavigate(3, "teacher_tasks")
                                }
                            }
                            if (pendingReminders > 0) {
                                AttentionRow(R.drawable.notifications, "${pendingReminders.toPersianDigits()} یادآور فعال", "یادآورهای پیش‌رو") {
                                    onNavigate(5, "reminders")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubTabButton(
    title: String,
    icon: ImageVector,
    selected: Boolean,
    badgeCount: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) MoalemYarColors.Emerald else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.78f),
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = title,
            color = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.85f),
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
        if (badgeCount > 0) {
            Spacer(Modifier.width(5.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MoalemYarColors.Gold)
                    .padding(horizontal = 5.dp, vertical = 1.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeCount.toPersianDigits(),
                    color = MoalemYarColors.ForestDeep,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun HomeCalQuickPill(
    label: String,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(MoalemYarColors.ForestDeep.copy(alpha = 0.72f))
            .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.52f), RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(14.dp))
        Text(label, color = MoalemYarColors.GoldLight, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun AttentionRow(iconRes: Int, title: String, detail: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MoalemYarColors.ForestDeep.copy(alpha = 0.50f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Image(painter = painterResource(iconRes), contentDescription = null, modifier = Modifier.size(26.dp))
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(title, color = MoalemYarColors.OnDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(detail, color = MoalemYarColors.Ivory.copy(alpha = 0.85f), fontSize = 10.5.sp)
        }
    }
}

@Composable
private fun FooterMotto() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.WorkspacePremium,
            contentDescription = null,
            tint = MoalemYarColors.Gold,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.size(6.dp))
        Text(
            text = "معلم خوب، آینده را می‌سازد",
            color = MoalemYarColors.Ivory.copy(alpha = 0.9f),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun CompactSectionHeading(
    title: String,
    icon: ImageVector,
    badgeText: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MoalemYarColors.Emerald)
                    .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MoalemYarColors.GoldLight,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = title,
                color = MoalemYarColors.GoldLight,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp
            )
        }
        if (!badgeText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MoalemYarColors.ForestDeep.copy(alpha = 0.82f))
                    .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badgeText,
                    color = MoalemYarColors.GoldLight,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun StudioContentStudioEntryCard(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(18.dp),
                ambientColor = MoalemYarColors.ForestDeep.copy(alpha = 0.35f)
            )
            .clip(RoundedCornerShape(18.dp))
            .background(MoalemYarGradients.darkSurface)
            .border(1.1.dp, MoalemYarColors.Gold.copy(alpha = 0.72f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("home_content_studio_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MoalemYarColors.Gold)
                .border(1.dp, MoalemYarColors.GoldLight, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = "استودیو تولید محتوا",
                tint = MoalemYarColors.ForestDeep,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = "استودیو تولید محتوای آموزشی",
                color = MoalemYarColors.GoldLight,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "طراحی کاربرگ، آزمون، ریاضی، فلش‌کارت و پوسترهای درسی با خروجی PDF حرفه‌ای",
                color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
