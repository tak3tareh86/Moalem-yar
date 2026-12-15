package ir.moalemyar.app.ui.home

import android.icu.util.Calendar
import android.icu.util.ULocale
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarViewWeek
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import ir.moalemyar.app.data.local.LocalFeatureRepository
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.data.local.LocalTeacherOpsRepository
import ir.moalemyar.app.data.local.LocalTeacherRepository
import ir.moalemyar.app.ui.components.EmeraldIconBadge
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.formatFullPersianDate
import ir.moalemyar.app.ui.theme.formatNumericPersianDate
import ir.moalemyar.app.ui.theme.parseNumericPersianDate
import ir.moalemyar.app.ui.theme.shiftNumericPersianDate
import ir.moalemyar.app.ui.theme.toPersianDigits

private fun newMyClassCalendar(): Calendar =
    Calendar.getInstance(ULocale("fa_IR@calendar=persian"))

@Composable
fun MyClassScreen(
    selectedClassId: Long?,
    onSelectClass: (Long) -> Unit,
    dataVersion: Int,
    onDataChanged: () -> Unit,
    requestedModuleTable: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val teacherRepo = remember { LocalTeacherRepository(context) }
    val toolsRepo = remember { LocalClassToolsRepository(context) }
    val opsRepo = remember { LocalTeacherOpsRepository(context) }
    val featureRepo = remember { LocalFeatureRepository(context) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var groupsScheduleSubTab by remember { mutableIntStateOf(0) }
    var selectedWeekday by remember {
        mutableIntStateOf((newMyClassCalendar().get(Calendar.DAY_OF_WEEK) % 7 + 1).coerceIn(1, 6))
    }
    var localRefresh by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    val todayAscii = remember { formatNumericPersianDate(newMyClassCalendar()) }
    var activeAttendanceDateAscii by remember { mutableStateOf(todayAscii) }
    var isSpeedAttendanceMode by remember { mutableStateOf(false) }
    var attendanceFilter by remember { mutableStateOf("all") }
    var speedStudentIndex by remember { mutableIntStateOf(0) }
    var speedCompleted by remember { mutableStateOf(false) }
    var showDateJumpDialog by remember { mutableStateOf(false) }
    var showClearAttendanceDialog by remember { mutableStateOf(false) }
    var showShareReportDialog by remember { mutableStateOf(false) }
    var noteDialogStudent by remember { mutableStateOf<LocalStudent?>(null) }

    var showClassDialog by remember { mutableStateOf(false) }
    var editingClass by remember { mutableStateOf<LocalClass?>(null) }
    var deletingClass by remember { mutableStateOf<LocalClass?>(null) }
    var subjectsManagerClass by remember { mutableStateOf<LocalClass?>(null) }
    var showAddStudentDialog by remember { mutableStateOf(false) }
    var showBulkImportDialog by remember { mutableStateOf(false) }
    var showRandomPickerDialog by remember { mutableStateOf(false) }
    var starDialogStudent by remember { mutableStateOf<LocalStudent?>(null) }
    var detailStudent by remember { mutableStateOf<LocalStudent?>(null) }
    var dossierTermTitle by remember { mutableStateOf("نوبت اول") }
    var showManualGroupDialog by remember { mutableStateOf(false) }
    var showRandomGroupingDialog by remember { mutableStateOf(false) }
    var showAddLessonDialog by remember { mutableStateOf(false) }
    var pendingSeatTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    LaunchedEffect(requestedModuleTable) {
        when (requestedModuleTable) {
            "students" -> selectedTab = 0
            "attendance" -> selectedTab = 1
            "groups", "class_groups" -> {
                selectedTab = 2
                groupsScheduleSubTab = 0
            }
            "weekly_lessons" -> {
                selectedTab = 2
                groupsScheduleSubTab = 1
            }
            "classes" -> selectedTab = 3
        }
    }

    val classes = remember(dataVersion, localRefresh) { teacherRepo.getClasses() }
    val activeClass = classes.firstOrNull { it.id == selectedClassId } ?: classes.firstOrNull()
    val students = remember(activeClass?.id, dataVersion, localRefresh) {
        activeClass?.let { teacherRepo.getStudents(it.id) }.orEmpty()
    }
    val todayAttendance = remember(activeClass?.id, todayAscii, dataVersion, localRefresh) {
        activeClass?.let { teacherRepo.getAttendanceForDate(it.id, todayAscii) }.orEmpty()
    }
    val selectedDateRecords = remember(
        activeClass?.id,
        activeAttendanceDateAscii,
        dataVersion,
        localRefresh
    ) {
        activeClass?.let { teacherRepo.getAttendanceRecordsForDate(it.id, activeAttendanceDateAscii) }.orEmpty()
    }
    val absenceOrLateCounts = remember(activeClass?.id, dataVersion, localRefresh) {
        activeClass?.let { teacherRepo.getStudentAbsenceOrLateCounts(it.id) }.orEmpty()
    }
    val classGroups = remember(activeClass?.id, dataVersion, localRefresh) {
        activeClass?.let { toolsRepo.getClassGroups(it.id) }.orEmpty()
    }
    val studentGroupMap = remember(activeClass?.id, dataVersion, localRefresh) {
        activeClass?.let { toolsRepo.getStudentGroupMap(it.id) }.orEmpty()
    }
    val studentStarCounts = remember(activeClass?.id, dataVersion, localRefresh) {
        activeClass?.let { toolsRepo.getClassStarCounts(it.id) }.orEmpty()
    }
    val weeklyLessons = remember(activeClass?.id, dataVersion, localRefresh) {
        activeClass?.let { toolsRepo.getAllWeeklyLessons(it.id) }.orEmpty()
    }
    val classSeats = remember(activeClass?.id, dataVersion, localRefresh) {
        activeClass?.let { toolsRepo.getClassSeating(it.id) }.orEmpty()
    }
    val classSubjects = remember(activeClass?.id, dataVersion, localRefresh) {
        activeClass?.let { teacherRepo.getClassSubjects(it.id, it.grade) }.orEmpty()
    }
    val teacherName = remember(dataVersion, localRefresh) { featureRepo.getPreference("teacher_name") }
    val teacherSchool = remember(dataVersion, localRefresh) { featureRepo.getPreference("teacher_school") }
    val incompleteProfiles = remember(activeClass?.id, dataVersion, localRefresh) {
        activeClass?.let { teacherRepo.getIncompleteProfileCount(it.id) } ?: 0
    }
    val classStudentCounts = remember(classes, dataVersion, localRefresh) {
        classes.associate { it.id to teacherRepo.getStudents(it.id).size }
    }

    val todayPresent = todayAttendance.values.count { it == "present" }
    val todayAbsentOrLate = todayAttendance.values.count { it == "absent" || it == "late" }

    val filteredStudents = remember(students, searchQuery) {
        val query = searchQuery.trim()
        if (query.isBlank()) students
        else students.filter { student ->
            "${student.firstName} ${student.lastName}".contains(query, ignoreCase = true) ||
                student.parentName.contains(query, ignoreCase = true) ||
                student.parentPhone.contains(query, ignoreCase = true)
        }
    }

    val triggerRefresh: () -> Unit = {
        localRefresh++
        onDataChanged()
    }

    LazyColumn(
        modifier = modifier.background(MoalemYarGradients.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MyClassSwitcherStrip(
                classes = classes,
                activeClass = activeClass,
                onSelectClass = { cls ->
                    onSelectClass(cls.id)
                    feedbackMessage = null
                },
                onAddClassClick = {
                    editingClass = null
                    showClassDialog = true
                }
            )
        }

        item {
            MyClassKpiStrip(
                hasClass = activeClass != null,
                studentCount = students.size,
                presentCount = todayPresent,
                absentOrLateCount = todayAbsentOrLate,
                incompleteCount = incompleteProfiles,
                onNavigateTab = { selectedTab = it }
            )
        }

        item {
            MyClassTabBar(
                selectedTab = selectedTab,
                studentCount = students.size,
                classCount = classes.size,
                onSelectTab = {
                    selectedTab = it
                    feedbackMessage = null
                }
            )
        }

        if (!feedbackMessage.isNullOrBlank()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MoalemYarColors.Emerald)
                        .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = feedbackMessage.orEmpty(),
                        color = MoalemYarColors.OnDark,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                studentsTabItems(
                    activeClass = activeClass,
                    students = filteredStudents,
                    totalStudentCount = students.size,
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    todayAttendance = todayAttendance,
                    studentGroupMap = studentGroupMap,
                    studentStarCounts = studentStarCounts,
                    onAddClassClick = {
                        editingClass = null
                        showClassDialog = true
                    },
                    onAddStudentClick = { showAddStudentDialog = true },
                    onBulkImportClick = { showBulkImportDialog = true },
                    onRandomPickerClick = { showRandomPickerDialog = true },
                    onAwardStarClick = { starDialogStudent = it },
                    onStudentClick = { detailStudent = it }
                )
            }

            1 -> {
                modernAttendanceTabItems(
                    activeClass = activeClass,
                    students = students,
                    activeDateAscii = activeAttendanceDateAscii,
                    todayAscii = todayAscii,
                    recordsMap = selectedDateRecords,
                    absenceOrLateCounts = absenceOrLateCounts,
                    isSpeedMode = isSpeedAttendanceMode,
                    statusFilter = attendanceFilter,
                    speedStudentIndex = speedStudentIndex,
                    speedCompleted = speedCompleted,
                    onShiftDate = { delta ->
                        activeAttendanceDateAscii = shiftNumericPersianDate(activeAttendanceDateAscii, delta)
                        speedStudentIndex = 0
                        speedCompleted = false
                    },
                    onJumpToday = {
                        activeAttendanceDateAscii = todayAscii
                        speedStudentIndex = 0
                        speedCompleted = false
                    },
                    onOpenDatePicker = { showDateJumpDialog = true },
                    onSelectMode = { speed ->
                        isSpeedAttendanceMode = speed
                        if (speed) {
                            val firstUnmarked = students.indexOfFirst { it.id !in selectedDateRecords }
                            speedStudentIndex = if (firstUnmarked >= 0) firstUnmarked else 0
                            speedCompleted = students.isNotEmpty() && selectedDateRecords.size >= students.size
                        }
                    },
                    onSelectFilter = { attendanceFilter = it },
                    onMarkAllOrRemainingPresent = {
                        activeClass?.let { cls ->
                            if (selectedDateRecords.size in 1 until students.size) {
                                val count = teacherRepo.markRemainingPresent(cls.id, activeAttendanceDateAscii)
                                feedbackMessage = "بقیه دانش‌آموزان (${count.toPersianDigits()} نفر) حاضر ثبت شدند."
                            } else {
                                teacherRepo.markAllPresent(cls.id, activeAttendanceDateAscii)
                                feedbackMessage = "حضور همه ${students.size.toPersianDigits()} دانش‌آموز ثبت شد."
                            }
                            triggerRefresh()
                        }
                    },
                    onRequestClearDay = { showClearAttendanceDialog = true },
                    onOpenShareReport = { showShareReportDialog = true },
                    onSetStudentStatus = { student, status, note ->
                        activeClass?.let { cls ->
                            teacherRepo.saveAttendance(
                                studentId = student.id,
                                classId = cls.id,
                                shamsiDate = activeAttendanceDateAscii,
                                status = status,
                                note = note
                            )
                            triggerRefresh()
                        }
                    },
                    onOpenStudentNote = { student -> noteDialogStudent = student },
                    onSpeedIndexChange = { speedStudentIndex = it },
                    onSpeedCompletedChange = { speedCompleted = it },
                    onAddClassClick = {
                        editingClass = null
                        showClassDialog = true
                    },
                    onGoStudentsTab = { selectedTab = 0 }
                )
            }

            2 -> {
                groupsAndScheduleTabItems(
                    activeClass = activeClass,
                    students = students,
                    groups = classGroups,
                    weeklyLessons = weeklyLessons,
                    seats = classSeats,
                    subTab = groupsScheduleSubTab,
                    selectedWeekday = selectedWeekday,
                    onSelectSubTab = { groupsScheduleSubTab = it },
                    onSelectWeekday = { selectedWeekday = it },
                    onAddClassClick = {
                        editingClass = null
                        showClassDialog = true
                    },
                    onGoStudentsTab = { selectedTab = 0 },
                    onOpenManualGroup = { showManualGroupDialog = true },
                    onOpenRandomGrouping = { showRandomGroupingDialog = true },
                    onDeleteGroup = { group ->
                        toolsRepo.deleteClassGroup(group.id)
                        triggerRefresh()
                        feedbackMessage = "گروه «${group.title}» حذف شد."
                    },
                    onOpenAddLesson = { showAddLessonDialog = true },
                    onDeleteLesson = { lesson ->
                        toolsRepo.deleteWeeklyLesson(lesson.id)
                        triggerRefresh()
                        feedbackMessage = "زنگ «${lesson.subject}» حذف شد."
                    },
                    onRandomizeSeating = {
                        activeClass?.let { cls ->
                            toolsRepo.randomizeSeating(cls.id, students)
                            triggerRefresh()
                            feedbackMessage = "چیدمان صندلی‌ها به‌صورت تصادفی انجام شد."
                        }
                    },
                    onRotateSeatingWeekly = {
                        activeClass?.let { cls ->
                            toolsRepo.rotateSeatingWeekly(cls.id, students)
                            triggerRefresh()
                            feedbackMessage = "چرخش هفتگی صندلی‌ها (انتقال ردیف‌های عقب به جلو) انجام شد."
                        }
                    },
                    onTapSeat = { r, c -> pendingSeatTarget = r to c }
                )
            }

            else -> {
                classesTabItems(
                    classes = classes,
                    activeClass = activeClass,
                    classStudentCounts = classStudentCounts,
                    onAddClassClick = {
                        editingClass = null
                        showClassDialog = true
                    },
                    onSelectClass = { cls ->
                        onSelectClass(cls.id)
                        feedbackMessage = "کلاس «${cls.title}» به‌عنوان کلاس فعال انتخاب شد."
                    },
                    onManageSubjects = { cls ->
                        subjectsManagerClass = cls
                    },
                    onEditClass = { cls ->
                        editingClass = cls
                        showClassDialog = true
                    },
                    onDeleteClass = { cls ->
                        deletingClass = cls
                    }
                )
            }
        }
    }

    if (showClassDialog) {
        ClassFormDialog(
            existing = editingClass,
            onDismiss = { showClassDialog = false },
            onSave = { title, grade, year ->
                val target = editingClass
                if (target == null) {
                    val createdId = teacherRepo.addClass(title, grade, year)
                    onSelectClass(createdId)
                    feedbackMessage = "کلاس «$title» ثبت و فعال شد."
                } else {
                    teacherRepo.updateClass(target.id, title, grade, year)
                    feedbackMessage = "مشخصات کلاس «$title» به‌روزرسانی شد."
                }
                showClassDialog = false
                triggerRefresh()
            }
        )
    }

    val targetDeleteClass = deletingClass
    if (targetDeleteClass != null) {
        DeleteClassConfirmDialog(
            classItem = targetDeleteClass,
            studentCount = classStudentCounts[targetDeleteClass.id] ?: 0,
            onDismiss = { deletingClass = null },
            onConfirm = {
                teacherRepo.deleteClass(targetDeleteClass.id)
                val remaining = teacherRepo.getClasses()
                if (activeClass?.id == targetDeleteClass.id) {
                    onSelectClass(remaining.firstOrNull()?.id ?: -1L)
                }
                feedbackMessage = "کلاس «${targetDeleteClass.title}» حذف شد."
                deletingClass = null
                triggerRefresh()
            }
        )
    }

    if (showAddStudentDialog && activeClass != null) {
        StudentAddDialog(
            classTitle = activeClass.title,
            onDismiss = { showAddStudentDialog = false },
            onSave = { first, last, natId, birth, parent, phone, notes, photoPath ->
                teacherRepo.addStudent(
                    classId = activeClass.id,
                    firstName = first,
                    lastName = last,
                    parentName = parent,
                    parentPhone = phone,
                    notes = notes,
                    nationalId = natId,
                    birthDate = birth,
                    photoPath = photoPath
                )
                showAddStudentDialog = false
                triggerRefresh()
                feedbackMessage = "پرونده «$first $last» در کلاس ${activeClass.title} ثبت شد."
            }
        )
    }

    val currentDetailStudent = detailStudent
    val dossierClass = currentDetailStudent?.let { stu -> classes.firstOrNull { it.id == stu.classId } ?: activeClass }
    if (currentDetailStudent != null && dossierClass != null) {
        val fullDossier = remember(currentDetailStudent.id, dossierTermTitle, localRefresh, dataVersion) {
            opsRepo.getStudentFullDossier(currentDetailStudent, dossierClass, teacherRepo, dossierTermTitle)
        }
        StudentDossierDialog(
            dossier = fullDossier,
            termTitle = dossierTermTitle,
            schoolName = teacherSchool,
            teacherName = teacherName,
            onSelectTerm = { dossierTermTitle = it },
            onChangePhoto = { newPhotoPath ->
                teacherRepo.updateStudentPhoto(currentDetailStudent.id, newPhotoPath)
                detailStudent = teacherRepo.getStudentById(currentDetailStudent.id)
                triggerRefresh()
            },
            onAwardStar = {
                detailStudent = null
                starDialogStudent = fullDossier.student
            },
            onSaveProfile = { first, last, natId, birth, parent, phone, notes ->
                teacherRepo.updateStudent(
                    id = currentDetailStudent.id,
                    firstName = first,
                    lastName = last,
                    parentName = parent,
                    parentPhone = phone,
                    notes = notes,
                    nationalId = natId,
                    birthDate = birth
                )
                detailStudent = teacherRepo.getStudentById(currentDetailStudent.id)
                triggerRefresh()
                feedbackMessage = "پرونده «$first $last» ذخیره شد."
            },
            onSaveReportCardEntry = { subj, level, comment ->
                opsRepo.saveReportCardEntry(currentDetailStudent.id, dossierClass.id, dossierTermTitle, subj, level, comment)
                triggerRefresh()
            },
            onSaveTermRemarks = { discipline, cooperation, hygiene, generalComment ->
                opsRepo.saveStudentTermRemarks(
                    currentDetailStudent.id, dossierClass.id, dossierTermTitle,
                    discipline, cooperation, hygiene, generalComment
                )
                triggerRefresh()
            },
            onDeleteStudent = {
                teacherRepo.deleteStudent(currentDetailStudent.id)
                detailStudent = null
                triggerRefresh()
                feedbackMessage = "دانش‌آموز «${currentDetailStudent.firstName} ${currentDetailStudent.lastName}» حذف شد."
            },
            onDismiss = { detailStudent = null }
        )
    }

    val targetSubjectClass = subjectsManagerClass
    if (targetSubjectClass != null) {
        val managedSubjects = remember(targetSubjectClass.id, localRefresh, dataVersion) {
            teacherRepo.getClassSubjects(targetSubjectClass.id, targetSubjectClass.grade)
        }
        ClassSubjectsManagerDialog(
            localClass = targetSubjectClass,
            subjects = managedSubjects,
            onAddSubject = { title ->
                teacherRepo.addClassSubject(targetSubjectClass.id, title, isCustom = true)
                triggerRefresh()
                feedbackMessage = "درس «$title» به کلاس ${targetSubjectClass.title} اضافه شد."
            },
            onDeleteSubject = { subj ->
                teacherRepo.deleteClassSubject(subj.id)
                triggerRefresh()
                feedbackMessage = "درس «${subj.title}» حذف شد."
            },
            onResetToOfficial = {
                teacherRepo.resetClassSubjectsToOfficial(targetSubjectClass.id, targetSubjectClass.grade, keepCustom = true)
                triggerRefresh()
                feedbackMessage = "دروس رسمی آموزش و پرورش برای پایه ${targetSubjectClass.grade} همگام‌سازی شد."
            },
            onDismiss = { subjectsManagerClass = null }
        )
    }

    val targetNoteStudent = noteDialogStudent
    if (targetNoteStudent != null && activeClass != null) {
        val currentRec = selectedDateRecords[targetNoteStudent.id]
        AttendanceStudentNoteDialog(
            student = targetNoteStudent,
            currentStatus = currentRec?.status.orEmpty(),
            initialNote = currentRec?.note.orEmpty(),
            onDismiss = { noteDialogStudent = null },
            onSave = { status, note ->
                teacherRepo.saveAttendance(
                    studentId = targetNoteStudent.id,
                    classId = activeClass.id,
                    shamsiDate = activeAttendanceDateAscii,
                    status = status,
                    note = note
                )
                noteDialogStudent = null
                triggerRefresh()
                feedbackMessage = "یادداشت و وضعیت «${targetNoteStudent.firstName} ${targetNoteStudent.lastName}» ذخیره شد."
            }
        )
    }

    if (showDateJumpDialog) {
        AttendanceDateJumpDialog(
            initialDateAscii = activeAttendanceDateAscii,
            todayAscii = todayAscii,
            onDismiss = { showDateJumpDialog = false },
            onApply = { chosenDate ->
                activeAttendanceDateAscii = chosenDate
                speedStudentIndex = 0
                speedCompleted = false
                showDateJumpDialog = false
            }
        )
    }

    if (showClearAttendanceDialog && activeClass != null) {
        ClearAttendanceConfirmDialog(
            formattedDate = formatFullPersianDate(parseNumericPersianDate(activeAttendanceDateAscii)),
            onDismiss = { showClearAttendanceDialog = false },
            onConfirm = {
                teacherRepo.clearAttendanceForDate(activeClass.id, activeAttendanceDateAscii)
                showClearAttendanceDialog = false
                speedStudentIndex = 0
                speedCompleted = false
                triggerRefresh()
                feedbackMessage = "حضور و غیاب این روز پاک شد."
            }
        )
    }

    if (showBulkImportDialog && activeClass != null) {
        BulkImportStudentsDialog(
            classTitle = activeClass.title,
            onDismiss = { showBulkImportDialog = false },
            onImportText = { rawLines ->
                val count = toolsRepo.addStudentsBulk(activeClass.id, rawLines)
                showBulkImportDialog = false
                triggerRefresh()
                feedbackMessage = "${count.toPersianDigits()} دانش‌آموز با موفقیت به کلاس «${activeClass.title}» اضافه شدند."
            },
            onImportSida = { items ->
                val count = toolsRepo.addStudentsFromSidaList(activeClass.id, items)
                showBulkImportDialog = false
                triggerRefresh()
                feedbackMessage = "${count.toPersianDigits()} دانش‌آموز با مشخصات سامانه سیدا به کلاس «${activeClass.title}» اضافه شدند."
            }
        )
    }

    if (showRandomPickerDialog && activeClass != null) {
        RandomStudentPickerDialog(
            classTitle = activeClass.title,
            students = students,
            todayAttendance = todayAttendance,
            studentGroupMap = studentGroupMap,
            onDismiss = { showRandomPickerDialog = false },
            onAwardStar = { picked ->
                toolsRepo.awardStar(picked.id, activeClass.id, "مشارکت کلاسی", todayAscii)
                triggerRefresh()
            }
        )
    }

    val targetStarStudent = starDialogStudent
    if (targetStarStudent != null && activeClass != null) {
        AwardStarDialog(
            student = targetStarStudent,
            currentStars = studentStarCounts[targetStarStudent.id] ?: 0,
            onDismiss = { starDialogStudent = null },
            onSave = { category, note ->
                toolsRepo.awardStar(targetStarStudent.id, activeClass.id, category, todayAscii, note)
                starDialogStudent = null
                triggerRefresh()
                feedbackMessage = "یک ستاره تشویقی ($category) برای «${targetStarStudent.firstName} ${targetStarStudent.lastName}» ثبت شد."
            }
        )
    }

    if (showShareReportDialog && activeClass != null) {
        AttendanceShareDialog(
            classTitle = activeClass.title,
            formattedDate = formatFullPersianDate(parseNumericPersianDate(activeAttendanceDateAscii)),
            students = students,
            recordsMap = selectedDateRecords,
            onDismiss = { showShareReportDialog = false }
        )
    }

    if (showManualGroupDialog && activeClass != null) {
        ManualGroupDialog(
            students = students,
            onDismiss = { showManualGroupDialog = false },
            onSave = { title, colorTag, memberIds ->
                toolsRepo.saveClassGroup(activeClass.id, title, colorTag, memberIds)
                showManualGroupDialog = false
                triggerRefresh()
                feedbackMessage = "گروه «$title» ذخیره شد."
            }
        )
    }

    if (showRandomGroupingDialog && activeClass != null) {
        RandomGroupingDialog(
            studentCount = students.size,
            onDismiss = { showRandomGroupingDialog = false },
            onConfirm = { count, baseName ->
                val created = toolsRepo.createBalancedRandomGroups(activeClass.id, students, count, baseName)
                showRandomGroupingDialog = false
                triggerRefresh()
                feedbackMessage = "${created.toPersianDigits()} گروه متعادل به‌صورت تصادفی ایجاد شد."
            }
        )
    }

    if (showAddLessonDialog && activeClass != null) {
        val nextPeriod = (weeklyLessons.filter { it.weekday == selectedWeekday }.maxOfOrNull { it.period } ?: 0) + 1
        WeeklyLessonAddDialog(
            weekdayLabel = weekdayPersianName(selectedWeekday),
            nextPeriod = nextPeriod,
            subjectSuggestions = classSubjects.map { it.title },
            onDismiss = { showAddLessonDialog = false },
            onSave = { period, subject, start, end ->
                toolsRepo.addWeeklyLesson(activeClass.id, selectedWeekday, period, subject, start, end)
                showAddLessonDialog = false
                triggerRefresh()
                feedbackMessage = "زنگ «$subject» برای ${weekdayPersianName(selectedWeekday)} ثبت شد."
            }
        )
    }

    val targetSeat = pendingSeatTarget
    if (targetSeat != null && activeClass != null) {
        AssignSeatStudentDialog(
            row = targetSeat.first,
            col = targetSeat.second,
            students = students,
            seats = classSeats,
            onDismiss = { pendingSeatTarget = null },
            onSelectStudent = { stu ->
                toolsRepo.assignSeat(activeClass.id, stu.id, targetSeat.first, targetSeat.second)
                pendingSeatTarget = null
                triggerRefresh()
                feedbackMessage = "صندلی «${stu.firstName} ${stu.lastName}» ثبت شد."
            }
        )
    }
}

