package ir.moalemyar.app.ui.home

import android.icu.util.Calendar
import android.icu.util.ULocale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.FieldPresetOptions
import ir.moalemyar.app.data.local.QuestionPackageDocument
import ir.moalemyar.app.data.local.QuestionPackageIO
import ir.moalemyar.app.data.local.QuestionPackageRecord
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.formatNumericPersianDate
import ir.moalemyar.app.ui.theme.toPersianDigits
import java.util.Locale

@Composable
internal fun QuestionPackagePreviewDialog(
    document: QuestionPackageDocument,
    sourceFile: String,
    isImporting: Boolean = false,
    onDismiss: () -> Unit,
    onImport: () -> Unit
) {
    val mcqCount = document.questions.count { it.questionType == "mcq" }
    val shortCount = document.questions.count { it.questionType == "short" }
    val essayCount = document.questions.count { it.questionType == "essay" }
    val totalScore = document.questions.sumOf { it.score.toDouble() }
    val totalScoreLabel = if (totalScore % 1.0 == 0.0) {
        totalScore.toInt().toString()
    } else {
        "%.2f".format(Locale.US, totalScore).trimEnd('0').trimEnd('.')
    }.replace('.', '٫').toPersianDigits()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("بازبینی بسته سؤال", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(document.title, color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                val headerMeta = listOfNotNull(
                    document.subject.ifBlank { null },
                    document.grade.ifBlank { null },
                    sourceFile.ifBlank { null }
                ).joinToString(" • ")
                if (headerMeta.isNotBlank()) {
                    Text(headerMeta, color = MoalemYarColors.Ivory.copy(alpha = 0.78f), fontSize = 11.sp)
                }
                Surface(
                    color = MoalemYarColors.Emerald.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            "تعداد سؤال‌های معتبر: ${document.questions.size.toPersianDigits()}  •  جمع بارم: $totalScoreLabel",
                            color = MoalemYarColors.GoldLight,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp
                        )
                        val typeBreakdown = buildList {
                            if (mcqCount > 0) add("${mcqCount.toPersianDigits()} تستی")
                            if (shortCount > 0) add("${shortCount.toPersianDigits()} کوتاه‌پاسخ")
                            if (essayCount > 0) add("${essayCount.toPersianDigits()} تشریحی")
                        }.joinToString(" • ")
                        if (typeBreakdown.isNotBlank()) {
                            Text(typeBreakdown, color = MoalemYarColors.Ivory.copy(alpha = 0.85f), fontSize = 10.sp)
                        }
                    }
                }
                document.questions.take(10).forEachIndexed { index, question ->
                    val scoreLabel = if (question.score % 1f == 0f) {
                        question.score.toInt().toString()
                    } else {
                        "%.2f".format(Locale.US, question.score).trimEnd('0').trimEnd('.')
                    }.replace('.', '٫').toPersianDigits()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MoalemYarColors.Forest, RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "سؤال ${(index + 1).toPersianDigits()} • ${QuestionPackageIO.questionTypeLabel(question.questionType)}",
                                color = MoalemYarColors.GoldLight,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "بارم: $scoreLabel • ${QuestionPackageIO.difficultyLabel(question.difficulty)}",
                                color = MoalemYarColors.Ivory.copy(alpha = 0.78f),
                                fontSize = 10.sp
                            )
                        }
                        Text(question.question, color = MoalemYarColors.Ivory, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                        if (question.optionsText.isNotBlank()) {
                            Text(
                                text = "گزینه‌ها: ${QuestionPackageIO.formatOptionsForDisplay(question.optionsText)}",
                                color = MoalemYarColors.Ivory.copy(alpha = 0.88f),
                                fontSize = 10.5.sp
                            )
                        }
                        if (question.answer.isNotBlank()) {
                            Text(
                                text = "پاسخ: ${question.answer}",
                                color = MoalemYarColors.GoldLight.copy(alpha = 0.9f),
                                fontSize = 10.5.sp
                            )
                        }
                        val subMeta = listOfNotNull(
                            question.subject.ifBlank { null },
                            question.grade.ifBlank { null },
                            question.topic.takeIf { it.isNotBlank() }?.let { "مبحث: $it" }
                        ).joinToString(" • ")
                        if (subMeta.isNotBlank()) {
                            Text(subMeta, color = MoalemYarColors.Ivory.copy(alpha = 0.65f), fontSize = 10.sp)
                        }
                    }
                }
                if (document.questions.size > 10) {
                    Text(
                        "و ${(document.questions.size - 10).toPersianDigits()} سؤال دیگر…",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.78f),
                        fontSize = 10.5.sp
                    )
                }
                Text(
                    "سؤال‌های تکراری با بانک فعلی تطبیق داده می‌شوند و دوباره ساخته نمی‌شوند.",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.72f),
                    fontSize = 10.5.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onImport,
                enabled = !isImporting,
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(if (isImporting) "در حال ثبت..." else "افزودن بسته به بانک", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}

