package com.moalemyar

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.moalemyar.app.R

/**
 * Central registry of all 126 custom 3D glossy transparent PNG icons for Moalem-Yar.
 * Every screen, feature, tool, and control maps to its own dedicated artwork.
 */
enum class MoalemIcon(
    @DrawableRes val resId: Int,
    val persianTitle: String,
    val fileName: String
) {
    // 1. Main Navigation & Brand
    NAV_HOME(R.drawable.ic_nav_home, "خانه", "ic_nav_home.png"),
    NAV_CLASS(R.drawable.ic_nav_class, "کلاس", "ic_nav_class.png"),
    NAV_EDUCATION(R.drawable.ic_nav_education, "آموزش", "ic_nav_education.png"),
    NAV_PLANNER(R.drawable.ic_nav_planner, "برنامه", "ic_nav_planner.png"),
    NAV_TOOLS(R.drawable.ic_nav_tools, "ابزار", "ic_nav_tools.png"),
    NAV_ASSISTANT(R.drawable.ic_nav_assistant, "دستیار هوشمند", "ic_nav_assistant.png"),
    NAV_REMINDERS(R.drawable.ic_nav_reminders, "یادآورها", "ic_nav_reminders.png"),
    NAV_SETTINGS(R.drawable.ic_nav_settings, "تنظیمات", "ic_nav_settings.png"),
    MOALEMYAR_EMBLEM(R.drawable.ic_moalemyar_emblem, "نشان معلم‌یار", "ic_moalemyar_emblem.png"),
    TEACHER_PROFILE(R.drawable.ic_teacher_profile, "پروفایل معلم", "ic_teacher_profile.png"),
    SPARKLE_WELCOME(R.drawable.ic_sparkle_welcome, "خوش‌آمدگویی معلم‌یار", "ic_sparkle_welcome.png"),

    // 2. Home Dashboard Stats & Quick Access
    STAT_ACTIVE_STUDENTS(R.drawable.ic_stat_active_students, "دانش‌آموزان فعال", "ic_stat_active_students.png"),
    STAT_ACTIVE_CLASSES(R.drawable.ic_stat_active_classes, "کلاس‌های فعال", "ic_stat_active_classes.png"),
    STAT_PENDING_TASKS(R.drawable.ic_stat_pending_tasks, "یادآورهای باز", "ic_stat_pending_tasks.png"),
    OFFLINE_LOCAL_DB(R.drawable.ic_offline_local_db, "پایگاه داده آفلاین محلی", "ic_offline_local_db.png"),
    QUICK_MY_CLASS(R.drawable.ic_quick_my_class, "دسترسی سریع: کلاس من", "ic_quick_my_class.png"),
    QUICK_ATTENDANCE(R.drawable.ic_quick_attendance, "دسترسی سریع: حضور و غیاب", "ic_quick_attendance.png"),
    QUICK_HOMEWORK(R.drawable.ic_quick_homework, "دسترسی سریع: تکالیف", "ic_quick_homework.png"),
    QUICK_ASSESSMENT(R.drawable.ic_quick_assessment, "دسترسی سریع: ارزشیابی", "ic_quick_assessment.png"),

    // 3. Class Workspace & Attendance
    SCHOOL_BUILDING(R.drawable.ic_school_building, "ساختمان مدرسه و فضای کلاس", "ic_school_building.png"),
    ACADEMIC_YEAR(R.drawable.ic_academic_year, "تغییر سال تحصیلی", "ic_academic_year.png"),
    ADD_CLASS(R.drawable.ic_add_class, "افزودن کلاس جدید", "ic_add_class.png"),
    CLASS_OVERVIEW(R.drawable.ic_class_overview, "نمای کلی و داشبورد کلاس", "ic_class_overview.png"),
    CLASS_ROSTER(R.drawable.ic_class_roster, "اعضای کلاس و دانش‌آموزان", "ic_class_roster.png"),
    ATTENDANCE_SHEET(R.drawable.ic_attendance_sheet, "فهرست حضور و غیاب", "ic_attendance_sheet.png"),
    TEACHING_BOARD(R.drawable.ic_teaching_board, "تخته فضای تدریس", "ic_teaching_board.png"),
    CLASS_REPORTS(R.drawable.ic_class_reports, "گروه‌ها و گزارش کلاس", "ic_class_reports.png"),
    ENROLL_STUDENT(R.drawable.ic_enroll_student, "افزودن دانش‌آموز به کلاس", "ic_enroll_student.png"),
    MANAGE_FILES(R.drawable.ic_manage_files, "بایگانی و مدیریت پرونده‌ها", "ic_manage_files.png"),
    CLASS_ENROLL_MANAGE(R.drawable.ic_class_enroll_manage, "مدیریت پرونده‌های کلاس", "ic_class_enroll_manage.png"),
    QUICK_TAKE_ATTENDANCE(R.drawable.ic_quick_take_attendance, "ثبت حضور سریع", "ic_quick_take_attendance.png"),
    QUICK_STUDENT_FILES(R.drawable.ic_quick_student_files, "پرونده‌های دانش‌آموزان", "ic_quick_student_files.png"),
    QUICK_START_TEACHING(R.drawable.ic_quick_start_teaching, "شروع تدریس از نمای کلی", "ic_quick_start_teaching.png"),
    ATTENDANCE_EMPTY(R.drawable.ic_attendance_empty, "فهرست حضور خالی", "ic_attendance_empty.png"),
    MARK_ALL_PRESENT(R.drawable.ic_mark_all_present, "همه حاضر", "ic_mark_all_present.png"),
    FINALIZE_ATTENDANCE(R.drawable.ic_finalize_attendance, "تأیید و ثبت نهایی حضور", "ic_finalize_attendance.png"),
    STATUS_PRESENT(R.drawable.ic_status_present, "وضعیت حاضر", "ic_status_present.png"),
    STATUS_ABSENT(R.drawable.ic_status_absent, "وضعیت غایب", "ic_status_absent.png"),

    // 4. Student Management
    ADD_STUDENT(R.drawable.ic_add_student, "افزودن دانش‌آموز", "ic_add_student.png"),
    STUDENTS_COUNT(R.drawable.ic_students_count, "تعداد دانش‌آموزان", "ic_students_count.png"),
    STUDENT_AVATAR(R.drawable.ic_student_avatar, "نمایه دانش‌آموز", "ic_student_avatar.png"),
    ADD_PHOTO(R.drawable.ic_add_photo, "انتخاب یا تغییر عکس", "ic_add_photo.png"),
    PHOTO_GALLERY(R.drawable.ic_photo_gallery, "انتخاب تصویر از گالری", "ic_photo_gallery.png"),
    CAMERA_CAPTURE(R.drawable.ic_camera_capture, "گرفتن عکس با دوربین", "ic_camera_capture.png"),
    REMOVE_PHOTO(R.drawable.ic_remove_photo, "حذف عکس دانش‌آموز", "ic_remove_photo.png"),
    EDIT_STUDENT(R.drawable.ic_edit_student, "ویرایش نام و مدیریت دانش‌آموز", "ic_edit_student.png"),
    DELETE_STUDENT(R.drawable.ic_delete_student, "حذف دانش‌آموز", "ic_delete_student.png"),

    // 5. Education Hub
    TEXTBOOKS(R.drawable.ic_textbooks, "کتاب‌های درسی", "ic_textbooks.png"),
    LESSON_NOTES(R.drawable.ic_lesson_notes, "درس‌نامه‌ها", "ic_lesson_notes.png"),
    TEACHING_METHODS(R.drawable.ic_teaching_methods, "روش تدریس", "ic_teaching_methods.png"),
    SAMPLE_QUESTIONS(R.drawable.ic_sample_questions, "نمونه سؤال و تمرین", "ic_sample_questions.png"),
    CREATIVE_ACTIVITIES(R.drawable.ic_creative_activities, "فعالیت‌های مکمل و خلاق", "ic_creative_activities.png"),
    SAVED_BOOKMARKS(R.drawable.ic_saved_bookmarks, "مطالب ذخیره‌شده", "ic_saved_bookmarks.png"),
    TEACHING_IDEA(R.drawable.ic_teaching_idea, "ایده‌های تازه یادگیری", "ic_teaching_idea.png"),

    // 6. Teaching Studio
    TEACHING_STUDIO(R.drawable.ic_teaching_studio, "استودیوی تدریس", "ic_teaching_studio.png"),
    START_SESSION(R.drawable.ic_start_session, "شروع جلسه تدریس", "ic_start_session.png"),
    STOP_SESSION(R.drawable.ic_stop_session, "پایان جلسه تدریس", "ic_stop_session.png"),
    SESSION_FRAMEWORK(R.drawable.ic_session_framework, "طراحی چارچوب جلسه", "ic_session_framework.png"),
    SUBJECT_BOOK(R.drawable.ic_subject_book, "کتاب موضوع تدریس", "ic_subject_book.png"),
    SUBJECT_SELECTOR(R.drawable.ic_subject_selector, "انتخاب درس", "ic_subject_selector.png"),
    TEACHING_FLOW(R.drawable.ic_teaching_flow, "چهار گام جریان تدریس", "ic_teaching_flow.png"),
    STAGE_WARMUP(R.drawable.ic_stage_warmup, "مرحله آماده‌سازی و انگیزه", "ic_stage_warmup.png"),
    STAGE_EXPLAIN(R.drawable.ic_stage_explain, "مرحله ارائه و آموزش مفهوم", "ic_stage_explain.png"),
    STAGE_PRACTICE(R.drawable.ic_stage_practice, "مرحله تمرین و فعالیت یادگیری", "ic_stage_practice.png"),
    STAGE_WRAPUP(R.drawable.ic_stage_wrapup, "مرحله ارزشیابی و جمع‌بندی", "ic_stage_wrapup.png"),
    STAGE_DONE(R.drawable.ic_stage_done, "مرحله انتخاب‌شده", "ic_stage_done.png"),
    TEACHER_OBSERVATIONS(R.drawable.ic_teacher_observations, "فعالیت و مشاهده‌های معلم", "ic_teacher_observations.png"),
    MULTIGRADE_PATHS(R.drawable.ic_multigrade_paths, "مسیرهای موازی کلاس چندپایه", "ic_multigrade_paths.png"),
    SESSION_HISTORY(R.drawable.ic_session_history, "دفتر جلسات کلاس", "ic_session_history.png"),
    SESSION_LOG_ITEM(R.drawable.ic_session_log_item, "سابقه جلسه ثبت‌شده", "ic_session_log_item.png"),

    // 7. Grouping, Reports & Parent Communication
    DECREASE_COUNT(R.drawable.ic_decrease_count, "کاهش تعداد گروه", "ic_decrease_count.png"),
    INCREASE_COUNT(R.drawable.ic_increase_count, "افزایش تعداد گروه", "ic_increase_count.png"),
    GENERATE_GROUPS(R.drawable.ic_generate_groups, "ساخت و ذخیره گروه‌ها", "ic_generate_groups.png"),
    GROUP_LEADER(R.drawable.ic_group_leader, "نشان سرگروه", "ic_group_leader.png"),
    GROUP_ACTIVITY(R.drawable.ic_group_activity, "ذخیره فعالیت گروه", "ic_group_activity.png"),
    EXPORT_PDF(R.drawable.ic_export_pdf, "ساخت و ذخیره گزارش PDF", "ic_export_pdf.png"),
    ACTION_COPY(R.drawable.ic_action_copy, "کپی متن", "ic_action_copy.png"),
    ACTION_SAVE(R.drawable.ic_action_save, "ذخیره اطلاعات", "ic_action_save.png"),
    PARENT_MESSAGE_DRAFT(R.drawable.ic_parent_message_draft, "پیش‌نویس پیام اولیا", "ic_parent_message_draft.png"),
    ACTION_SHARE(R.drawable.ic_action_share, "اشتراک‌گذاری پیام", "ic_action_share.png"),

    // 8. Tools Hub Cards
    TOOL_REMINDERS(R.drawable.ic_tool_reminders, "ابزار تکالیف و یادآورها", "ic_tool_reminders.png"),
    TOOL_STUDENTS(R.drawable.ic_tool_students, "ابزار مدیریت دانش‌آموزان", "ic_tool_students.png"),
    TOOL_TEACHING(R.drawable.ic_tool_teaching, "ابزار فضای تدریس", "ic_tool_teaching.png"),
    TOOL_EVALUATION(R.drawable.ic_tool_evaluation, "ابزار گروه‌بندی و ارزشیابی", "ic_tool_evaluation.png"),
    TOOL_CLASS_REPORTS(R.drawable.ic_tool_class_reports, "گزارش و تحلیل کلاسی", "ic_tool_class_reports.png"),

    // 9. Reminders
    ADD_REMINDER(R.drawable.ic_add_reminder, "یادآور جدید", "ic_add_reminder.png"),
    REMINDER_BELL(R.drawable.ic_reminder_bell, "زنگ یادآور", "ic_reminder_bell.png"),
    PICK_DATE(R.drawable.ic_pick_date, "انتخاب تاریخ یادآور", "ic_pick_date.png"),
    PICK_TIME(R.drawable.ic_pick_time, "انتخاب ساعت یادآور", "ic_pick_time.png"),
    EDIT_REMINDER(R.drawable.ic_edit_reminder, "ویرایش یادآور", "ic_edit_reminder.png"),
    DELETE_REMINDER(R.drawable.ic_delete_reminder, "حذف یادآور", "ic_delete_reminder.png"),

    // 10. Smart Assistant
    ASSISTANT_CONFIG(R.drawable.ic_assistant_config, "تنظیم اتصال دستیار", "ic_assistant_config.png"),
    ASSISTANT_QUICK_STAR(R.drawable.ic_assistant_quick_star, "پیشنهاد هوشمند", "ic_assistant_quick_star.png"),
    CLEAR_CHAT(R.drawable.ic_clear_chat, "پاک کردن گفت‌وگو", "ic_clear_chat.png"),
    PRIVACY_LOCK(R.drawable.ic_privacy_lock, "قفل حریم خصوصی و ورود", "ic_privacy_lock.png"),
    SEND_MESSAGE(R.drawable.ic_send_message, "ارسال پیام به دستیار", "ic_send_message.png"),

    // 11. Settings, Appearance, Security & Backup
    SETTINGS_CENTER(R.drawable.ic_settings_center, "مرکز تنظیمات", "ic_settings_center.png"),
    SETTINGS_GEAR_HEADER(R.drawable.ic_settings_gear_header, "پیکربندی ابزار", "ic_settings_gear_header.png"),
    THEME_LIGHT(R.drawable.ic_theme_light, "نمای روشن", "ic_theme_light.png"),
    THEME_DARK(R.drawable.ic_theme_dark, "نمای تیره", "ic_theme_dark.png"),
    THEME_SYSTEM(R.drawable.ic_theme_system, "نمای هماهنگ با سیستم", "ic_theme_system.png"),
    APPEARANCE_PALETTE(R.drawable.ic_appearance_palette, "نمایش و ظاهر برنامه", "ic_appearance_palette.png"),
    TEACHER_BADGE(R.drawable.ic_teacher_badge, "نشان نام معلم", "ic_teacher_badge.png"),
    SECURITY_SHIELD(R.drawable.ic_security_shield, "امنیت و حریم خصوصی", "ic_security_shield.png"),
    PATTERN_LOCK(R.drawable.ic_pattern_lock, "الگوی ترسیمی", "ic_pattern_lock.png"),
    BIOMETRIC_FINGERPRINT(R.drawable.ic_biometric_fingerprint, "ورود با اثر انگشت", "ic_biometric_fingerprint.png"),
    BACKUP_SECTION(R.drawable.ic_backup_section, "پشتیبان‌گیری و بازیابی", "ic_backup_section.png"),
    PICK_FOLDER(R.drawable.ic_pick_folder, "انتخاب پوشه پشتیبان", "ic_pick_folder.png"),
    ENCRYPTION_KEY(R.drawable.ic_encryption_key, "کلید رمزگذاری بکاپ", "ic_encryption_key.png"),
    BACKUP_KEY_BADGE(R.drawable.ic_backup_key_badge, "کلید ایمن Keystore", "ic_backup_key_badge.png"),
    CREATE_BACKUP(R.drawable.ic_create_backup, "ایجاد فایل پشتیبان جدید", "ic_create_backup.png"),
    RESTORE_BACKUP(R.drawable.ic_restore_backup, "بازیابی نسخه پشتیبان", "ic_restore_backup.png"),
    BACKUP_FILE(R.drawable.ic_backup_file, "فایل نسخه پشتیبان", "ic_backup_file.png"),
    LOCAL_STORAGE(R.drawable.ic_local_storage, "مدیریت داده‌های محلی", "ic_local_storage.png"),
    DEVICE_STORAGE(R.drawable.ic_device_storage, "ذخیره‌سازی روی گوشی", "ic_device_storage.png"),
    NO_CLOUD(R.drawable.ic_no_cloud, "بدون فضای ابری", "ic_no_cloud.png"),
    APP_INFO(R.drawable.ic_app_info, "درباره معلم‌یار", "ic_app_info.png"),
    APP_VERSION(R.drawable.ic_app_version, "نسخه برنامه", "ic_app_version.png"),
    BRAND_SPROUT(R.drawable.ic_brand_sprout, "شکوفه معلم‌یار", "ic_brand_sprout.png"),

    // 12. General Navigation & UI Controls
    ACTION_BACK(R.drawable.ic_action_back, "بازگشت", "ic_action_back.png"),
    ACTION_ENTER(R.drawable.ic_action_enter, "ورود", "ic_action_enter.png"),
    ACTION_EXPAND(R.drawable.ic_action_expand, "باز کردن فهرست", "ic_action_expand.png"),
    ACTION_SEARCH(R.drawable.ic_action_search, "جست‌وجو", "ic_action_search.png"),
    ACTION_CLOSE(R.drawable.ic_action_close, "بستن یا پاک کردن", "ic_action_close.png"),
    ACTION_REFRESH(R.drawable.ic_action_refresh, "بازخوانی", "ic_action_refresh.png"),
    ACTION_UNDO(R.drawable.ic_action_undo, "بازگردانی", "ic_action_undo.png")
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun TeacherIcon(
    icon: MoalemIcon,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified
) {
    Image(
        painter = painterResource(id = icon.resId),
        contentDescription = contentDescription,
        modifier = modifier.size(24.dp),
        contentScale = ContentScale.Fit
    )
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun TeacherIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified
) {
    val mapped = mapVectorToMoalemIcon(imageVector.name)
    if (mapped != null) {
        TeacherIcon(
            icon = mapped,
            contentDescription = contentDescription,
            modifier = modifier,
            tint = tint
        )
    } else {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            modifier = modifier,
            tint = tint
        )
    }
}

