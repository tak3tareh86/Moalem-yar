package ir.moalemyar.app.ui.home

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.DocumentBrandingRepository
import ir.moalemyar.app.data.local.DocumentBrandingSettings
import ir.moalemyar.app.data.local.DocumentVisualPreset
import ir.moalemyar.app.data.local.PersonalDocTemplateKind
import ir.moalemyar.app.ui.theme.MoalemYarColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DocumentBrandingSettingsDialog(
    initialTab: Int = 0,
    onDismiss: () -> Unit,
    onSaved: (DocumentBrandingSettings) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var settings by remember { mutableStateOf(DocumentBrandingRepository.load(context)) }
    var templates by remember { mutableStateOf(DocumentBrandingRepository.loadTemplates(context)) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    var newTemplateName by remember { mutableStateOf("") }
    var newTemplateKind by remember { mutableStateOf(PersonalDocTemplateKind.GENERAL) }

    var logoBmp by remember { mutableStateOf<Bitmap?>(null) }
    var sigBmp by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(settings.logoImagePath) {
        logoBmp = withContext(Dispatchers.IO) {
            DocumentBrandingRepository.loadBrandingBitmap(settings.logoImagePath, 200)
        }
    }
    LaunchedEffect(settings.signatureImagePath) {
        sigBmp = withContext(Dispatchers.IO) {
            DocumentBrandingRepository.loadBrandingBitmap(settings.signatureImagePath, 240)
        }
    }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching { DocumentBrandingRepository.importBrandingImage(context, uri, "logo") }
                }
                res.onSuccess { path ->
                    settings = settings.copy(logoImagePath = path)
                    statusMessage = "لوگوی آموزشگاه با موفقیت ذخیره شد."
                }.onFailure {
                    statusMessage = it.message ?: "خطا در انتخاب لوگو."
                }
            }
        }
    }

    val signaturePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching { DocumentBrandingRepository.importBrandingImage(context, uri, "sig") }
                }
                res.onSuccess { path ->
                    settings = settings.copy(signatureImagePath = path)
                    statusMessage = "تصویر امضا / مهر با موفقیت ذخیره شد."
                }.onFailure {
                    statusMessage = it.message ?: "خطا در انتخاب تصویر امضا."
                }
            }
        }
    }

    val fieldColors = myClassFieldColors()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Style, contentDescription = null, tint = MoalemYarColors.Gold)
                Column {
                    Text("هویت، سربرگ و قالب شخصی اسناد", fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                    Text("اعمال خودکار روی کارنامه، لوح، برگه امتحان و گزارش‌های PDF", fontSize = 10.5.sp, color = MoalemYarColors.Ivory.copy(alpha = 0.8f))
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 470.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // نوار تب‌های سه‌گانه
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0 to "هویت و سربرگ", 1 to "کارنامه و لوح", 2 to "قالب‌های شخصی").forEach { (idx, lbl) ->
                        val active = activeTab == idx
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MoalemYarColors.Gold else MoalemYarColors.Forest,
                            border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = if (active) 1f else 0.35f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { activeTab = idx }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = lbl,
                                    color = if (active) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        color = MoalemYarColors.GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MoalemYarColors.Emerald.copy(alpha = 0.65f))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (activeTab) {
                        0 -> {
                            Text("قالب بصری اسناد:", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DocumentVisualPreset.entries.forEach { preset ->
                                    val selected = settings.visualPreset == preset
                                    val primary = runCatching { Color(android.graphics.Color.parseColor(preset.primaryHex)) }.getOrDefault(MoalemYarColors.Emerald)
                                    val accent = runCatching { Color(android.graphics.Color.parseColor(preset.accentHex)) }.getOrDefault(MoalemYarColors.Gold)
                                    val bg = runCatching { Color(android.graphics.Color.parseColor(preset.headerBgHex)) }.getOrDefault(Color.White)
                                    Column(
                                        modifier = Modifier
                                            .width(108.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) MoalemYarColors.Emerald else MoalemYarColors.Forest.copy(alpha = 0.7f))
                                            .border(if (selected) 2.dp else 1.dp, if (selected) MoalemYarColors.Gold else MoalemYarColors.Gold.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                            .clickable { settings = settings.copy(visualPreset = preset) }
                                            .padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Box(Modifier.size(16.dp).clip(CircleShape).background(primary).border(1.dp, Color.White, CircleShape))
                                            Box(Modifier.size(13.dp).clip(CircleShape).background(accent))
                                            Box(Modifier.size(12.dp).clip(CircleShape).background(bg).border(0.5.dp, primary, CircleShape))
                                        }
                                        Text(
                                            preset.persianLabel,
                                            fontSize = 10.sp,
                                            color = Color.White,
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Normal,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = settings.schoolName,
                                onValueChange = { settings = settings.copy(schoolName = it) },
                                label = { Text("نام آموزشگاه") },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("branding_school_input")
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = settings.districtName,
                                    onValueChange = { settings = settings.copy(districtName = it) },
                                    label = { Text("ناحیه / منطقه") },
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = settings.schoolYear,
                                    onValueChange = { settings = settings.copy(schoolYear = it) },
                                    label = { Text("سال تحصیلی") },
                                    placeholder = { Text("۱۴۰۵-۱۴۰۶") },
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = settings.teacherName,
                                onValueChange = { settings = settings.copy(teacherName = it) },
                                label = { Text("نام آموزگار / دبیر") },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = settings.topOrgLine,
                                onValueChange = { settings = settings.copy(topOrgLine = it) },
                                label = { Text("سطر سازمانی بالای سربرگ") },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            BrandingToggleRow("نمایش عبارت بسم‌الله بالای صفحات", settings.showBismillah) {
                                settings = settings.copy(showBismillah = it)
                            }
                            if (settings.showBismillah) {
                                OutlinedTextField(
                                    value = settings.bismillahText,
                                    onValueChange = { settings = settings.copy(bismillahText = it) },
                                    label = { Text("متن بسم‌الله") },
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            OutlinedTextField(
                                value = settings.footerText,
                                onValueChange = { settings = settings.copy(footerText = it) },
                                label = { Text("متن دلخواه پانویس (اختیاری)") },
                                placeholder = { Text("اگر خالی باشد نام آموزشگاه نمایش داده می‌شود") },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            BrandingToggleRow("نمایش نام «معلم‌یار» در پانویس خروجی‌ها", settings.showAppBrandingInFooter) {
                                settings = settings.copy(showAppBrandingInFooter = it)
                            }

                            Text("عناوین امضاکنندگان:", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = settings.teacherSignLabel,
                                onValueChange = { settings = settings.copy(teacherSignLabel = it) },
                                label = { Text("عنوان امضای آموزگار") },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            BrandingToggleRow("نمایش کادر مهر و امضای مدیر", settings.showPrincipalSign) {
                                settings = settings.copy(showPrincipalSign = it)
                            }
                            if (settings.showPrincipalSign) {
                                OutlinedTextField(
                                    value = settings.principalSignLabel,
                                    onValueChange = { settings = settings.copy(principalSignLabel = it) },
                                    label = { Text("عنوان امضای مدیر") },
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            BrandingToggleRow("نمایش کادر رؤیت و امضای ولی در کارنامه", settings.showParentSign) {
                                settings = settings.copy(showParentSign = it)
                            }
                            if (settings.showParentSign) {
                                OutlinedTextField(
                                    value = settings.parentSignLabel,
                                    onValueChange = { settings = settings.copy(parentSignLabel = it) },
                                    label = { Text("عنوان امضای ولی") },
                                    colors = fieldColors,
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            Text("لوگو و تصویر امضا / مهر (اختیاری):", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                logoBmp?.let { bmp ->
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "لوگوی آموزشگاه",
                                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)).border(1.dp, MoalemYarColors.Gold, RoundedCornerShape(8.dp))
                                    )
                                }
                                OutlinedButton(
                                    onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp), tint = MoalemYarColors.GoldLight)
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (settings.logoImagePath.isBlank()) "انتخاب لوگو" else "تغییر لوگو", fontSize = 11.sp, color = MoalemYarColors.GoldLight)
                                }
                                if (settings.logoImagePath.isNotBlank()) {
                                    IconButton(onClick = { settings = settings.copy(logoImagePath = "") }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف لوگو", tint = Color(0xFFFFAB91))
                                    }
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                sigBmp?.let { bmp ->
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "تصویر امضا یا مهر",
                                        modifier = Modifier.size(width = 64.dp, height = 38.dp).clip(RoundedCornerShape(6.dp)).background(Color.White).border(1.dp, MoalemYarColors.Gold, RoundedCornerShape(6.dp))
                                    )
                                }
                                OutlinedButton(
                                    onClick = { signaturePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp), tint = MoalemYarColors.GoldLight)
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (settings.signatureImagePath.isBlank()) "تصویر امضا/مهر" else "تغییر امضا/مهر", fontSize = 11.sp, color = MoalemYarColors.GoldLight)
                                }
                                if (settings.signatureImagePath.isNotBlank()) {
                                    IconButton(onClick = { settings = settings.copy(signatureImagePath = "") }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف امضا", tint = Color(0xFFFFAB91))
                                    }
                                }
                            }
                        }

                        1 -> {
                            Text("تنظیمات و متن کارنامه:", color = MoalemYarColors.GoldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = settings.reportCardTitle,
                                onValueChange = { settings = settings.copy(reportCardTitle = it) },
                                label = { Text("عنوان بالای کارنامه") },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            BrandingToggleRow("نمایش کادر عکس دانش‌آموز در کارنامه", settings.reportCardShowPhoto) {
                                settings = settings.copy(reportCardShowPhoto = it)
                            }
                            BrandingToggleRow("نمایش بخش حضوروغیاب و انضباط در کارنامه", settings.reportCardShowAttendance) {
                                settings = settings.copy(reportCardShowAttendance = it)
                            }

                            Spacer(Modifier.size(4.dp))
                            Text("متن‌های قابل ویرایش لوح تقدیر:", color = MoalemYarColors.GoldLight, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "می‌توانید از متغیرهای هوشمند زیر در متن لوح استفاده کنید:",
                                fontSize = 10.sp,
                                color = MoalemYarColors.Ivory.copy(alpha = 0.8f)
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                DocumentBrandingSettings.availablePlaceholders.forEach { (token, label) ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MoalemYarColors.Forest,
                                        border = BorderStroke(0.6.dp, MoalemYarColors.Gold.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                settings = settings.copy(
                                                    certificateDefaultBody = settings.certificateDefaultBody + " $token"
                                                )
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                            Text("+ $label", fontSize = 10.sp, color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = settings.certificateBismillah,
                                onValueChange = { settings = settings.copy(certificateBismillah = it) },
                                label = { Text("عبارت آغازین لوح") },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = settings.certificateTitle,
                                onValueChange = { settings = settings.copy(certificateTitle = it) },
                                label = { Text("تیتر اصلی لوح تقدیر") },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = settings.certificateSubtitle,
                                onValueChange = { settings = settings.copy(certificateSubtitle = it) },
                                label = { Text("جمله حکیمانه / زیرتیتر") },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = settings.certificateLead,
                                onValueChange = { settings = settings.copy(certificateLead = it) },
                                label = { Text("متن معرفی قبل از نام دانش‌آموز") },
                                colors = fieldColors,
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = settings.certificateDefaultBody,
                                onValueChange = { settings = settings.copy(certificateDefaultBody = it) },
                                label = { Text("متن پیش‌فرض تقدیر و آرزوی موفقیت") },
                                colors = fieldColors,
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = settings.certificatePoem,
                                onValueChange = { settings = settings.copy(certificatePoem = it) },
                                label = { Text("بیت شعر یا شعار پایین لوح") },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedButton(
                                onClick = {
                                    settings = settings.copy(
                                        reportCardTitle = DocumentBrandingSettings.DEFAULT_REPORT_CARD_TITLE,
                                        certificateBismillah = DocumentBrandingSettings.DEFAULT_CERT_BISMILLAH,
                                        certificateTitle = DocumentBrandingSettings.DEFAULT_CERT_TITLE,
                                        certificateSubtitle = DocumentBrandingSettings.DEFAULT_CERT_SUBTITLE,
                                        certificateLead = DocumentBrandingSettings.DEFAULT_CERT_LEAD,
                                        certificateDefaultBody = DocumentBrandingSettings.DEFAULT_CERT_BODY,
                                        certificatePoem = DocumentBrandingSettings.DEFAULT_CERT_POEM
                                    )
                                    statusMessage = "متن‌های کارنامه و لوح به حالت پیش‌فرض بازگردانده شدند."
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp), tint = MoalemYarColors.GoldLight)
                                Spacer(Modifier.width(6.dp))
                                Text("بازگردانی متن‌ها به پیش‌فرض", color = MoalemYarColors.GoldLight, fontSize = 11.sp)
                            }
                        }

                        2 -> {
                            Text("ذخیره تنظیمات فعلی به عنوان قالب شخصی:", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = newTemplateName,
                                onValueChange = { newTemplateName = it },
                                label = { Text("نام قالب (مثلاً: کارنامه نوبت دوم کلاس چهارم)") },
                                colors = fieldColors,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                PersonalDocTemplateKind.entries.forEach { k ->
                                    FilterChip(
                                        selected = newTemplateKind == k,
                                        onClick = { newTemplateKind = k },
                                        label = { Text(k.persianLabel, fontSize = 10.sp) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    val saved = DocumentBrandingRepository.saveTemplate(context, newTemplateName, newTemplateKind, settings)
                                    templates = DocumentBrandingRepository.loadTemplates(context)
                                    newTemplateName = ""
                                    statusMessage = "قالب «${saved.name}» ذخیره شد."
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("ذخیره به عنوان قالب شخصی", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            }

                            Spacer(Modifier.size(6.dp))
                            Text("قالب‌های ذخیره‌شده من:", color = MoalemYarColors.GoldLight, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            if (templates.isEmpty()) {
                                Text(
                                    "هنوز قالب شخصی ذخیره نکرده‌اید. پس از تنظیم هویت و متن‌ها در دو تب قبلی، یک نام وارد کرده و ذخیره کنید.",
                                    fontSize = 11.sp,
                                    color = MoalemYarColors.Ivory.copy(alpha = 0.78f)
                                )
                            } else {
                                templates.forEach { tpl ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = MoalemYarColors.Forest)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(tpl.name, color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${tpl.kind.persianLabel} • ${tpl.settings.visualPreset.persianLabel}", color = MoalemYarColors.Ivory.copy(alpha = 0.8f), fontSize = 10.sp)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    settings = tpl.settings
                                                    statusMessage = "قالب «${tpl.name}» اعمال شد؛ برای ثبت نهایی روی ذخیره بزنید."
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp), tint = MoalemYarColors.GoldLight)
                                                Spacer(Modifier.width(3.dp))
                                                Text("اعمال", fontSize = 10.5.sp, color = MoalemYarColors.GoldLight)
                                            }
                                            IconButton(
                                                onClick = {
                                                    DocumentBrandingRepository.deleteTemplate(context, tpl.id)
                                                    templates = DocumentBrandingRepository.loadTemplates(context)
                                                }
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "حذف قالب", tint = Color(0xFFFFAB91))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    DocumentBrandingRepository.save(context, settings)
                    onSaved(settings)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp).testTag("branding_save_btn")
            ) {
                Text("ذخیره تنظیمات", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
private fun BrandingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = MoalemYarColors.Ivory,
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = MoalemYarColors.Emerald, checkedThumbColor = MoalemYarColors.GoldLight)
        )
    }
}