@Composable
internal fun QuestionPackageManagerDialog(
    packages: List<QuestionPackageRecord>,
    subjectSuggestions: List<String> = FieldPresetOptions.allElementarySubjects,
    feedbackMessage: String? = null,
    onDismissFeedback: () -> Unit = {},
    onDismiss: () -> Unit,
    onViewPackage: (QuestionPackageRecord) -> Unit,
    onRenamePackage: (QuestionPackageRecord, title: String, subject: String, grade: String) -> Unit,
    onExportXlsx: (QuestionPackageRecord) -> Unit,
    onExportJson: (QuestionPackageRecord) -> Unit,
    onExportCsv: (QuestionPackageRecord) -> Unit,
    onDeleteOnlyPackage: (QuestionPackageRecord) -> Unit,
    onDeletePackageWithQuestions: (QuestionPackageRecord) -> Unit,
    onDownloadXlsxTemplate: () -> Unit,
    onDownloadCsvTemplate: () -> Unit,
    onDownloadJsonTemplate: () -> Unit
) {
    var deleteTarget by remember { mutableStateOf<QuestionPackageRecord?>(null) }
    var renameTarget by remember { mutableStateOf<QuestionPackageRecord?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredPackages = remember(packages, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) packages
        else packages.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.subject.contains(q, ignoreCase = true) ||
                it.grade.contains(q, ignoreCase = true) ||
                it.sourceFile.contains(q, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Text(
                "بسته‌های سؤال من (${packages.size.toPersianDigits()})",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                feedbackMessage?.let { msg ->
                    Surface(
                        color = MoalemYarColors.Emerald.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = msg,
                                color = MoalemYarColors.GoldLight,
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismissFeedback) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "بستن پیام",
                                    tint = MoalemYarColors.Ivory,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // بخش دریافت قالب‌های نمونه (Excel / CSV / JSON)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MoalemYarColors.Forest.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = MoalemYarColors.GoldLight, modifier = Modifier.size(15.dp))
                        Text(
                            "دریافت قالب آماده برای ورود سؤال",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDownloadXlsxTemplate,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MoalemYarColors.GoldLight),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pkg_template_xlsx")
                        ) { Text("Excel", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                        OutlinedButton(
                            onClick = onDownloadCsvTemplate,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MoalemYarColors.GoldLight),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pkg_template_csv")
                        ) { Text("CSV", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                        OutlinedButton(
                            onClick = onDownloadJsonTemplate,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MoalemYarColors.GoldLight),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pkg_template_json")
                        ) { Text("JSON", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                    }
                }

                if (packages.size >= 3) {
                    ModernSearchField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "جستجو در نام بسته، درس یا پایه...",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (packages.isEmpty()) {
                    Text("هنوز بسته‌ای وارد نشده است.", color = MoalemYarColors.Ivory.copy(alpha = 0.75f), fontSize = 12.sp)
                } else if (filteredPackages.isEmpty()) {
                    Text("بسته‌ای با این عبارت پیدا نشد.", color = MoalemYarColors.Ivory.copy(alpha = 0.75f), fontSize = 12.sp)
                }

                filteredPackages.forEach { pack ->
                    val importDateShamsi = remember(pack.importedAt) {
                        if (pack.importedAt > 0L) {
                            val cal = Calendar.getInstance(ULocale("fa_IR@calendar=persian")).apply {
                                timeInMillis = pack.importedAt
                            }
                            formatNumericPersianDate(cal).toPersianDigits()
                        } else ""
                    }
                    val isEmptyPackage = pack.questionCount == 0
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MoalemYarColors.Forest, RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = pack.title,
                                color = MoalemYarColors.GoldLight,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isEmptyPackage) {
                                Text(
                                    text = "بدون سؤال",
                                    color = Color(0xFFFFB4AB),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            listOfNotNull(
                                pack.subject.ifBlank { null },
                                pack.grade.ifBlank { null },
                                "${pack.questionCount.toPersianDigits()} سؤال"
                            ).joinToString(" • "),
                            color = MoalemYarColors.Ivory.copy(alpha = 0.8f),
                            fontSize = 11.sp
                        )
                        val sourceMeta = listOfNotNull(
                            pack.sourceFile.takeIf { it.isNotBlank() }?.let { "منبع: $it" },
                            importDateShamsi.takeIf { it.isNotBlank() }?.let { "ثبت: $it" }
                        ).joinToString(" • ")
                        if (sourceMeta.isNotBlank()) {
                            Text(sourceMeta, color = MoalemYarColors.Ivory.copy(alpha = 0.62f), fontSize = 10.sp)
                        }
                        if (isEmptyPackage) {
                            Text(
                                "سؤال‌های این بسته قبلاً حذف شده‌اند؛ می‌توانید این بسته خالی را حذف کنید.",
                                color = Color(0xFFFFDAD6).copy(alpha = 0.85f),
                                fontSize = 10.sp
                            )
                        }

                        // ردیف مدیریت: مشاهده در بانک سؤال + ویرایش + حذف
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onViewPackage(pack) },
                                enabled = !isEmptyPackage,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("pkg_view_${pack.id}"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = if (isEmptyPackage) 0.2f else 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MoalemYarColors.GoldLight)
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.size(3.dp))
                                Text("نمایش", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { renameTarget = pack },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("pkg_edit_${pack.id}"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.45f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MoalemYarColors.Ivory)
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.size(3.dp))
                                Text("ویرایش", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { deleteTarget = pack },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("pkg_delete_${pack.id}"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(0.8.dp, Color(0xFF9E2A2B).copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFB4AB))
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFFFB4AB), modifier = Modifier.size(14.dp))
                                Spacer(Modifier.size(3.dp))
                                Text("حذف", color = Color(0xFFFFB4AB), fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }

                        // ردیف خروجی: Excel / CSV / JSON
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onExportXlsx(pack) },
                                enabled = !isEmptyPackage,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("pkg_export_xlsx_${pack.id}"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = if (isEmptyPackage) 0.2f else 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MoalemYarColors.GoldLight)
                            ) {
                                Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.size(3.dp))
                                Text("Excel", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onExportCsv(pack) },
                                enabled = !isEmptyPackage,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("pkg_export_csv_${pack.id}"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = if (isEmptyPackage) 0.2f else 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MoalemYarColors.GoldLight)
                            ) {
                                Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.size(3.dp))
                                Text("CSV", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onExportJson(pack) },
                                enabled = !isEmptyPackage,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("pkg_export_json_${pack.id}"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = if (isEmptyPackage) 0.2f else 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MoalemYarColors.GoldLight)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.size(3.dp))
                                Text("JSON", fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("بستن", color = MoalemYarColors.GoldLight)
            }
        }
    )

    renameTarget?.let { target ->
        RenameQuestionPackageDialog(
            pack = target,
            subjectSuggestions = subjectSuggestions,
            onDismiss = { renameTarget = null },
            onSave = { newTitle, newSubject, newGrade ->
                onRenamePackage(target, newTitle, newSubject, newGrade)
                renameTarget = null
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = MoalemYarColors.ForestDeep,
            title = { Text("حذف بسته «${target.title}»", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (target.questionCount > 0) {
                            "این بسته شامل ${target.questionCount.toPersianDigits()} سؤال است. روش حذف را انتخاب کنید:"
                        } else {
                            "این بسته سؤالی ندارد و با تأیید، فقط اطلاعات آن حذف می‌شود."
                        },
                        color = MoalemYarColors.Ivory,
                        fontSize = 12.sp
                    )
                    Button(
                        onClick = { onDeleteOnlyPackage(target); deleteTarget = null },
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("فقط حذف بسته (سؤال‌ها بمانند)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    if (target.questionCount > 0) {
                        OutlinedButton(
                            onClick = { onDeletePackageWithQuestions(target); deleteTarget = null },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.9.dp, Color(0xFFFFB4AB).copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFB4AB)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("حذف بسته + سؤال‌های اختصاصی آن", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Text(
                            "سؤال‌های مشترک با سایر بسته‌ها برای جلوگیری از حذف ناخواسته دست‌نخورده می‌مانند.",
                            color = MoalemYarColors.Ivory.copy(alpha = 0.65f),
                            fontSize = 10.sp
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("انصراف", color = MoalemYarColors.Ivory)
                }
            }
        )
    }
}

@Composable
private fun RenameQuestionPackageDialog(
    pack: QuestionPackageRecord,
    subjectSuggestions: List<String>,
    onDismiss: () -> Unit,
    onSave: (title: String, subject: String, grade: String) -> Unit
) {
    var title by remember(pack.id) { mutableStateOf(pack.title) }
    var subject by remember(pack.id) { mutableStateOf(pack.subject) }
    var grade by remember(pack.id) { mutableStateOf(pack.grade) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        title = { Text("ویرایش مشخصات بسته", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 15.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120); error = null },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    label = { Text("نام بسته") },
                    modifier = Modifier.fillMaxWidth()
                )
                EditableDropdownField(
                    value = subject,
                    onValueChange = { subject = it.take(100) },
                    label = "درس",
                    options = subjectSuggestions.ifEmpty { FieldPresetOptions.allElementarySubjects },
                    gridColumns = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                EditableDropdownField(
                    value = grade,
                    onValueChange = { grade = it.take(40) },
                    label = "پایه تحصیلی",
                    options = FieldPresetOptions.grades,
                    gridColumns = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Text(it, color = Color(0xFFFFB4AB), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().isBlank()) error = "نام بسته نمی‌تواند خالی باشد."
                    else onSave(title.trim(), subject.trim(), grade.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("ذخیره", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}