@Composable
private fun MyClassSwitcherStrip(
    classes: List<LocalClass>,
    activeClass: LocalClass?,
    onSelectClass: (LocalClass) -> Unit,
    onAddClassClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        imageVector = Icons.Default.Class,
                        contentDescription = null,
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = if (classes.isNotEmpty()) "کلاس‌های من (${classes.size.toPersianDigits()})" else "کلاس‌های من",
                    color = MoalemYarColors.GoldLight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )
            }

            Row(
                modifier = Modifier
                    .heightIn(min = 34.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MoalemYarColors.ForestDeep.copy(alpha = 0.85f))
                    .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onAddClassClick)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("myclass_add_class_chip"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "ثبت کلاس جدید",
                    tint = MoalemYarColors.GoldLight,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "کلاس جدید",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (classes.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MoalemYarColors.ForestDeep.copy(alpha = 0.85f))
                    .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .clickable(onClick = onAddClassClick)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "هنوز کلاسی تعریف نشده است",
                        color = MoalemYarColors.GoldLight,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "برای افزودن دانش‌آموز و ثبت حضور، اولین کلاس را بسازید.",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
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
                        text = "ساخت کلاس",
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
                    val meta = listOf(classItem.grade, classItem.schoolYear)
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(15.dp))
                            .background(
                                if (isSelected) MoalemYarColors.Emerald
                                else MoalemYarColors.ForestDeep.copy(alpha = 0.78f)
                            )
                            .border(
                                width = if (isSelected) 1.3.dp else 0.8.dp,
                                color = if (isSelected) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.42f),
                                shape = RoundedCornerShape(15.dp)
                            )
                            .clickable { onSelectClass(classItem) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("myclass_chip_${classItem.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "کلاس فعال",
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
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta.toPersianDigits(),
                                    color = if (isSelected) MoalemYarColors.OnDark else MoalemYarColors.Ivory.copy(alpha = 0.7f),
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
private fun MyClassKpiStrip(
    hasClass: Boolean,
    studentCount: Int,
    presentCount: Int,
    absentOrLateCount: Int,
    incompleteCount: Int,
    onNavigateTab: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        MyClassKpiTile(
            title = "دانش‌آموز",
            value = if (hasClass) studentCount.toPersianDigits() else "—",
            iconRes = R.drawable.students,
            modifier = Modifier.weight(1f).testTag("myclass_kpi_students"),
            onClick = { onNavigateTab(0) }
        )
        MyClassKpiTile(
            title = "حاضر امروز",
            value = if (hasClass) presentCount.toPersianDigits() else "—",
            iconRes = R.drawable.attendance,
            modifier = Modifier.weight(1f).testTag("myclass_kpi_present"),
            onClick = { onNavigateTab(1) }
        )
        MyClassKpiTile(
            title = "غایب/تأخیر",
            value = if (hasClass) absentOrLateCount.toPersianDigits() else "—",
            iconRes = R.drawable.notifications,
            modifier = Modifier.weight(1f).testTag("myclass_kpi_absent"),
            onClick = { onNavigateTab(1) }
        )
        MyClassKpiTile(
            title = "پرونده ناقص",
            value = if (hasClass) incompleteCount.toPersianDigits() else "—",
            iconRes = R.drawable.profile,
            modifier = Modifier.weight(1f).testTag("myclass_kpi_incomplete"),
            onClick = { onNavigateTab(0) }
        )
    }
}

@Composable
private fun MyClassKpiTile(
    title: String,
    value: String,
    iconRes: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .height(86.dp)
            .shadow(
                elevation = 5.dp,
                shape = RoundedCornerShape(17.dp),
                ambientColor = MoalemYarColors.Gold.copy(alpha = 0.16f)
            )
            .clip(RoundedCornerShape(17.dp))
            .background(MoalemYarGradients.ivoryCard)
            .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.85f), RoundedCornerShape(17.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        EmeraldIconBadge(modifier = Modifier.size(27.dp)) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = title,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            color = MoalemYarColors.ForestDeep,
            fontSize = 15.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Text(
            text = title,
            color = MoalemYarColors.MutedInk,
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MyClassTabBar(
    selectedTab: Int,
    studentCount: Int,
    classCount: Int,
    onSelectTab: (Int) -> Unit
) {
    val tabs = listOf(
        Triple(0, "دانش‌آموز (${studentCount.toPersianDigits()})", Icons.Default.Groups),
        Triple(1, "حضور و غیاب", Icons.Default.HowToReg),
        Triple(2, "گروه و زنگ", Icons.Default.CalendarViewWeek),
        Triple(3, "کلاس‌ها (${classCount.toPersianDigits()})", Icons.Default.Class)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MoalemYarColors.ForestDeep.copy(alpha = 0.88f))
            .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        tabs.forEach { (idx, label, icon) ->
            val selected = selectedTab == idx
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) MoalemYarColors.Emerald else Color.Transparent)
                    .border(
                        width = if (selected) 0.9.dp else 0.dp,
                        color = if (selected) MoalemYarColors.Gold.copy(alpha = 0.78f) else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { onSelectTab(idx) }
                    .padding(horizontal = 3.dp, vertical = 6.dp)
                    .testTag("myclass_tab_$idx"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.78f),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = label,
                    color = if (selected) MoalemYarColors.GoldLight else MoalemYarColors.Ivory.copy(alpha = 0.85f),
                    fontSize = 9.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