private fun mapVectorToMoalemIcon(rawName: String): MoalemIcon? {
    val name = rawName.lowercase().replace("_", "").replace(" ", "")
    return when {
        name.endsWith("home") -> MoalemIcon.NAV_HOME
        name.endsWith("groups") -> MoalemIcon.STAT_ACTIVE_STUDENTS
        name.endsWith("menubook") -> MoalemIcon.TEXTBOOKS
        name.endsWith("calendarmonth") -> MoalemIcon.NAV_PLANNER
        name.endsWith("gridview") -> MoalemIcon.NAV_TOOLS
        name.endsWith("autoawesome") -> MoalemIcon.NAV_ASSISTANT
        name.endsWith("notificationsactive") -> MoalemIcon.NAV_REMINDERS
        name.endsWith("settings") -> MoalemIcon.NAV_SETTINGS
        name.endsWith("accountcircle") -> MoalemIcon.TEACHER_PROFILE
        name.endsWith("taskalt") -> MoalemIcon.STAT_PENDING_TASKS
        name.endsWith("factcheck") -> MoalemIcon.ATTENDANCE_SHEET
        name.endsWith("assignment") -> MoalemIcon.QUICK_HOMEWORK
        name.endsWith("assessment") -> MoalemIcon.QUICK_ASSESSMENT
        name.endsWith("wifioff") -> MoalemIcon.OFFLINE_LOCAL_DB
        name.endsWith("school") -> MoalemIcon.SCHOOL_BUILDING
        name.endsWith("spa") -> MoalemIcon.BRAND_SPROUT
        name.endsWith("addaphoto") -> MoalemIcon.ADD_PHOTO
        name.endsWith("castforeducation") -> MoalemIcon.TEACHING_STUDIO
        name.endsWith("arrowforward") -> MoalemIcon.ACTION_BACK
        name.endsWith("arrowback") -> MoalemIcon.ACTION_ENTER
        name.endsWith("autostories") -> MoalemIcon.LESSON_NOTES
        name.endsWith("quiz") -> MoalemIcon.SAMPLE_QUESTIONS
        name.endsWith("palette") -> MoalemIcon.CREATIVE_ACTIVITIES
        name.endsWith("bookmark") -> MoalemIcon.SAVED_BOOKMARKS
        name.endsWith("search") -> MoalemIcon.ACTION_SEARCH
        name.endsWith("close") -> MoalemIcon.ACTION_CLOSE
        name.endsWith("lightbulb") -> MoalemIcon.TEACHING_IDEA
        name.endsWith("build") -> MoalemIcon.NAV_TOOLS
        name.endsWith("deleteoutline") -> MoalemIcon.DELETE_REMINDER
        name.endsWith("lock") -> MoalemIcon.PRIVACY_LOCK
        name.endsWith("send") -> MoalemIcon.SEND_MESSAGE
        name.endsWith("editcalendar") -> MoalemIcon.ACADEMIC_YEAR
        name.endsWith("dashboard") -> MoalemIcon.CLASS_OVERVIEW
        name.endsWith("expandmore") -> MoalemIcon.ACTION_EXPAND
        name.endsWith("addcircleoutline") -> MoalemIcon.INCREASE_COUNT
        name.endsWith("refresh") -> MoalemIcon.ACTION_REFRESH
        name.endsWith("personaddalt") -> MoalemIcon.CLASS_ENROLL_MANAGE
        name.endsWith("personadd") -> MoalemIcon.ENROLL_STUDENT
        name.endsWith("doneall") -> MoalemIcon.MARK_ALL_PRESENT
        name.endsWith("undo") -> MoalemIcon.ACTION_UNDO
        name.endsWith("check") -> MoalemIcon.STATUS_PRESENT
        name.endsWith("verified") -> MoalemIcon.FINALIZE_ATTENDANCE
        name.endsWith("removecircleoutline") -> MoalemIcon.DECREASE_COUNT
        name.endsWith("star") -> MoalemIcon.GROUP_LEADER
        name.endsWith("assignmentturnedin") -> MoalemIcon.GROUP_ACTIVITY
        name.endsWith("pictureaspdf") -> MoalemIcon.EXPORT_PDF
        name.endsWith("contentcopy") -> MoalemIcon.ACTION_COPY
        name.endsWith("save") -> MoalemIcon.ACTION_SAVE
        name.endsWith("editnote") -> MoalemIcon.PARENT_MESSAGE_DRAFT
        name.endsWith("share") -> MoalemIcon.ACTION_SHARE
        name.endsWith("add") -> MoalemIcon.ADD_STUDENT
        name.endsWith("person") -> MoalemIcon.STUDENT_AVATAR
        name.endsWith("edit") -> MoalemIcon.EDIT_STUDENT
        name.endsWith("photolibrary") -> MoalemIcon.PHOTO_GALLERY
        name.endsWith("photocamera") -> MoalemIcon.CAMERA_CAPTURE
        name.endsWith("delete") -> MoalemIcon.DELETE_STUDENT
        name.endsWith("wbsunny") -> MoalemIcon.STAGE_WARMUP
        name.endsWith("emojievents") -> MoalemIcon.STAGE_WRAPUP
        name.endsWith("playarrow") -> MoalemIcon.START_SESSION
        name.endsWith("stopcircle") -> MoalemIcon.STOP_SESSION
        name.endsWith("tune") -> MoalemIcon.SESSION_FRAMEWORK
        name.endsWith("route") -> MoalemIcon.TEACHING_FLOW
        name.endsWith("checkcircle") -> MoalemIcon.STAGE_DONE
        name.endsWith("accounttree") -> MoalemIcon.MULTIGRADE_PATHS
        name.endsWith("history") -> MoalemIcon.SESSION_HISTORY
        name.endsWith("schedule") -> MoalemIcon.PICK_TIME
        name.endsWith("fingerprint") -> MoalemIcon.BIOMETRIC_FINGERPRINT
        name.endsWith("phoneandroid") -> MoalemIcon.DEVICE_STORAGE
        name.endsWith("cloudoff") -> MoalemIcon.NO_CLOUD
        name.endsWith("lightmode") -> MoalemIcon.THEME_LIGHT
        name.endsWith("darkmode") -> MoalemIcon.THEME_DARK
        name.endsWith("settingsbrightness") -> MoalemIcon.THEME_SYSTEM
        name.endsWith("badge") -> MoalemIcon.TEACHER_BADGE
        name.endsWith("shield") -> MoalemIcon.SECURITY_SHIELD
        name.endsWith("gesture") -> MoalemIcon.PATTERN_LOCK
        name.endsWith("storage") -> MoalemIcon.LOCAL_STORAGE
        name.endsWith("key") -> MoalemIcon.ENCRYPTION_KEY
        name.endsWith("info") -> MoalemIcon.APP_INFO
        name.endsWith("backup") -> MoalemIcon.BACKUP_SECTION
        name.endsWith("folderopen") -> MoalemIcon.PICK_FOLDER
        name.endsWith("cloudupload") -> MoalemIcon.CREATE_BACKUP
        name.endsWith("restore") -> MoalemIcon.RESTORE_BACKUP
        name.endsWith("insertdrivefile") -> MoalemIcon.BACKUP_FILE
        else -> null
    }
}
