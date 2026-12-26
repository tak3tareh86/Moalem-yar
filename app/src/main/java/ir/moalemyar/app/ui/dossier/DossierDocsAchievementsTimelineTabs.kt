package ir.moalemyar.app.ui.dossier

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import ir.moalemyar.app.data.local.FieldPresetOptions
import ir.moalemyar.app.data.local.ImportedAttachmentResult
import ir.moalemyar.app.data.local.StudentAchievementRecord
import ir.moalemyar.app.data.local.StudentComprehensiveDossier
import ir.moalemyar.app.data.local.StudentDocumentRecord
import ir.moalemyar.app.data.local.StudentDossierAttachments
import ir.moalemyar.app.data.local.StudentDossierNoteRecord
import ir.moalemyar.app.data.local.StudentDossierPresets
import ir.moalemyar.app.ui.home.DigitalCertificateDialog
import ir.moalemyar.app.ui.home.EditableDropdownField
import ir.moalemyar.app.ui.home.ModernSearchField
import ir.moalemyar.app.ui.home.ModernSubSegmentedToggle
import ir.moalemyar.app.ui.home.PersianDatePickerField
import ir.moalemyar.app.ui.home.myClassFieldColors
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits

@Composable
internal fun DossierDocumentsTab(
    dossier: StudentComprehensiveDossier,
    schoolName: String,
    todayShamsi: String,
    onAddDocument: (title: String, category: String, description: String, imported: ImportedAttachmentResult) -> Unit,
    onDeleteDocument: (StudentDocumentRecord) -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    DossierFlagSecureEffect(enabled = true)

    var categoryFilter by remember { mutableStateOf("همه") }
    var pendingPickedUris by remember { mutableStateOf<List<Uri>?>(null) }
    var pendingIsMultiScan by remember { mutableStateOf(false) }
    var viewingDocument by remember { mutableStateOf<StudentDocumentRecord?>(null) }
    var deletingDocument by remember { mutableStateOf<StudentDocumentRecord?>(null) }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            pendingPickedUris = listOf(uri)
            pendingIsMultiScan = false
        }
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            pendingPickedUris = listOf(uri)
            pendingIsMultiScan = false
        }
    }
    val multiScanPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        if (uris.isNotEmpty()) {
            pendingPickedUris = uris
            pendingIsMultiScan = true
        }
    }

    val visibleDocs = remember(dossier.documents, categoryFilter) {
        if (categoryFilter == "همه") dossier.documents else dossier.documents.filter { it.category == categoryFilter }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DossierSectionCard(
            title = "افزودن مدرک و پیوست دانش‌آموز",
            subtitle = "فایل‌ها در فضای اختصاصی و ایزوله پرونده دانش‌آموز (جدا از گاوصندوق معلم) ذخیره می‌شوند."
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                    shape = RoundedCornerShape(11.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dossier_import_pdf_btn")
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("فایل PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dossier_import_photo_btn")
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("تصویر مدرک", color = MoalemYarColors.ForestDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Button(
                onClick = { multiScanPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("dossier_scan_images_pdf_btn")
            ) {
                Icon(Icons.Default.DocumentScanner, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.size(5.dp))
                Text("اسکن چند تصویر و تبدیل خودکار به PDF", fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (listOf("همه") + StudentDossierPresets.documentCategories).forEach { cat ->
                val picked = categoryFilter == cat
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.ForestDeep.copy(alpha = 0.8f))
                        .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(11.dp))
                        .clickable { categoryFilter = cat }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(cat, color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (visibleDocs.isEmpty()) {
            DossierEmptyState(
                title = "هنوز مدرکی پیوست نشده است",
                description = "فرم‌های ثبت‌نام، مدارک هویتی، رضایت‌نامه‌ها، کارنامه‌های قبلی یا نمونه‌کارها را اینجا ذخیره کنید."
            )
        } else {
            visibleDocs.forEach { doc ->
                val isPdf = doc.mimeType.contains("pdf", true) || doc.fileName.endsWith(".pdf", true)
                val storedFile = StudentDossierAttachments.resolveStoredFile(context, doc.filePath)
                DossierSectionCard(
                    title = doc.title,
                    subtitle = "${doc.category} • ${StudentDossierAttachments.formatReadableSize(doc.sizeBytes)}".toPersianDigits(),
                    trailingContent = {
                        IconButton(onClick = { deletingDocument = doc }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف مدرک", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                ) {
                    if (doc.description.isNotBlank()) {
                        Text(doc.description, color = MoalemYarColors.Ink, fontSize = 11.sp)
                    }
                    Text("نام فایل: ${doc.fileName}", color = MoalemYarColors.MutedInk, fontSize = 10.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { viewingDocument = doc },
                            enabled = storedFile != null,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("مشاهده", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        if (isPdf && storedFile != null) {
                            OutlinedButton(
                                onClick = {
                                    runCatching { StudentDossierAttachments.printStoredPdf(context, storedFile, doc.title) }
                                        .onFailure { onFeedback(it.message ?: "خطا در چاپ مدرک") }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(0.9f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Print, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("چاپ", color = MoalemYarColors.ForestDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching { StudentDossierAttachments.shareDocument(context, doc) }
                                    .onFailure { onFeedback(it.message ?: "خطا در اشتراک‌گذاری مدرک") }
                            },
                            enabled = storedFile != null,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(0.9f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("ارسال", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    pendingPickedUris?.let { uris ->
        DocumentMetaDialog(
            isMultiScan = pendingIsMultiScan,
            fileCount = uris.size,
            onDismiss = { pendingPickedUris = null },
            onSave = { title, category, desc ->
                runCatching {
                    val imported = if (pendingIsMultiScan || uris.size > 1) {
                        StudentDossierAttachments.convertImagesToStoredPdf(
                            context = context,
                            studentId = dossier.identity.studentId,
                            imageUris = uris,
                            docTitle = title,
                            schoolName = schoolName,
                            classTitle = dossier.currentClass.title,
                            dateShamsi = todayShamsi
                        )
                    } else {
                        StudentDossierAttachments.importDocumentWithMime(
                            context = context,
                            studentId = dossier.identity.studentId,
                            sourceUri = uris.first()
                        )
                    }
                    onAddDocument(title, category, desc, imported)
                }.onFailure {
                    onFeedback(it.message ?: "ذخیره فایل مدرک ناموفق بود.")
                }
                pendingPickedUris = null
            }
        )
    }

    viewingDocument?.let { doc ->
        DossierAttachmentViewerDialog(
            document = doc,
            onShare = {
                runCatching { StudentDossierAttachments.shareDocument(context, doc) }
                    .onFailure { onFeedback(it.message ?: "خطا در اشتراک‌گذاری") }
            },
            onPrintPdf = { file ->
                runCatching { StudentDossierAttachments.printStoredPdf(context, file, doc.title) }
                    .onFailure { onFeedback(it.message ?: "خطا در چاپ") }
            },
            onDismiss = { viewingDocument = null }
        )
    }

    deletingDocument?.let { doc ->
        AlertDialog(
            onDismissRequest = { deletingDocument = null },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("حذف مدرک پیوست", fontWeight = FontWeight.Bold) },
            text = { Text("آیا از حذف کامل مدرک «${doc.title}» از پرونده و حافظه داخلی مطمئن هستید؟") },
            confirmButton = {
                Button(
                    onClick = { onDeleteDocument(doc); deletingDocument = null },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MoalemYarColors.OnDark)
                ) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { deletingDocument = null }) { Text("انصراف", color = MoalemYarColors.Ivory) }
            }
        )
    }
}

@Composable
private fun DocumentMetaDialog(
    isMultiScan: Boolean,
    fileCount: Int,
    onDismiss: () -> Unit,
    onSave: (title: String, category: String, description: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(StudentDossierPresets.documentCategories.first()) }
    var description by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Text(
                if (isMultiScan) "تبدیل ${fileCount.toPersianDigits()} تصویر به PDF" else "مشخصات مدرک جدید",
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; err = null },
                    label = { Text("عنوان مدرک *") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                EditableDropdownField(
                    value = category,
                    onValueChange = { category = it },
                    label = "دسته‌بندی",
                    options = StudentDossierPresets.documentCategories,
                    horizontalScrollMenu = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("توضیح مختصر (اختیاری)") },
                    minLines = 2,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                err?.let { Text(it, color = MoalemYarColors.Gold, fontSize = 11.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) err = "عنوان مدرک الزامی است."
                    else onSave(title.trim(), category.trim(), description.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("ذخیره در پرونده", fontWeight = FontWeight.ExtraBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
internal fun DossierCommunicationTab(
    dossier: StudentComprehensiveDossier,
    todayShamsi: String,
    preselectedGuardianId: Long?,
    onClearPreselectedGuardian: () -> Unit,
    onAddCommunicationLog: (
        guardianId: Long?,
        contactName: String,
        method: String,
        subject: String,
        details: String,
        agreement: String,
        happenedDateShamsi: String,
        followUpDate: String,
        status: String
    ) -> Unit,
    onOpenParentsModule: () -> Unit
) {
    var showAddDialog by remember(preselectedGuardianId) { mutableStateOf(preselectedGuardianId != null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { showAddDialog = true },
                shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.weight(1.2f).heightIn(min = 48.dp).testTag("dossier_add_comm_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.size(4.dp))
                Text("ثبت ارتباط جدید", fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp)
            }
            OutlinedButton(
                onClick = onOpenParentsModule,
                shape = RoundedCornerShape(13.dp),
                border = BorderStroke(1.dp, MoalemYarColors.Gold),
                modifier = Modifier.weight(0.9f).heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.OpenInNew, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(15.dp))
                Spacer(Modifier.size(4.dp))
                Text("بخش اولیا", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (dossier.baseDossier.communicationLogs.isEmpty()) {
            DossierEmptyState(
                title = "هنوز ارتباطی با اولیای این دانش‌آموز ثبت نشده است",
                description = "تمام تماس‌ها، جلسات و مصوبات این دانش‌آموز به‌صورت مستقیم با بخش «اولیا» در منوی بیشتر همگام هستند.",
                actionLabel = "ثبت اولین ارتباط",
                onAction = { showAddDialog = true }
            )
        } else {
            dossier.baseDossier.communicationLogs.forEach { log ->
                DossierSectionCard(
                    title = log.subject,
                    subtitle = listOfNotNull(
                        log.contactName.ifBlank { null },
                        when (log.method) { "phone" -> "تلفنی"; "message" -> "پیام"; else -> "حضوری" },
                        log.happenedDateShamsi.ifBlank { null }?.toPersianDigits()
                    ).joinToString(" • ")
                ) {
                    DossierBadgePill(
                        text = when (log.status) {
                            "follow_up" -> "نیازمند پیگیری"
                            "resolved" -> "انجام‌شده"
                            else -> "ثبت‌شده"
                        }
                    )
                    if (log.details.isNotBlank()) Text("خلاصه: ${log.details}", color = MoalemYarColors.Ink, fontSize = 11.5.sp)
                    if (log.agreement.isNotBlank()) Text("توافق / مصوبه: ${log.agreement}", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    if (log.followUpDateShamsi.isNotBlank()) Text("موعد پیگیری: ${log.followUpDateShamsi.toPersianDigits()}", color = MoalemYarColors.MutedInk, fontSize = 10.5.sp)
                }
            }
        }
    }

    if (showAddDialog) {
        val initG = dossier.guardians.firstOrNull { it.id == preselectedGuardianId }
            ?: dossier.guardians.firstOrNull { it.isPrimary }
            ?: dossier.guardians.firstOrNull()
        var selectedGId by remember(preselectedGuardianId) { mutableStateOf(initG?.id) }
        var contactName by remember(preselectedGuardianId) { mutableStateOf(initG?.fullName ?: dossier.identity.parentName) }
        var method by remember { mutableStateOf("phone") }
        var subject by remember { mutableStateOf("") }
        var details by remember { mutableStateOf("") }
        var agreement by remember { mutableStateOf("") }
        var happenedDate by remember { mutableStateOf(todayShamsi) }
        var followUpDate by remember { mutableStateOf("") }
        var status by remember { mutableStateOf("logged") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false; onClearPreselectedGuardian() },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("ثبت ارتباط با ولی دانش‌آموز", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (dossier.guardians.isNotEmpty()) {
                        Text("انتخاب ولی مرتبط:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            dossier.guardians.forEach { g ->
                                val picked = selectedGId == g.id
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (picked) MoalemYarColors.Gold else MoalemYarColors.Forest)
                                        .clickable {
                                            selectedGId = g.id
                                            contactName = g.fullName
                                        }
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${g.fullName} (${g.relationship})", color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    ModernSubSegmentedToggle(
                        options = listOf("حضوری", "تلفنی", "پیام"),
                        selectedIndex = when (method) { "phone" -> 1; "message" -> 2; else -> 0 },
                        onSelect = { method = when (it) { 1 -> "phone"; 2 -> "message"; else -> "in_person" } }
                    )
                    EditableDropdownField(
                        value = subject,
                        onValueChange = { subject = it; err = null },
                        label = "موضوع ارتباط *",
                        options = FieldPresetOptions.communicationSubjectPresets,
                        horizontalScrollMenu = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = contactName, onValueChange = { contactName = it }, label = { Text("نام ولی / مخاطب") }, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("خلاصه گفتگو") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = agreement, onValueChange = { agreement = it }, label = { Text("توافق و تصمیم اتخاذشده") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PersianDatePickerField(
                            value = happenedDate,
                            onValueChange = { happenedDate = it },
                            label = "تاریخ ارتباط",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        PersianDatePickerField(
                            value = followUpDate,
                            onValueChange = { followUpDate = it },
                            label = "موعد پیگیری",
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    ModernSubSegmentedToggle(
                        options = listOf("ثبت‌شده", "نیازمند پیگیری", "انجام‌شده"),
                        selectedIndex = when (status) { "follow_up" -> 1; "resolved" -> 2; else -> 0 },
                        onSelect = { status = when (it) { 1 -> "follow_up"; 2 -> "resolved"; else -> "logged" } }
                    )
                    err?.let { Text(it, color = MoalemYarColors.Gold, fontSize = 11.sp) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (subject.isBlank()) err = "موضوع ارتباط الزامی است."
                        else {
                            onAddCommunicationLog(selectedGId, contactName, method, subject, details, agreement, happenedDate, followUpDate, status)
                            showAddDialog = false
                            onClearPreselectedGuardian()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("ثبت", fontWeight = FontWeight.ExtraBold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false; onClearPreselectedGuardian() }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("انصراف", color = MoalemYarColors.Ivory)
                }
            }
        )
    }
}

@Composable
internal fun DossierAchievementsTab(
    dossier: StudentComprehensiveDossier,
    schoolName: String,
    teacherName: String,
    todayShamsi: String,
    onAwardStarClick: () -> Unit,
    onSaveAchievement: (StudentAchievementRecord) -> Unit,
    onDeleteAchievement: (Long) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<StudentAchievementRecord?>(null) }
    var showCertDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DossierSectionCard(
            title = "جایگاه کلاسی و ستاره‌های تشویقی",
            subtitle = "ستاره‌ها: ${dossier.starCount.toPersianDigits()} • گروه: ${dossier.groupTitle.ifBlank { "—" }} • صندلی: ${dossier.seatLabel.ifBlank { "—" }}"
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onAwardStarClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("اعطای ستاره", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
                OutlinedButton(
                    onClick = { showCertDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("لوح تقدیر PDF", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Button(
            onClick = { editing = null; showAddDialog = true },
            shape = RoundedCornerShape(13.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("dossier_add_achievement_btn")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.size(5.dp))
            Text("ثبت افتخار، مسابقه یا مسئولیت کلاسی", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
        }

        if (dossier.achievements.isEmpty()) {
            DossierEmptyState(
                title = "افتخاری ثبت نشده است",
                description = "موفقیت‌های علمی، قرآنی، هنری، ورزشی، نماینده کلاس یا انتظامات را اینجا ثبت کنید."
            )
        } else {
            dossier.achievements.forEach { ac ->
                DossierSectionCard(
                    title = ac.title,
                    subtitle = "${ac.category} • ${ac.dateShamsi.toPersianDigits()}",
                    trailingContent = {
                        Row {
                            IconButton(onClick = { editing = ac; showAddDialog = true }) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش", tint = MoalemYarColors.Emerald)
                            }
                            IconButton(onClick = { onDeleteAchievement(ac.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                ) {
                    if (ac.issuingOrg.isNotBlank()) Text("مرجع / صادرکننده: ${ac.issuingOrg}", color = MoalemYarColors.ForestDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    if (ac.description.isNotBlank()) Text(ac.description, color = MoalemYarColors.Ink, fontSize = 11.5.sp)
                    if (ac.teacherNotes.isNotBlank()) Text("یادداشت: ${ac.teacherNotes}", color = MoalemYarColors.MutedInk, fontSize = 10.5.sp)
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember(editing) { mutableStateOf(editing?.title.orEmpty()) }
        var category by remember(editing) { mutableStateOf(editing?.category?.ifBlank { StudentDossierPresets.achievementCategories.first() } ?: StudentDossierPresets.achievementCategories.first()) }
        var dateShamsi by remember(editing) { mutableStateOf(editing?.dateShamsi?.ifBlank { todayShamsi } ?: todayShamsi) }
        var issuingOrg by remember(editing) { mutableStateOf(editing?.issuingOrg.orEmpty()) }
        var description by remember(editing) { mutableStateOf(editing?.description.orEmpty()) }
        var teacherNotes by remember(editing) { mutableStateOf(editing?.teacherNotes.orEmpty()) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false; editing = null },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text(if (editing == null) "ثبت افتخار یا مسئولیت" else "ویرایش افتخار", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it; err = null }, label = { Text("عنوان افتخار / مسئولیت *") }, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                    EditableDropdownField(value = category, onValueChange = { category = it }, label = "حوزه", options = StudentDossierPresets.achievementCategories, horizontalScrollMenu = true, modifier = Modifier.fillMaxWidth())
                    PersianDatePickerField(value = dateShamsi, onValueChange = { dateShamsi = it }, label = "تاریخ ثبت", modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = issuingOrg, onValueChange = { issuingOrg = it }, label = { Text("مرجع اعطاکننده / مدرسه") }, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("شرح") }, minLines = 2, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = teacherNotes, onValueChange = { teacherNotes = it }, label = { Text("توضیح معلم") }, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                    err?.let { Text(it, color = MoalemYarColors.Gold, fontSize = 11.sp) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isBlank()) err = "عنوان الزامی است."
                        else {
                            onSaveAchievement(
                                StudentAchievementRecord(
                                    id = editing?.id ?: 0L,
                                    studentId = dossier.identity.studentId,
                                    title = title,
                                    category = category,
                                    dateShamsi = dateShamsi,
                                    description = description,
                                    issuingOrg = issuingOrg,
                                    attachmentDocId = editing?.attachmentDocId,
                                    teacherNotes = teacherNotes,
                                    createdAt = editing?.createdAt ?: 0L
                                )
                            )
                            showAddDialog = false
                            editing = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("ذخیره", fontWeight = FontWeight.ExtraBold) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false; editing = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("انصراف", color = MoalemYarColors.Ivory)
                }
            }
        )
    }

    if (showCertDialog) {
        val stu = dossier.baseDossier.student
        DigitalCertificateDialog(
            students = listOf(stu),
            selectedStudentInitial = stu,
            classTitle = dossier.currentClass.title,
            teacherName = teacherName,
            schoolName = schoolName,
            todayShamsi = todayShamsi,
            onDismiss = { showCertDialog = false }
        )
    }
}

@Composable
internal fun DossierTimelineTab(dossier: StudentComprehensiveDossier) {
    var query by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf("همه") }
    val categories = remember(dossier.timeline) {
        (listOf("همه") + dossier.timeline.map { it.category }.distinct())
    }
    val visible = remember(dossier.timeline, query, categoryFilter) {
        val q = query.trim().lowercase()
        dossier.timeline.filter { item ->
            val catOk = categoryFilter == "همه" || item.category == categoryFilter
            val qOk = q.isEmpty() || item.title.lowercase().contains(q) || item.subtitle.lowercase().contains(q)
            catOk && qOk
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ModernSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = "جستجو در رویدادهای خط زمانی دانش‌آموز..."
        )
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            categories.forEach { cat ->
                val picked = categoryFilter == cat
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (picked) MoalemYarColors.Emerald else MoalemYarColors.ForestDeep.copy(alpha = 0.8f))
                        .border(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(11.dp))
                        .clickable { categoryFilter = cat }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(cat, color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        if (visible.isEmpty()) {
            DossierEmptyState(
                title = "رویدادی در خط زمانی یافت نشد",
                description = "سوابق ثبت‌نام، حضوروغیاب، آزمون‌ها، ارزشیابی‌ها، رفتار و ارتباط با اولیا به‌صورت خودکار در اینجا مرتب می‌شوند."
            )
        } else {
            visible.forEach { ev ->
                DossierSectionCard(
                    title = ev.title,
                    subtitle = "${ev.category} • ${ev.dateShamsi.ifBlank { "—" }.toPersianDigits()}",
                    trailingContent = { DossierBadgePill(ev.badge) }
                ) {
                    if (ev.subtitle.isNotBlank()) {
                        Text(ev.subtitle, color = MoalemYarColors.Ink, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
internal fun DossierNotesTab(
    dossier: StudentComprehensiveDossier,
    todayShamsi: String,
    onSaveNote: (StudentDossierNoteRecord) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onConvertToReminder: (StudentDossierNoteRecord) -> Unit
) {
    var revealSensitiveIds by remember { mutableStateOf(setOf<Long>()) }
    DossierFlagSecureEffect(enabled = revealSensitiveIds.isNotEmpty())

    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<StudentDossierNoteRecord?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = { editing = null; showDialog = true },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("dossier_add_note_btn")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(5.dp))
            Text("افزودن یادداشت یا مورد پیگیری معلم", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
        }

        if (dossier.notes.isEmpty()) {
            DossierEmptyState(
                title = "یادداشتی ثبت نشده است",
                description = "یادداشت‌های خصوصی معلم، پیگیری‌های آموزشی و یادآورهای مخصوص این دانش‌آموز را اینجا نگه‌داری کنید.",
                actionLabel = "ثبت اولین یادداشت",
                onAction = { editing = null; showDialog = true }
            )
        } else {
            dossier.notes.forEach { n ->
                val isHiddenSensitive = n.isSensitive && !revealSensitiveIds.contains(n.id)
                DossierSectionCard(
                    title = n.title,
                    subtitle = "${n.category} • ${n.dateShamsi.toPersianDigits()}",
                    trailingContent = {
                        Row {
                            IconButton(onClick = { editing = n; showDialog = true }) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش یادداشت", tint = MoalemYarColors.Emerald)
                            }
                            IconButton(onClick = { onDeleteNote(n.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف یادداشت", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val prioLabel = when (n.priority) { "high" -> "اولویت بالا"; "low" -> "عادی/کم"; else -> "متوسط" }
                        DossierBadgePill(prioLabel)
                        if (n.isSensitive) {
                            DossierBadgePill(
                                text = "محرمانه",
                                backgroundColor = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    if (isHiddenSensitive) {
                        OutlinedButton(
                            onClick = { revealSensitiveIds = revealSensitiveIds + n.id },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(5.dp))
                            Text("نمایش متن محرمانه", color = MaterialTheme.colorScheme.error, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        if (n.content.isNotBlank()) Text(n.content, color = MoalemYarColors.Ink, fontSize = 11.5.sp)
                    }
                    if (n.followUpDate.isNotBlank()) {
                        Text("موعد پیگیری: ${n.followUpDate.toPersianDigits()}", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { onConvertToReminder(n) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("dossier_note_to_reminder_${n.id}")
                    ) {
                        Icon(Icons.Default.AlarmAdd, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("تبدیل به یادآور در بخش یادآورها", color = MoalemYarColors.ForestDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showDialog) {
        var title by remember(editing) { mutableStateOf(editing?.title.orEmpty()) }
        var category by remember(editing) { mutableStateOf(editing?.category?.ifBlank { StudentDossierPresets.noteCategories.first() } ?: StudentDossierPresets.noteCategories.first()) }
        var priority by remember(editing) { mutableStateOf(editing?.priority?.ifBlank { "normal" } ?: "normal") }
        var dateShamsi by remember(editing) { mutableStateOf(editing?.dateShamsi?.ifBlank { todayShamsi } ?: todayShamsi) }
        var followUpDate by remember(editing) { mutableStateOf(editing?.followUpDate.orEmpty()) }
        var isSensitive by remember(editing) { mutableStateOf(editing?.isSensitive ?: false) }
        var content by remember(editing) { mutableStateOf(editing?.content.orEmpty()) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showDialog = false; editing = null },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text(if (editing == null) "ثبت یادداشت معلم" else "ویرایش یادداشت", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it; err = null }, label = { Text("عنوان یادداشت *") }, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                    EditableDropdownField(value = category, onValueChange = { category = it }, label = "دسته‌بندی", options = StudentDossierPresets.noteCategories, horizontalScrollMenu = true, modifier = Modifier.fillMaxWidth())
                    ModernSubSegmentedToggle(
                        options = listOf("عادی", "متوسط", "فوری/مهم"),
                        selectedIndex = when (priority) { "low" -> 0; "high" -> 2; else -> 1 },
                        onSelect = { priority = when (it) { 0 -> "low"; 2 -> "high"; else -> "normal" } }
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PersianDatePickerField(value = dateShamsi, onValueChange = { dateShamsi = it }, label = "تاریخ ثبت", modifier = Modifier.weight(1f))
                        PersianDatePickerField(value = followUpDate, onValueChange = { followUpDate = it }, label = "تاریخ پیگیری", modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("متن یادداشت") }, minLines = 3, colors = myClassFieldColors(), modifier = Modifier.fillMaxWidth())
                    Row(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { isSensitive = !isSensitive },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isSensitive,
                            onCheckedChange = { isSensitive = it },
                            colors = CheckboxDefaults.colors(checkedColor = MoalemYarColors.Gold, checkmarkColor = MoalemYarColors.ForestDeep)
                        )
                        Text("یادداشت محرمانه (در گزارش PDF چاپ نشود)", fontSize = 11.5.sp, color = MoalemYarColors.Ivory)
                    }
                    err?.let { Text(it, color = MoalemYarColors.Gold, fontSize = 11.sp) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isBlank()) err = "عنوان یادداشت الزامی است."
                        else {
                            onSaveNote(
                                StudentDossierNoteRecord(
                                    id = editing?.id ?: 0L,
                                    studentId = dossier.identity.studentId,
                                    title = title,
                                    content = content,
                                    dateShamsi = dateShamsi,
                                    category = category,
                                    priority = priority,
                                    followUpDate = followUpDate,
                                    isSensitive = isSensitive,
                                    createdAt = editing?.createdAt ?: 0L,
                                    updatedAt = System.currentTimeMillis()
                                )
                            )
                            showDialog = false
                            editing = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("ذخیره", fontWeight = FontWeight.ExtraBold) }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false; editing = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("انصراف", color = MoalemYarColors.Ivory)
                }
            }
        )
    }
}
