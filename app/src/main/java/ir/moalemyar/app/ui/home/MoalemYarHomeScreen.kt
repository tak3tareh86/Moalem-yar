package ir.moalemyar.app.ui.home

import android.icu.util.Calendar
import android.icu.util.ULocale
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.R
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
import ir.moalemyar.app.ui.theme.toPersianDigits

private fun newPersianCalendar(): Calendar =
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

    var selectedMenu by remember { mutableIntStateOf(0) }
    var requestedModuleTable by remember { mutableStateOf<String?>(null) }
    var settingsTrigger by remember { mutableIntStateOf(0) }
    var dataVersion by remember { mutableIntStateOf(0) }
    var savedClassId by remember {
        mutableStateOf(featureRepository.getPreference("selected_class_id").toLongOrNull())
    }
    var teacherName by remember {
        mutableStateOf(featureRepository.getPreference("teacher_name"))
    }
    var teacherSchool by remember {
        mutableStateOf(featureRepository.getPreference("teacher_school"))
    }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showOnboardingDialog by remember {
        mutableStateOf(
            featureRepository.getPreference("onboarding_done") != "1" &&
                teacherRepository.getClasses().isEmpty()
        )
    }

    val classes = remember(dataVersion) { teacherRepository.getClasses() }
    val activeClass = classes.firstOrNull { it.id == savedClassId } ?: classes.firstOrNull()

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
                        menuIndex = selectedMenu,
                        activeClass = activeClass,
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
                        R.drawable.notifications to "یادآورها"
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
                        teacherName = teacherName,
                        teacherSchool = teacherSchool,
                        activeClass = activeClass,
                        classCount = classes.size,
                        onEditProfile = { showProfileDialog = true },
                        onOpenSettings = openSettingsScreen
                    )
                }
                item { HomeBanner() }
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
                item { TodayHubSection(activeClass = activeClass, dataVersion = dataVersion) }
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
                settingsTrigger = settingsTrigger
            )
        }
    }

    if (showProfileDialog) {
        TeacherProfileEditDialog(
            initialName = teacherName,
            initialSchool = teacherSchool,
            onDismiss = { showProfileDialog = false },
            onSave = { newName, newSchool ->
                teacherName = newName.trim()
                teacherSchool = newSchool.trim()
                featureRepository.savePreference("teacher_name", teacherName)
                featureRepository.savePreference("teacher_school", teacherSchool)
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
private fun ActiveClassSelectorBar(
    classes: List<LocalClass>,
    activeClass: LocalClass?,
    onSelectClass: (Long) -> Unit,
    onAddClassClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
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
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = if (classes.size > 1) "کلاس‌های من (${classes.size.toPersianDigits()})" else "کلاس فعال",
                    color = MoalemYarColors.GoldLight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(MoalemYarColors.ForestDeep.copy(alpha = 0.85f))
                    .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onAddClassClick)
                    .padding(horizontal = 9.dp, vertical = 5.dp)
                    .testTag("add_class_quick_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "افزودن کلاس",
                    tint = MoalemYarColors.GoldLight,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "کلاس جدید",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (classes.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MoalemYarColors.ForestDeep.copy(alpha = 0.82f))
                    .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                    .clickable(onClick = onAddClassClick)
                    .padding(horizontal = 14.dp, vertical = 11.dp)
                    .testTag("empty_class_prompt"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "هنوز کلاسی ثبت نشده است",
                        color = MoalemYarColors.GoldLight,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                    Text(
                        text = "برای نمایش آمار و برنامه کلاس، اولین کلاس خود را ثبت کنید.",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.88f),
                        fontSize = 10.5.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MoalemYarColors.Emerald)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "ثبت کلاس",
                        color = MoalemYarColors.GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 1.dp)
            ) {
                items(classes, key = { it.id }) { classItem ->
                    val isSelected = classItem.id == activeClass?.id
                    val subtitle = listOf(classItem.grade, classItem.schoolYear)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (isSelected) MoalemYarColors.Emerald
                                else MoalemYarColors.ForestDeep.copy(alpha = 0.78f)
                            )
                            .border(
                                width = if (isSelected) 1.3.dp else 0.8.dp,
                                color = if (isSelected) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onSelectClass(classItem.id) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("class_chip_${classItem.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "کلاس انتخاب‌شده",
                                tint = MoalemYarColors.GoldLight,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = classItem.title,
                                color = if (isSelected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1
                            )
                            if (subtitle.isNotBlank()) {
                                Text(
                                    text = subtitle,
                                    color = if (isSelected) MoalemYarColors.OnDark else MoalemYarColors.Ivory.copy(alpha = 0.72f),
                                    fontSize = 9.5.sp,
                                    maxLines = 1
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
private fun HomeBanner() {
    val bannerPainter = painterResource(id = R.drawable.home_banner)
    val bannerRatio = bannerPainter.intrinsicSize.let {
        if (it.width > 0f && it.height > 0f) it.width / it.height else 1.5f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(22.dp),
                ambientColor = MoalemYarColors.Gold.copy(alpha = 0.22f),
                spotColor = MoalemYarColors.ForestDeep.copy(alpha = 0.45f)
            )
            .clip(RoundedCornerShape(22.dp))
            .border(1.2.dp, MoalemYarColors.Gold.copy(alpha = 0.85f), RoundedCornerShape(22.dp))
            .testTag("home_teacher_banner")
    ) {
        Image(
            painter = bannerPainter,
            contentDescription = "بنر معرفی معلم‌یار",
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(bannerRatio),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
private fun HomeProfileStrip(
    teacherName: String,
    teacherSchool: String,
    activeClass: LocalClass?,
    classCount: Int,
    onEditProfile: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val calendar = remember { newPersianCalendar() }
    val fullPersianDate = remember { formatFullPersianDate(calendar) }

    val displayTitle = teacherName.ifBlank { "معلم گرامی، خوش آمدید" }
    val displaySubtitle = buildList {
        if (teacherSchool.isNotBlank()) add(teacherSchool)
        if (activeClass != null) {
            add(activeClass.title + if (classCount > 1) " (${classCount.toPersianDigits()} کلاس)" else "")
        }
    }.joinToString(" • ").ifBlank { "برای ثبت نام و مدرسه لمس کنید" }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(MoalemYarColors.ForestDeep.copy(alpha = 0.94f))
            .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.72f), RoundedCornerShape(20.dp))
            .clickable(onClick = onEditProfile)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("home_profile_strip"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Image(
            painter = painterResource(R.drawable.profile),
            contentDescription = "تصویر پروفایل معلم",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MoalemYarColors.Forest)
                .border(1.6.dp, MoalemYarColors.Gold, CircleShape)
                .padding(2.dp)
                .clip(CircleShape)
        )

        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = displayTitle,
                    color = MoalemYarColors.GoldLight,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "ویرایش مشخصات معلم",
                    tint = MoalemYarColors.Gold.copy(alpha = 0.78f),
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = displaySubtitle,
                color = MoalemYarColors.OnDark.copy(alpha = 0.85f),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(MoalemYarColors.Emerald)
                .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = fullPersianDate,
                color = MoalemYarColors.GoldLight,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MoalemYarColors.Forest)
                .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
                .testTag("home_settings_button")
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "تنظیمات برنامه",
                tint = MoalemYarColors.GoldLight,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun TeacherProfileEditDialog(
    initialName: String,
    initialSchool: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var school by remember { mutableStateOf(initialSchool) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Text(
                text = "مشخصات معلم",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام و نام خانوادگی معلم") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MoalemYarColors.Gold,
                        unfocusedBorderColor = MoalemYarColors.Gold.copy(alpha = 0.5f),
                        focusedTextColor = MoalemYarColors.IvoryLight,
                        unfocusedTextColor = MoalemYarColors.IvoryLight,
                        focusedLabelColor = MoalemYarColors.GoldLight,
                        unfocusedLabelColor = MoalemYarColors.Ivory
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("teacher_name_input")
                )
                OutlinedTextField(
                    value = school,
                    onValueChange = { school = it },
                    label = { Text("نام مدرسه یا پایه (اختیاری)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MoalemYarColors.Gold,
                        unfocusedBorderColor = MoalemYarColors.Gold.copy(alpha = 0.5f),
                        focusedTextColor = MoalemYarColors.IvoryLight,
                        unfocusedTextColor = MoalemYarColors.IvoryLight,
                        focusedLabelColor = MoalemYarColors.GoldLight,
                        unfocusedLabelColor = MoalemYarColors.Ivory
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("teacher_school_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, school) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Emerald,
                    contentColor = MoalemYarColors.GoldLight
                ),
                modifier = Modifier.testTag("save_teacher_profile_button")
            ) {
                Text("ذخیره", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
private fun MenuFloatingHeader(
    menuIndex: Int,
    activeClass: LocalClass?,
    onOpenSettings: () -> Unit
) {
    val header = when (menuIndex) {
        1 -> Triple("کلاس من", activeClass?.title?.let { "کلاس فعال: $it" } ?: "مدیریت کلاس و پرونده دانش‌آموزان", R.drawable.students)
        2 -> Triple("آموزش و یادگیری", activeClass?.title?.let { "برنامه‌ریزی و سنجش برای $it" } ?: "برنامه‌ریزی، تدریس و سنجش آموزشی", R.drawable.lesson_plan)
        3 -> Triple("جعبه‌ابزار معلم", activeClass?.title?.let { "ابزارهای کلاسی • $it" } ?: "ابزارهای کاربردی و محاسبات روزانه", R.drawable.guide)
        4 -> Triple("بیشتر و تنظیمات", activeClass?.title?.let { "گزارش‌ها و تنظیمات • $it" } ?: "ارتباطات، گزارش‌ها، جستجو و تنظیمات", R.drawable.reports)
        5 -> Triple("یادآورها", "مدیریت یادآوری‌ها و برنامه‌های معلم", R.drawable.notifications)
        else -> Triple("معلم‌یار", "همراه هوشمند معلمان ابتدایی", R.drawable.home)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(9.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(MoalemYarColors.ForestDeep)
            .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.72f), RoundedCornerShape(22.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Image(
            painter = painterResource(header.third),
            contentDescription = null,
            modifier = Modifier.size(40.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                header.first,
                color = MoalemYarColors.GoldLight,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                header.second,
                color = MoalemYarColors.Ivory,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MoalemYarColors.Forest)
                .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                .testTag("header_settings_button")
        ) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "تنظیمات برنامه",
                tint = MoalemYarColors.GoldLight,
                modifier = Modifier.size(20.dp)
            )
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
private fun TodayHubSection(activeClass: LocalClass?, dataVersion: Int) {
    val context = LocalContext.current
    val teacherRepo = remember { LocalTeacherRepository(context) }
    val featureRepo = remember { LocalFeatureRepository(context) }
    val weekday = remember { newPersianCalendar().get(Calendar.DAY_OF_WEEK) % 7 + 1 }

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
                                AttentionRow(R.drawable.assignments, "${pendingAssignments.toPersianDigits()} تکلیف باز", "در کلاس ${activeClass.title}")
                            }
                            if (incompleteProfiles > 0 && activeClass != null) {
                                AttentionRow(R.drawable.students, "${incompleteProfiles.toPersianDigits()} پرونده ناقص", "اطلاعات ولی در ${activeClass.title}")
                            }
                            if (pendingTasks > 0) {
                                AttentionRow(R.drawable.profile, "${pendingTasks.toPersianDigits()} کار روزانه باز", "فهرست کارهای شخصی معلم")
                            }
                            if (pendingReminders > 0) {
                                AttentionRow(R.drawable.notifications, "${pendingReminders.toPersianDigits()} یادآور فعال", "یادآورهای پیش‌رو")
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
private fun AttentionRow(iconRes: Int, title: String, detail: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MoalemYarColors.ForestDeep.copy(alpha = 0.50f))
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
