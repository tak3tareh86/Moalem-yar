package ir.moalemyar.app.ui.home

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.FieldPresetOptions
import ir.moalemyar.app.data.local.QuestionPackageDocument
import ir.moalemyar.app.data.local.QuestionPackageIO
import ir.moalemyar.app.data.local.QuestionPackageParseResult
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
internal fun QuestionBulkPasteDialog(
    defaultSubjectOptions: List<String> = FieldPresetOptions.allElementarySubjects,
    defaultGradeOptions: List<String> = FieldPresetOptions.grades,
    initialGrade: String = "",
    onDismiss: () -> Unit,
    onPrepare: (QuestionPackageDocument) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    var title by remember { mutableStateOf("سؤال‌های واردشده") }
    var subject by remember { mutableStateOf("") }
    var grade by remember(initialGrade) { mutableStateOf(initialGrade) }
    var bulkText by remember { mutableStateOf("") }
    var clipboardNotice by remember { mutableStateOf<String?>(null) }
    var parsed by remember { mutableStateOf<QuestionPackageParseResult?>(null) }
    var isParsing by remember { mutableStateOf(false) }

    LaunchedEffect(bulkText, title, subject, grade) {
        if (bulkText.isBlank()) {
            parsed = null
            isParsing = false
        } else {
            isParsing = true
            delay(220)
            val result = withContext(Dispatchers.Default) {
                QuestionPackageIO.parseBulkText(
                    source = bulkText,
                    fallbackTitle = title.trim().ifBlank { "سؤال‌های واردشده" },
                    defaultSubject = subject.trim(),
                    defaultGrade = grade.trim()
                )
            }
            parsed = result
            isParsing = false
        }
    }

    val parseResult = parsed
    val document = parseResult?.document

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("افزودن گروهی سؤال‌ها", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "سؤال‌های خط‌به‌خط، تستی ایرانی (الف/ب/ج/د)، بلوک‌های برچسب‌دار (حتی بدون خط خالی) یا جدول کپی‌شده از Excel/Sheets را بچسبانید.",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.82f),
                    fontSize = 11.sp
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    colors = myClassFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    label = { Text("نام بسته") }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EditableDropdownField(
                        value = subject,
                        onValueChange = { subject = it.take(100) },
                        label = "درس پیش‌فرض",
                        options = defaultSubjectOptions.ifEmpty { FieldPresetOptions.allElementarySubjects },
                        gridColumns = 3,
                        modifier = Modifier.weight(1f)
                    )
                    EditableDropdownField(
                        value = grade,
                        onValueChange = { grade = it.take(40) },
                        label = "پایه پیش‌فرض",
                        options = defaultGradeOptions.ifEmpty { FieldPresetOptions.grades },
                        gridColumns = 3,
                        modifier = Modifier.weight(1f)
                    )
                }

                // ابزارهای سریع بالای کادر متن
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val pasted = clipboardManager.getText()?.text.orEmpty()
                            if (pasted.isBlank()) {
                                clipboardNotice = "متنی در کلیپ‌بورد پیدا نشد."
                            } else {
                                clipboardNotice = null
                                bulkText = if (bulkText.isBlank()) pasted else "$bulkText\n\n$pasted"
                            }
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MoalemYarColors.GoldLight),
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = 48.dp)
                            .testTag("bulk_paste_clipboard_btn")
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("چسباندن", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            clipboardNotice = null
                            bulkText = QuestionPackageIO.bulkPasteSample()
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MoalemYarColors.Ivory),
                        modifier = Modifier
                            .weight(1.1f)
                            .heightIn(min = 48.dp)
                            .testTag("bulk_paste_sample_btn")
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("درج نمونه", fontSize = 10.5.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                    }
                    if (bulkText.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                clipboardNotice = null
                                bulkText = ""
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.8.dp, Color(0xFFFFB4AB).copy(alpha = 0.45f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFB4AB)),
                            modifier = Modifier
                                .weight(0.85f)
                                .heightIn(min = 48.dp)
                                .testTag("bulk_paste_clear_btn")
                        ) {
                            Icon(Icons.Default.Clear, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.size(3.dp))
                            Text("پاک", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }

                clipboardNotice?.let { notice ->
                    Text(notice, color = MoalemYarColors.GoldLight.copy(alpha = 0.9f), fontSize = 10.5.sp)
                }

                OutlinedTextField(
                    value = bulkText,
                    onValueChange = {
                        clipboardNotice = null
                        bulkText = it
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 176.dp)
                        .testTag("bulk_paste_input"),
                    minLines = 7,
                    maxLines = 14,
                    colors = myClassFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    label = { Text("متن سؤال‌ها") },
                    placeholder = {
                        Text(
                            "۱. حاصل ۳ × ۴ چیست؟\nالف) ۱۰\nب) ۱۲\nج) ۱۴\nد) ۱۶\nپاسخ: ۱۲\n\nسؤال: مترادف «شجاع» چیست؟\nپاسخ: دلیر\nبارم: 1",
                            fontSize = 10.sp
                        )
                    }
                )
                if (isParsing) {
                    Text(
                        "در حال بررسی و آماده‌سازی سؤال‌ها…",
                        color = MoalemYarColors.GoldLight,
                        fontSize = 11.sp
                    )
                } else if (document != null) {
                    val mcqCount = document.questions.count { it.questionType == "mcq" }
                    val shortCount = document.questions.count { it.questionType == "short" }
                    val essayCount = document.questions.count { it.questionType == "essay" }
                    val totalScore = document.questions.sumOf { it.score.toDouble() }
                    val scoreStr = if (totalScore % 1.0 == 0.0) {
                        totalScore.toInt().toString()
                    } else {
                        "%.2f".format(Locale.US, totalScore).trimEnd('0').trimEnd('.')
                    }.replace('.', '٫').toPersianDigits()
                    val breakdown = buildList {
                        if (mcqCount > 0) add("${mcqCount.toPersianDigits()} تستی")
                        if (shortCount > 0) add("${shortCount.toPersianDigits()} کوتاه‌پاسخ")
                        if (essayCount > 0) add("${essayCount.toPersianDigits()} تشریحی")
                    }.joinToString(" • ")

                    Surface(
                        color = MoalemYarColors.Emerald.copy(alpha = 0.28f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "آماده پیش‌نمایش: ${document.questions.size.toPersianDigits()} سؤال معتبر  •  جمع بارم: $scoreStr",
                                color = MoalemYarColors.GoldLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (breakdown.isNotBlank()) {
                                Text(
                                    text = breakdown,
                                    color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                } else if (parseResult != null && parseResult.issues.isNotEmpty()) {
                    Surface(
                        color = Color(0xFF4A1A1B).copy(alpha = 0.85f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.8.dp, Color(0xFFFFB4AB).copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            parseResult.issues.take(5).forEach { issue ->
                                Text(
                                    text = if (issue.row > 0) "ردیف ${issue.row.toPersianDigits()}: ${issue.message}" else issue.message,
                                    color = Color(0xFFFFDAD6),
                                    fontSize = 10.5.sp
                                )
                            }
                            if (parseResult.issues.size > 5) {
                                Text(
                                    text = "و ${(parseResult.issues.size - 5).toPersianDigits()} خطای دیگر…",
                                    color = Color(0xFFFFB4AB),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { document?.let(onPrepare) },
                enabled = document != null && !isParsing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Gold,
                    contentColor = MoalemYarColors.ForestDeep
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("بررسی و پیش‌نمایش", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("انصراف", color = MoalemYarColors.Ivory)
            }
        }
    )
}
