package ir.moalemyar.app.ui.calendar

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.moalemyar.app.data.local.AcademicMilestoneRecord
import ir.moalemyar.app.data.local.AcademicYearRecord
import ir.moalemyar.app.data.local.CalendarAttachmentsManager
import ir.moalemyar.app.data.local.CalendarCategoryRecord
import ir.moalemyar.app.data.local.CalendarConflict
import ir.moalemyar.app.data.local.CalendarDayHolidaysSummary
import ir.moalemyar.app.data.local.CalendarEventRecord
import ir.moalemyar.app.data.local.CalendarHolidayRecord
import ir.moalemyar.app.data.local.CalendarPersonalizationPrefs
import ir.moalemyar.app.data.local.CalendarPlanningRepository
import ir.moalemyar.app.data.local.CalendarRecurrenceType
import ir.moalemyar.app.data.local.CalendarReminderConfigRecord
import ir.moalemyar.app.data.local.CalendarRepository
import ir.moalemyar.app.data.local.CalendarSourceModule
import ir.moalemyar.app.data.local.CalendarTimelineEntry
import ir.moalemyar.app.data.local.ExtendedTeacherTask
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.data.local.LocalFeatureRepository
import ir.moalemyar.app.data.local.LocalReminder
import ir.moalemyar.app.data.local.LocalStudent
import ir.moalemyar.app.data.local.LocalTeacherOpsRepository
import ir.moalemyar.app.data.local.LocalTeacherRepository
import ir.moalemyar.app.data.local.PersianCalendarRecurrence
import ir.moalemyar.app.data.local.RecurrenceEditScope
import ir.moalemyar.app.data.local.ReminderScheduler
import ir.moalemyar.app.data.local.WeeklyTemplateRecord
import ir.moalemyar.app.ui.home.ModernReminderFormDialog
import ir.moalemyar.app.ui.home.PdfPreviewRequest
import ir.moalemyar.app.ui.home.UnifiedPdfPreviewDialog
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.CalendarPdfAndCsvExporter
import ir.moalemyar.app.util.CalendarPdfReportType

internal sealed interface CalendarPendingConfirm {
    data class DeleteReminder(val rem: LocalReminder) : CalendarPendingConfirm
    data class ClearCompletedReminders(val count: Int) : CalendarPendingConfirm
    data class DeleteHoliday(val holiday: CalendarHolidayRecord) : CalendarPendingConfirm
    data class DeleteMilestone(val milestone: AcademicMilestoneRecord) : CalendarPendingConfirm
    data class DeleteSingleEvent(val eventId: Long, val title: String) : CalendarPendingConfirm
}

internal data class PendingEventConflictSave(
    val record: CalendarEventRecord,
    val scope: RecurrenceEditScope,
    val occurrenceDate: String,
    val configs: List<CalendarReminderConfigRecord>,
    val pendingUris: List<Uri>,
    val conflicts: List<CalendarConflict>
)

internal data class PendingRecurrencePrompt(
    val entry: CalendarTimelineEntry,
    val isDelete: Boolean
)

internal data class ExportRangeArgs(
    val type: CalendarPdfReportType,
    val start: String,
    val end: String
)

