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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.StudentComprehensiveDossier
import ir.moalemyar.app.data.local.StudentDossierPresets
import ir.moalemyar.app.data.local.StudentGuardianRecord
import ir.moalemyar.app.data.local.StudentHealthProfile
import ir.moalemyar.app.ui.home.EditableDropdownField
import ir.moalemyar.app.ui.home.InlineDropdownChipTray
import ir.moalemyar.app.ui.home.lightCardFieldColors
import ir.moalemyar.app.ui.home.myClassFieldColors
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits

@Composable
internal fun DossierGuardiansTab(
    dossier: StudentComprehensiveDossier,
    onSaveGuardian: (
        id: Long?,
        fullName: String,
        relationship: String,
        isPrimary: Boolean,
        mobilePhone: String,
        altPhone: String,
        homeWorkPhone: String,
        occupation: String,
        address: String,
        preferredContactMethod: String,
        isEmergencyContact: Boolean,
        notes: String
    ) -> Unit,
    onDeleteGuardian: (StudentGuardianRecord) -> Unit,
    onCallPhone: (String) -> Unit,
    onSmsPhone: (String, String) -> Unit,
    onLogCommWithGuardian: (StudentGuardianRecord) -> Unit
) {
    var editingGuardian by remember { mutableStateOf<StudentGuardianRecord?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var deletingGuardian by remember { mutableStateOf<StudentGuardianRecord?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = { editingGuardian = null; showAddDialog = true },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MoalemYarColors.Gold,
                contentColor = MoalemYarColors.ForestDeep
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("dossier_add_guardian_btn")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(6.dp))
            Text("افزودن ولی یا سرپرست جدید", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
        }

        if (dossier.guardians.isEmpty()) {
            DossierEmptyState(
                title = "هنوز ولی یا سرپرستی ثبت نشده است",
                description = "برای دسترسی سریع به تماس و ثبت سوابق ارتباطی دقیق، حداقل ولی اصلی دانش‌آموز را ثبت کنید.",
                actionLabel = "ثبت ولی اصلی",
                onAction = { editingGuardian = null; showAddDialog = true }
            )
        } else {
            dossier.guardians.forEach { g ->
                DossierSectionCard(
                    title = "${g.fullName} (${g.relationship})",
                    subtitle = buildList {
                        if (g.occupation.isNotBlank()) add("شغل: ${g.occupation}")
                        add("روش ترجیحی: ${g.preferredContactMethod}")
                    }.joinToString(" • "),
                    trailingContent = {
                        Row {
                            IconButton(onClick = { editingGuardian = g; showAddDialog = true }) {
                                Icon(Icons.Default.Edit, contentDescription = "ویرایش ولی", tint = MoalemYarColors.Emerald)
                            }
                            IconButton(onClick = { deletingGuardian = g }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف ولی", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (g.isPrimary) DossierBadgePill("ولی اصلی")
                        if (g.isEmergencyContact) {
                            DossierBadgePill(
                                text = "تماس اضطراری",
                                backgroundColor = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    val phones = buildList {
                        if (g.mobilePhone.isNotBlank()) add("همراه: ${g.mobilePhone.toPersianDigits()}")
                        if (g.altPhone.isNotBlank()) add("جایگزین: ${g.altPhone.toPersianDigits()}")
                        if (g.homeWorkPhone.isNotBlank()) add("ثابت: ${g.homeWorkPhone.toPersianDigits()}")
                    }
                    if (phones.isNotEmpty()) {
                        Text(phones.joinToString("  |  "), color = MoalemYarColors.Ink, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (g.address.isNotBlank()) {
                        Text("نشانی: ${g.address}", color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                    }
                    if (g.notes.isNotBlank()) {
                        Text("یادداشت: ${g.notes}", color = MoalemYarColors.MutedInk, fontSize = 11.sp)
                    }
                    val primaryPhone = g.mobilePhone.ifBlank { g.altPhone.ifBlank { g.homeWorkPhone } }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (primaryPhone.isNotBlank()) {
                            OutlinedButton(
                                onClick = { onCallPhone(primaryPhone) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("تماس", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onSmsPhone(primaryPhone, g.fullName) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Sms, contentDescription = null, tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("پیامک", color = MoalemYarColors.ForestDeep, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(
                            onClick = { onLogCommWithGuardian(g) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MoalemYarColors.Emerald,
                                contentColor = MoalemYarColors.GoldLight
                            ),
                            modifier = Modifier.weight(1.25f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("ثبت ارتباط", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        GuardianFormDialog(
            existing = editingGuardian,
            hasOtherGuardians = dossier.guardians.isNotEmpty(),
            onDismiss = { showAddDialog = false; editingGuardian = null },
            onSave = { name, rel, primary, mob, alt, hw, occ, addr, method, emerg, notes ->
                onSaveGuardian(editingGuardian?.id, name, rel, primary, mob, alt, hw, occ, addr, method, emerg, notes)
                showAddDialog = false
                editingGuardian = null
            }
        )
    }

    deletingGuardian?.let { g ->
        AlertDialog(
            onDismissRequest = { deletingGuardian = null },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("حذف اطلاعات ولی", fontWeight = FontWeight.Bold) },
            text = { Text("آیا از حذف «${g.fullName} (${g.relationship})» از فهرست اولیا مطمئن هستید؟") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteGuardian(g)
                        deletingGuardian = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MoalemYarColors.OnDark)
                ) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { deletingGuardian = null }) { Text("انصراف", color = MoalemYarColors.Ivory) }
            }
        )
    }
}

@Composable
private fun GuardianFormDialog(
    existing: StudentGuardianRecord?,
    hasOtherGuardians: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        fullName: String,
        relationship: String,
        isPrimary: Boolean,
        mobilePhone: String,
        altPhone: String,
        homeWorkPhone: String,
        occupation: String,
        address: String,
        preferredContactMethod: String,
        isEmergencyContact: Boolean,
        notes: String
    ) -> Unit
) {
    var fullName by remember(existing) { mutableStateOf(existing?.fullName.orEmpty()) }
    var relationship by remember(existing) { mutableStateOf(existing?.relationship?.ifBlank { "پدر" } ?: "پدر") }
    var isPrimary by remember(existing) { mutableStateOf(existing?.isPrimary ?: !hasOtherGuardians) }
    var mobilePhone by remember(existing) { mutableStateOf(existing?.mobilePhone.orEmpty()) }
    var altPhone by remember(existing) { mutableStateOf(existing?.altPhone.orEmpty()) }
    var homeWorkPhone by remember(existing) { mutableStateOf(existing?.homeWorkPhone.orEmpty()) }
    var occupation by remember(existing) { mutableStateOf(existing?.occupation.orEmpty()) }
    var address by remember(existing) { mutableStateOf(existing?.address.orEmpty()) }
    var preferredMethod by remember(existing) { mutableStateOf(existing?.preferredContactMethod?.ifBlank { "تلفن" } ?: "تلفن") }
    var isEmergency by remember(existing) { mutableStateOf(existing?.isEmergencyContact ?: true) }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }
    var err by remember { mutableStateOf<String?>(null) }
    var relExpanded by remember { mutableStateOf(false) }
    var methodExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text(if (existing == null) "افزودن ولی / سرپرست" else "ویرایش اطلاعات ولی", fontWeight = FontWeight.ExtraBold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; err = null },
                    label = { Text("نام و نام خانوادگی *") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("guardian_name_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EditableDropdownField(
                        value = relationship,
                        onValueChange = { relationship = it },
                        label = "نسبت با دانش‌آموز",
                        options = StudentDossierPresets.guardianRelationships,
                        horizontalScrollMenu = true,
                        suppressInlineMenu = true,
                        expandedOverride = relExpanded,
                        onExpandedChange = { next ->
                            relExpanded = next
                            if (next) methodExpanded = false
                        },
                        labelFontSize = 10.5.sp,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    EditableDropdownField(
                        value = preferredMethod,
                        onValueChange = { preferredMethod = it },
                        label = "روش ترجیحی تماس",
                        options = StudentDossierPresets.contactMethods,
                        horizontalScrollMenu = true,
                        suppressInlineMenu = true,
                        expandedOverride = methodExpanded,
                        onExpandedChange = { next ->
                            methodExpanded = next
                            if (next) relExpanded = false
                        },
                        labelFontSize = 10.5.sp,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                InlineDropdownChipTray(
                    visible = relExpanded,
                    options = StudentDossierPresets.guardianRelationships,
                    selectedValue = relationship,
                    onSelect = { relationship = it; relExpanded = false }
                )
                InlineDropdownChipTray(
                    visible = methodExpanded,
                    options = StudentDossierPresets.contactMethods,
                    selectedValue = preferredMethod,
                    onSelect = { preferredMethod = it; methodExpanded = false }
                )
                OutlinedTextField(
                    value = mobilePhone,
                    onValueChange = { mobilePhone = it },
                    label = { Text("شماره تلفن همراه") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = altPhone,
                        onValueChange = { altPhone = it },
                        label = {
                            Text(
                                text = "شماره جایگزین",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        colors = myClassFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    OutlinedTextField(
                        value = homeWorkPhone,
                        onValueChange = { homeWorkPhone = it },
                        label = {
                            Text(
                                text = "تلفن منزل",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        colors = myClassFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
                OutlinedTextField(
                    value = occupation,
                    onValueChange = { occupation = it },
                    label = { Text("شغل (اختیاری)") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("نشانی") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { isPrimary = !isPrimary },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isPrimary,
                        onCheckedChange = { isPrimary = it },
                        colors = CheckboxDefaults.colors(checkedColor = MoalemYarColors.Gold, checkmarkColor = MoalemYarColors.ForestDeep)
                    )
                    Text("تعیین به‌عنوان ولی اصلی پاسخگو", fontSize = 12.sp, color = MoalemYarColors.Ivory)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { isEmergency = !isEmergency },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isEmergency,
                        onCheckedChange = { isEmergency = it },
                        colors = CheckboxDefaults.colors(checkedColor = MoalemYarColors.Gold, checkmarkColor = MoalemYarColors.ForestDeep)
                    )
                    Text("مخاطب تماس در شرایط اضطراری", fontSize = 12.sp, color = MoalemYarColors.Ivory)
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("یادداشت تکمیلی") },
                    minLines = 2,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                err?.let { Text(it, color = MoalemYarColors.Gold, fontSize = 11.5.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fullName.isBlank()) {
                        err = "لطفاً نام ولی را وارد کنید."
                    } else {
                        onSave(fullName, relationship, isPrimary, mobilePhone, altPhone, homeWorkPhone, occupation, address, preferredMethod, isEmergency, notes)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp).testTag("guardian_save_btn")
            ) { Text("ذخیره", fontWeight = FontWeight.ExtraBold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
internal fun DossierHealthTab(
    dossier: StudentComprehensiveDossier,
    onSaveHealth: (StudentHealthProfile) -> Unit,
    onOpenDocumentsTab: () -> Unit
) {
    val src = dossier.healthProfile
    var isRevealed by remember(src.studentId) { mutableStateOf(false) }

    // فعال‌سازی جلوگیری از اسکرین‌شات به محض ورود یا نمایش اطلاعات سلامت
    DossierFlagSecureEffect(enabled = true)

    var allergies by remember(src) { mutableStateOf(src.allergies) }
    var medicalConditions by remember(src) { mutableStateOf(src.medicalConditions) }
    var medicationInstructions by remember(src) { mutableStateOf(src.medicationInstructions) }
    var physicalRestrictions by remember(src) { mutableStateOf(src.physicalRestrictions) }
    var emergencyInfo by remember(src) { mutableStateOf(src.emergencyInfo) }
    var emergencyContactDetails by remember(src) { mutableStateOf(src.emergencyContactDetails) }
    var healthNotes by remember(src) { mutableStateOf(src.healthNotes) }
    var documentRefs by remember(src) { mutableStateOf(src.documentRefs) }
    var isRestricted by remember(src) { mutableStateOf(src.isRestricted) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // سلب مسئولیت و تأکید بر محرمانگی
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MoalemYarColors.Forest.copy(alpha = 0.85f))
                .border(1.dp, MoalemYarColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Icon(Icons.Default.HealthAndSafety, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(20.dp))
            Text(
                text = "این بخش محرمانه است، در فهرست‌های عادی و جستجوی سراسری نمایش داده نمی‌شود و صرفاً جهت ایمنی مدرسه ثبت می‌گردد (بدون هیچ تشخیص یا تجویز پزشکی).",
                color = MoalemYarColors.Ivory,
                fontSize = 11.sp
            )
        }

        if (!isRevealed) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MoalemYarColors.IvoryLight)
                    .border(1.1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(34.dp))
                Text(
                    "اطلاعات سلامت برای حفاظت از حریم خصوصی پنهان است",
                    color = MoalemYarColors.ForestDeep,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.5.sp
                )
                Text(
                    if (src.hasAnyData) "برای این دانش‌آموز نکات ایمنی/سلامت ثبت شده است. در صورت اطمینان از عدم حضور افراد غیرمجاز، آن را باز کنید."
                    else "هنوز اطلاعاتی در بخش سلامت ثبت نشده است. برای ثبت نکات اضطراری مدرسه وارد شوید.",
                    color = MoalemYarColors.MutedInk,
                    fontSize = 11.5.sp
                )
                Button(
                    onClick = { isRevealed = true },
                    shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MoalemYarColors.OnDark
                    ),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("dossier_reveal_health_btn")
                ) {
                    Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("تأیید و نمایش اطلاعات محرمانه سلامت", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }
            }
        } else {
            // کارت اول: اطلاعات حیاتی و اضطراری (متمایز با کادر قرمز ملایم)
            DossierSectionCard(
                title = "اطلاعات حیاتی و شرایط اضطراری مدرسه",
                subtitle = "فقط مواردی که در فوریت‌های کلاسی باید سریع دیده شوند",
                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                trailingContent = {
                    TextButton(onClick = { isRevealed = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("پنهان کن", color = MaterialTheme.colorScheme.error, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            ) {
                val colors = lightCardFieldColors()
                OutlinedTextField(
                    value = allergies,
                    onValueChange = { allergies = it },
                    label = { Text("حساسیت‌های شناخته‌شده (غذایی، دارویی، محیطی)") },
                    minLines = 2,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth().testTag("dossier_health_allergies")
                )
                OutlinedTextField(
                    value = medicalConditions,
                    onValueChange = { medicalConditions = it },
                    label = { Text("شرایط پزشکی مؤثر در مدرسه (مثلاً آسم یا دیابت)") },
                    minLines = 2,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = medicationInstructions,
                    onValueChange = { medicationInstructions = it },
                    label = { Text("دستورالعمل اضطراری دارو (اعلام‌شده توسط ولی/پزشک)") },
                    minLines = 2,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = emergencyInfo,
                    onValueChange = { emergencyInfo = it },
                    label = { Text("اقدام فوری در شرایط اضطراری") },
                    minLines = 2,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = emergencyContactDetails,
                    onValueChange = { emergencyContactDetails = it },
                    label = { Text("شماره و فرد تماس اضطراری") },
                    singleLine = true,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // کارت دوم: محدودیت‌ها و یادداشت‌های عمومی سلامت
            DossierSectionCard(
                title = "محدودیت‌های کلاسی و یادداشت‌های تکمیلی",
                subtitle = "نکات تکمیلی بدون سطح فوریت اضطراری"
            ) {
                val colors = lightCardFieldColors()
                OutlinedTextField(
                    value = physicalRestrictions,
                    onValueChange = { physicalRestrictions = it },
                    label = { Text("محدودیت‌های فعالیت بدنی یا ورزش کلاسی") },
                    minLines = 2,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = healthNotes,
                    onValueChange = { healthNotes = it },
                    label = { Text("یادداشت‌های تکمیلی سلامت") },
                    minLines = 2,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = documentRefs,
                    onValueChange = { documentRefs = it },
                    label = { Text("ارجاع به مدارک پزشکی پیوست‌شده") },
                    singleLine = true,
                    colors = colors,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { isRestricted = !isRestricted },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isRestricted,
                        onCheckedChange = { isRestricted = it },
                        colors = CheckboxDefaults.colors(checkedColor = MoalemYarColors.Emerald)
                    )
                    Text("محدودسازی نمایش در گزارش‌های عمومی (توصیه‌شده)", fontSize = 11.5.sp, color = MoalemYarColors.Ink)
                }

                HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenDocumentsTab,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(0.85f).heightIn(min = 48.dp)
                    ) {
                        Text("مدارک سلامت", color = MoalemYarColors.ForestDeep, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            onSaveHealth(
                                StudentHealthProfile(
                                    studentId = src.studentId,
                                    isRestricted = isRestricted,
                                    allergies = allergies,
                                    medicalConditions = medicalConditions,
                                    medicationInstructions = medicationInstructions,
                                    physicalRestrictions = physicalRestrictions,
                                    emergencyInfo = emergencyInfo,
                                    emergencyContactDetails = emergencyContactDetails,
                                    healthNotes = healthNotes,
                                    documentRefs = documentRefs
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MoalemYarColors.Emerald,
                            contentColor = MoalemYarColors.GoldLight
                        ),
                        modifier = Modifier.weight(1.15f).heightIn(min = 48.dp).testTag("dossier_save_health")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.size(5.dp))
                        Text("ذخیره اطلاعات سلامت", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