@Composable
internal fun CalendarDashboardDialogsHost(
    context: Context,
    calendarRepo: CalendarRepository,
    planningRepo: CalendarPlanningRepository,
    teacherRepo: LocalTeacherRepository,
    opsRepo: LocalTeacherOpsRepository,
    featureRepo: LocalFeatureRepository,
    classes: List<LocalClass>,
    studentsByClass: Map<Long, List<LocalStudent>>,
    categories: List<CalendarCategoryRecord>,
    prefs: CalendarPersonalizationPrefs,
    activeAcademicYear: AcademicYearRecord,
    templates: List<WeeklyTemplateRecord>,
    selectedDateShamsi: String,
    weekStartShamsi: String,
    weekEndShamsi: String,
    monthYear: Int,
    monthZeroBased: Int,
    weekEntries: List<CalendarTimelineEntry>,
    detailEntry: CalendarTimelineEntry?,
    onDismissDetail: () -> Unit,
    editingEventState: Pair<CalendarEventRecord?, RecurrenceEditScope>?,
    editingEventOccDate: String,
    onOpenEventForm: (CalendarEventRecord?, RecurrenceEditScope, String) -> Unit,
    onDismissEventForm: () -> Unit,
    editingTaskState: Pair<Boolean, ExtendedTeacherTask?>,
    onOpenTaskForm: (ExtendedTeacherTask?) -> Unit,
    onDismissTaskForm: () -> Unit,
    editingReminderState: Pair<Boolean, Pair<LocalReminder?, String?>>,
    onOpenReminderForm: (LocalReminder?, String?) -> Unit,
    onDismissReminderForm: () -> Unit,
    postponeEntryTarget: CalendarTimelineEntry?,
    onOpenPostponeEntry: (CalendarTimelineEntry) -> Unit,
    onDismissPostponeEntry: () -> Unit,
    postponeTaskTarget: ExtendedTeacherTask?,
    onDismissPostponeTask: () -> Unit,
    showPersonalization: Boolean,
    onDismissPersonalization: () -> Unit,
    showExportDialog: Boolean,
    onDismissExport: () -> Unit,
    editingYearDialog: Pair<Boolean, AcademicYearRecord?>,
    onDismissYearDialog: () -> Unit,
    milestoneDialogState: Triple<Boolean, AcademicMilestoneRecord?, String>,
    onDismissMilestoneDialog: () -> Unit,
    holidayDialogState: Pair<Boolean, CalendarHolidayRecord?>,
    onDismissHolidayDialog: () -> Unit,
    showTemplatesDialog: Boolean,
    onDismissTemplates: () -> Unit,
    pendingConfirm: CalendarPendingConfirm?,
    onSetPendingConfirm: (CalendarPendingConfirm?) -> Unit,
    pendingRecurrencePrompt: PendingRecurrencePrompt?,
    onSetPendingRecurrencePrompt: (PendingRecurrencePrompt?) -> Unit,
    onOpenModuleSource: (CalendarTimelineEntry) -> Unit,
    onFeedback: (String) -> Unit,
    onRefresh: () -> Unit
) {
    var pendingConflictSave by remember { mutableStateOf<PendingEventConflictSave?>(null) }
    var attachmentRefresh by remember { mutableStateOf(0) }
    var pendingExportArgs by remember { mutableStateOf<ExportRangeArgs?>(null) }

    val schoolName = remember {
        featureRepo.getPreference("teacher_school").ifBlank {
            context.getSharedPreferences("exam_pdf_settings", Context.MODE_PRIVATE).getString("school_name", "").orEmpty()
        }
    }
    val teacherName = remember { featureRepo.getPreference("teacher_name") }

    fun computeExportData(type: CalendarPdfReportType, start: String, end: String): Triple<String, List<CalendarTimelineEntry>, Map<String, CalendarDayHolidaysSummary>> {
        val normStart = start.ifBlank { selectedDateShamsi }
        val normEnd = end.ifBlank { normStart }
        val entries = calendarRepo.getTimelineForRange(normStart, normEnd, includeAllClasses = true)
        val dates = PersianCalendarRecurrence.listDatesInRange(normStart, normEnd, maxDays = 65)
        val customHols = planningRepo.getCustomHolidays()
        val holMap = dates.associateWith { d -> planningRepo.getDayHolidaysSummary(d, customHols) }
        val title = when (type) {
            CalendarPdfReportType.DAILY -> "برنامه روزانه معلم ($normStart)"
            CalendarPdfReportType.WEEKLY -> "برنامه هفتگی معلم"
            CalendarPdfReportType.MONTHLY -> "گزارش ماهانه تقویم و برنامه‌ریزی"
            CalendarPdfReportType.DATE_RANGE -> "گزارش بازه تقویم معلم"
            CalendarPdfReportType.TASKS_LIST -> "فهرست کارها و پیگیری‌های معلم"
        }
        return Triple(title, entries, holMap)
    }

    var pendingPdfPreview by remember { mutableStateOf<PdfPreviewRequest?>(null) }

    val csvDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val args = pendingExportArgs ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching {
                val (_, entries, _) = computeExportData(args.type, args.start, args.end)
                CalendarPdfAndCsvExporter.exportTimelineCsv(context, uri, entries)
            }.onSuccess { onFeedback("فایل CSV جدول زمان‌بندی ذخیره شد.") }
                .onFailure { onFeedback(it.message ?: "خطا در ذخیره فایل CSV") }
        }
    }

    fun persistEventAndAttachments(
        record: CalendarEventRecord,
        scope: RecurrenceEditScope,
        occDate: String,
        configs: List<CalendarReminderConfigRecord>,
        uris: List<Uri>
    ) {
        val savedId = calendarRepo.saveEvent(record, scope, occDate, configs)
        uris.forEach { u ->
            runCatching {
                val imported = CalendarAttachmentsManager.importAttachment(context, savedId, u)
                calendarRepo.addAttachmentToEvent(savedId, imported)
            }
        }
        onDismissEventForm()
        pendingConflictSave = null
        onRefresh()
        onFeedback("رویداد «${record.title}» ذخیره شد.")
    }

    // 1. دیالوگ جزئیات یک آیتم تقویم
    detailEntry?.let { entry ->
        val attachments = remember(entry.uniqueKey, attachmentRefresh) {
            if (entry.sourceModule == CalendarSourceModule.EVENT) calendarRepo.getAttachmentsForEvent(entry.sourceId) else emptyList()
        }
        CalendarEntryDetailDialog(
            entry = entry,
            attachments = attachments,
            onDismiss = onDismissDetail,
            onToggleComplete = {
                calendarRepo.toggleTimelineCompletion(entry, !entry.completed)
                onDismissDetail()
                onRefresh()
                onFeedback(if (!entry.completed) "به‌عنوان انجام‌شده ثبت شد." else "دوباره به حالت باز برگشت.")
            },
            onEdit = when (entry.sourceModule) {
                CalendarSourceModule.EVENT -> {
                    {
                        val ev = calendarRepo.getEventById(entry.sourceId)
                        onDismissDetail()
                        if (ev != null) {
                            if (ev.recurrenceType != CalendarRecurrenceType.NONE.code) {
                                onSetPendingRecurrencePrompt(PendingRecurrencePrompt(entry, isDelete = false))
                            } else {
                                onOpenEventForm(ev, RecurrenceEditScope.ENTIRE_SERIES, entry.originalOccurrenceDateShamsi)
                            }
                        }
                    }
                }
                CalendarSourceModule.TASK -> {
                    {
                        val t = calendarRepo.getExtendedTasks().firstOrNull { it.id == entry.sourceId }
                        onDismissDetail()
                        if (t != null) onOpenTaskForm(t)
                    }
                }
                CalendarSourceModule.REMINDER -> {
                    {
                        val r = teacherRepo.getReminders(includeCompleted = true).firstOrNull { it.id == entry.sourceId }
                        onDismissDetail()
                        if (r != null) onOpenReminderForm(r, null)
                    }
                }
                else -> null
            },
            onDelete = when (entry.sourceModule) {
                CalendarSourceModule.EVENT -> {
                    {
                        val ev = calendarRepo.getEventById(entry.sourceId)
                        onDismissDetail()
                        if (ev != null) {
                            if (ev.recurrenceType != CalendarRecurrenceType.NONE.code) {
                                onSetPendingRecurrencePrompt(PendingRecurrencePrompt(entry, isDelete = true))
                            } else {
                                onSetPendingConfirm(CalendarPendingConfirm.DeleteSingleEvent(ev.id, ev.title))
                            }
                        }
                    }
                }
                CalendarSourceModule.REMINDER -> {
                    {
                        val r = teacherRepo.getReminders(includeCompleted = true).firstOrNull { it.id == entry.sourceId }
                        onDismissDetail()
                        if (r != null) onSetPendingConfirm(CalendarPendingConfirm.DeleteReminder(r))
                    }
                }
                CalendarSourceModule.TASK -> {
                    {
                        opsRepo.deleteTeacherTask(entry.sourceId)
                        onDismissDetail()
                        onRefresh()
                        onFeedback("کار حذف شد.")
                    }
                }
                else -> null
            },
            onPostpone = if (entry.sourceModule == CalendarSourceModule.TASK || entry.sourceModule == CalendarSourceModule.EVENT) {
                { onDismissDetail(); onOpenPostponeEntry(entry) }
            } else null,
            onOpenOriginalModule = if (entry.sourceModule !in setOf(CalendarSourceModule.EVENT, CalendarSourceModule.HOLIDAY, CalendarSourceModule.MILESTONE)) {
                { onDismissDetail(); onOpenModuleSource(entry) }
            } else null,
            onShareAttachment = { att ->
                runCatching { CalendarAttachmentsManager.shareAttachment(context, att) }
                    .onFailure { onFeedback(it.message ?: "بازکردن پیوست ناموفق بود.") }
            }
        )
    }

    // 2. دیالوگ دامنه تغییر/حذف برای رویدادهای تکرارشونده
    pendingRecurrencePrompt?.let { prompt ->
        RecurrenceScopeDialog(
            isDelete = prompt.isDelete,
            title = prompt.entry.title,
            onDismiss = { onSetPendingRecurrencePrompt(null) },
            onSelectScope = { scope ->
                onSetPendingRecurrencePrompt(null)
                if (prompt.isDelete) {
                    calendarRepo.skipOrDeleteEventOccurrence(prompt.entry.sourceId, prompt.entry.originalOccurrenceDateShamsi, scope)
                    onRefresh()
                    onFeedback("تغییر روی رویداد تکرارشونده اعمال شد.")
                } else {
                    val ev = calendarRepo.getEventById(prompt.entry.sourceId)
                    if (ev != null) {
                        val baseRecord = if (scope == RecurrenceEditScope.THIS_ONLY) {
                            ev.copy(startDateShamsi = prompt.entry.dateShamsi, startTime = prompt.entry.startTime, endTime = prompt.entry.endTime, location = prompt.entry.location, title = prompt.entry.title)
                        } else if (scope == RecurrenceEditScope.THIS_AND_FUTURE) {
                            ev.copy(startDateShamsi = prompt.entry.dateShamsi)
                        } else ev
                        onOpenEventForm(baseRecord, scope, prompt.entry.originalOccurrenceDateShamsi)
                    }
                }
            }
        )
    }

    // 3. فرم ثبت و ویرایش رویداد تقویم + بررسی تداخل
    editingEventState?.let { (existingEv, editScope) ->
        val existingConfigs = remember(existingEv?.id) {
            existingEv?.let { planningRepo.getReminderConfigs("event", it.id) }.orEmpty()
        }
        val existingAtts = remember(existingEv?.id, attachmentRefresh) {
            existingEv?.let { calendarRepo.getAttachmentsForEvent(it.id) }.orEmpty()
        }
        CalendarEventFormDialog(
            existing = existingEv,
            initialDateShamsi = existingEv?.startDateShamsi ?: selectedDateShamsi,
            categories = categories,
            classes = classes,
            studentsByClass = studentsByClass,
            initialReminderConfigs = existingConfigs,
            existingAttachments = existingAtts,
            academicYearTitle = activeAcademicYear.title,
            onDeleteAttachment = { att ->
                calendarRepo.deleteAttachment(att)
                attachmentRefresh++
                onFeedback("پیوست حذف شد.")
            },
            onDismiss = onDismissEventForm,
            onSubmit = { record, configs, pendingUris ->
                val conflicts = calendarRepo.checkEventConflicts(
                    eventId = existingEv?.id?.takeIf { it > 0L },
                    dateShamsi = record.startDateShamsi,
                    startTime = record.startTime,
                    endTime = record.endTime,
                    allDay = record.allDay
                )
                if (conflicts.isNotEmpty()) {
                    pendingConflictSave = PendingEventConflictSave(record, editScope, editingEventOccDate, configs, pendingUris, conflicts)
                } else {
                    persistEventAndAttachments(record, editScope, editingEventOccDate, configs, pendingUris)
                }
            }
        )
    }

    pendingConflictSave?.let { conflictSave ->
        ConflictWarningDialog(
            conflicts = conflictSave.conflicts,
            onReviewAndEdit = { pendingConflictSave = null },
            onSaveAnyway = {
                persistEventAndAttachments(conflictSave.record, conflictSave.scope, conflictSave.occurrenceDate, conflictSave.configs, conflictSave.pendingUris)
            }
        )
    }

    // 4. فرم کار روزانه معلم
    if (editingTaskState.first) {
        ExtendedTaskFormDialog(
            existing = editingTaskState.second,
            initialDateShamsi = editingTaskState.second?.dueDateShamsi ?: selectedDateShamsi,
            classes = classes,
            onDismiss = onDismissTaskForm,
            onSave = { id, title, details, prio, dueD, dueT, cat, clsId, subj, notes ->
                planningRepo.saveExtendedTask(id, title, details, prio, dueD, dueT, cat, clsId, subj, notes)
                onDismissTaskForm()
                onRefresh()
                onFeedback("کار «$title» ذخیره شد.")
            }
        )
    }

    // 5. فرم یادآور
    if (editingReminderState.first) {
        val (rem, prefillDate) = editingReminderState.second
        ModernReminderFormDialog(
            existing = rem,
            prefilledDateShamsi = prefillDate,
            onDismiss = onDismissReminderForm,
            onSave = { title, dueAt, desc, cat, repeatRule, priority ->
                if (rem == null) {
                    teacherRepo.addReminder(title, dueAt, desc, cat, repeatRule, priority)
                } else {
                    teacherRepo.updateReminder(rem.id, title, dueAt, desc, cat, repeatRule, priority)
                }
                val actionLabel = if (rem == null) "ثبت شد" else "به‌روزرسانی شد"
                val feedback = when {
                    dueAt <= System.currentTimeMillis() ->
                        "یادآور «$title» $actionLabel، اما زمان انتخاب‌شده گذشته است و اعلانی ارسال نمی‌شود."
                    !ReminderScheduler.areNotificationsFullyEnabled(context) ->
                        "یادآور «$title» $actionLabel، اما مجوز اعلان خاموش است؛ از بالای صفحه آن را فعال کنید."
                    !ReminderScheduler.canScheduleExactAlarmsIfApplicable(context) ->
                        "یادآور «$title» $actionLabel (برای دریافت سرِ دقیقه، «آلارم دقیق» را از بالای صفحه فعال کنید)."
                    else ->
                        "یادآور «$title» $actionLabel و اعلان دقیق آن زمان‌بندی شد."
                }
                onFeedback(feedback)
                onDismissReminderForm()
                onRefresh()
            }
        )
    }

    // 6. تعویق کار یا رویداد
    postponeEntryTarget?.let { entry ->
        PostponeDateDialog(
            itemTitle = entry.title,
            currentDateShamsi = entry.dateShamsi,
            onDismiss = onDismissPostponeEntry,
            onConfirmDate = { newDate ->
                if (entry.sourceModule == CalendarSourceModule.TASK) {
                    planningRepo.postponeTaskToDate(entry.sourceId, newDate)
                } else if (entry.sourceModule == CalendarSourceModule.EVENT) {
                    calendarRepo.getEventById(entry.sourceId)?.let { ev ->
                        val scope = if (ev.recurrenceType == CalendarRecurrenceType.NONE.code) RecurrenceEditScope.ENTIRE_SERIES else RecurrenceEditScope.THIS_ONLY
                        calendarRepo.saveEvent(ev.copy(startDateShamsi = newDate), scope, entry.originalOccurrenceDateShamsi)
                    }
                }
                onDismissPostponeEntry()
                onRefresh()
                onFeedback("مورد به تاریخ ${newDate.toPersianDigits()} منتقل شد.")
            }
        )
    }
    postponeTaskTarget?.let { task ->
        PostponeDateDialog(
            itemTitle = task.title,
            currentDateShamsi = task.dueDateShamsi,
            onDismiss = onDismissPostponeTask,
            onConfirmDate = { newDate ->
                planningRepo.postponeTaskToDate(task.id, newDate)
                onDismissPostponeTask()
                onRefresh()
                onFeedback("کار به تاریخ ${newDate.toPersianDigits()} منتقل شد.")
            }
        )
    }

    // 7. شخصی‌سازی تقویم و دسته‌بندی‌ها
    if (showPersonalization) {
        CalendarPersonalizationDialog(
            initialPrefs = prefs,
            categories = categories,
            onSavePrefs = { newPrefs ->
                planningRepo.savePersonalizationPrefs(newPrefs)
                onDismissPersonalization()
                onRefresh()
                onFeedback("تنظیمات شخصی‌سازی ذخیره شد.")
            },
            onUpdateCategoryColor = { id, hex -> planningRepo.updateCategoryColor(id, hex); onRefresh() },
            onAddCategory = { title, hex -> planningRepo.saveCategory(null, title, hex); onRefresh() },
            onDeleteCategory = { id -> planningRepo.deleteCategory(id); onRefresh() },
            onDismiss = onDismissPersonalization
        )
    }

    // 8. خروجی PDF، چاپ و CSV
    if (showExportDialog) {
        val (mStart, mEnd) = PersianCalendarRecurrence.monthBounds(monthYear, monthZeroBased + 1)
        CalendarExportAndPrintDialog(
            initialType = CalendarPdfReportType.MONTHLY,
            initialStartShamsi = mStart,
            initialEndShamsi = mEnd,
            onBuildPreviewFile = { rt, s, e ->
                val (title, entries, holMap) = computeExportData(rt, s, e)
                val rev = if (rt == CalendarPdfReportType.MONTHLY) calendarRepo.computeMonthlyReview(monthYear, monthZeroBased + 1, null) else null
                CalendarPdfAndCsvExporter.createPreviewPdfFile(context, rt, title, "${entries.size.toPersianDigits()} مورد", s, e, entries, holMap, rev, schoolName, teacherName, activeAcademicYear.title)
            },
            onExportPdfToUri = { rt, s, e ->
                val (title, entries, holMap) = computeExportData(rt, s, e)
                val monthlyRev = if (rt == CalendarPdfReportType.MONTHLY) {
                    calendarRepo.computeMonthlyReview(monthYear, monthZeroBased + 1, null)
                } else null
                pendingPdfPreview = PdfPreviewRequest(
                    title = title,
                    suggestedFileName = "moalemyar_calendar_${s.replace('/', '-')}.pdf",
                    badgeText = "تقویم آموزشی",
                    successMessage = "فایل PDF تقویم ذخیره شد."
                ) { ctx, uri ->
                    CalendarPdfAndCsvExporter.exportSchedulePdf(
                        context = ctx,
                        destination = uri,
                        reportType = rt,
                        title = title,
                        subtitle = "${entries.size.toPersianDigits()} مورد در برنامه",
                        rangeStartShamsi = s,
                        rangeEndShamsi = e,
                        entries = entries,
                        holidaysByDate = holMap,
                        monthlyReview = monthlyRev,
                        schoolName = schoolName,
                        teacherName = teacherName,
                        academicYearTitle = activeAcademicYear.title
                    )
                }
            },
            onExportCsvToUri = { rt, s, e ->
                pendingExportArgs = ExportRangeArgs(rt, s, e)
                csvDocLauncher.launch("moalemyar_calendar_${s.replace('/', '-')}.csv")
            },
            onSharePdfFile = { file, subj -> CalendarPdfAndCsvExporter.shareCachePdfFile(context, file, subj) },
            onDismiss = onDismissExport
        )
    }

    // 9. دیالوگ‌های سال تحصیلی، اهداف، تعطیلات و الگوهای هفتگی
    if (editingYearDialog.first) {
        val yr = editingYearDialog.second
        AcademicYearDialog(yr, "${monthYear}/07/01", "${monthYear + 1}/03/31", onDismissYearDialog) { rec ->
            planningRepo.saveAcademicYear(rec)
            onDismissYearDialog()
            onRefresh()
            onFeedback("سال تحصیلی ذخیره شد.")
        }
    }
    if (milestoneDialogState.first) {
        AcademicMilestoneDialog(
            existing = milestoneDialogState.second,
            academicYearId = activeAcademicYear.id,
            defaultGoalType = milestoneDialogState.third,
            defaultMonthIndex = if (milestoneDialogState.third == "monthly") monthZeroBased + 1 else 0,
            defaultWeekStart = if (milestoneDialogState.third == "weekly") weekStartShamsi else "",
            defaultDateShamsi = selectedDateShamsi,
            onDismiss = onDismissMilestoneDialog
        ) { rec ->
            planningRepo.saveAcademicMilestone(rec)
            onDismissMilestoneDialog()
            onRefresh()
            onFeedback("هدف با موفقیت ثبت شد.")
        }
    }
    if (holidayDialogState.first) {
        CustomHolidayDialog(holidayDialogState.second, selectedDateShamsi, onDismissHolidayDialog) { rec ->
            planningRepo.saveCustomHoliday(rec)
            onDismissHolidayDialog()
            onRefresh()
            onFeedback("تاریخ/تعطیلی در تقویم ذخیره شد.")
        }
    }
    if (showTemplatesDialog) {
        WeeklyTemplateManagerDialog(
            templates = templates,
            onSaveCurrentWeekAsTemplate = { title, desc ->
                runCatching { planningRepo.saveWeeklyTemplateFromEntries(title, desc, weekStartShamsi, weekEntries) }
                    .onSuccess { onRefresh(); onFeedback("الگوی هفتگی «$title» ذخیره شد.") }
                    .onFailure { onFeedback(it.message ?: "خطا در ذخیره الگو") }
            },
            onApplyTemplate = { tplId ->
                val count = planningRepo.applyWeeklyTemplateToWeek(tplId, weekStartShamsi)
                onDismissTemplates()
                onRefresh()
                onFeedback("${count.toPersianDigits()} مورد از الگو به هفته ${weekStartShamsi.toPersianDigits()}..${weekEndShamsi.toPersianDigits()} اضافه شد.")
            },
            onDeleteTemplate = { tplId -> planningRepo.deleteWeeklyTemplate(tplId); onRefresh() },
            onDismiss = onDismissTemplates
        )
    }

    // 10. تأییدیه‌های حذف
    pendingConfirm?.let { confirm ->
        val (texts, action) = when (confirm) {
            is CalendarPendingConfirm.DeleteReminder -> Triple("حذف یادآور", "آیا از حذف «${confirm.rem.title}» مطمئن هستید؟", "حذف") to {
                teacherRepo.deleteReminder(confirm.rem.id); onFeedback("یادآور حذف شد.")
            }
            is CalendarPendingConfirm.ClearCompletedReminders -> Triple("پاک‌سازی یادآورهای انجام‌شده", "همه ${confirm.count.toPersianDigits()} یادآور تکمیل‌شده حذف شوند؟", "پاک‌سازی") to {
                val n = teacherRepo.deleteCompletedReminders(); onFeedback("${n.toPersianDigits()} یادآور پاک‌سازی شد.")
            }
            is CalendarPendingConfirm.DeleteHoliday -> Triple("حذف تعطیلی / تاریخ مهم", "آیا «${confirm.holiday.title}» حذف شود؟", "حذف") to {
                planningRepo.deleteCustomHoliday(confirm.holiday.id); onFeedback("حذف شد.")
            }
            is CalendarPendingConfirm.DeleteMilestone -> Triple("حذف هدف / نقطه عطف", "آیا «${confirm.milestone.title}» حذف شود؟", "حذف") to {
                planningRepo.deleteMilestone(confirm.milestone.id); onFeedback("هدف حذف شد.")
            }
            is CalendarPendingConfirm.DeleteSingleEvent -> Triple("حذف رویداد", "آیا رویداد «${confirm.title}» برای همیشه حذف شود؟", "حذف") to {
                calendarRepo.deleteEventCompletely(confirm.eventId); onFeedback("رویداد حذف شد.")
            }
        }
        val (titleTxt, msgTxt, btnLabel) = texts
        AlertDialog(
            onDismissRequest = { onSetPendingConfirm(null) },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text(titleTxt, fontWeight = FontWeight.Bold) },
            text = { Text(msgTxt) },
            confirmButton = {
                Button(
                    onClick = { action(); onSetPendingConfirm(null); onRefresh() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828), contentColor = Color.White),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text(btnLabel, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { onSetPendingConfirm(null) }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("انصراف", color = MoalemYarColors.Ivory)
                }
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
