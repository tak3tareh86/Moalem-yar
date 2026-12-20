package ir.moalemyar.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

@Composable
internal fun QuestionBulkPasteDialog(
    defaultSubjectOptions: List<String> = FieldPresetOptions.allElementarySubjects,
    defaultGradeOptions: List<String> = FieldPresetOptions.grades,
    onDismiss: () -> Unit,
    onPrepare: (QuestionPackageDocument) -> Unit
) {
    var title by remember { mutableStateOf("سؤال‌های واردشده") }
    var subject by remember { mutableStateOf("") }
    var grade by remember { mutableStateOf("") }
    var bulkText by remember { mutableStateOf("") }
    var parsed by remember { mutableStateOf<QuestionPackageParseResult?>(null) }
    var isParsing by remember { mutableStateOf(false) }

    LaunchedEffect(bulkText, title, subject, grade) {
        if (bulkText.isBlank()) {
            parsed = null
            isParsing = false
        } else {
            isParsing = true
            delay(250)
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
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "متن سؤال‌ها را Paste کنید: هر سؤال در یک خط، بلوک برچسب‌دار جداشده با خط خالی، یا جدول کپی‌شده از Excel/Sheets.",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.8f),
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
                OutlinedTextField(
                    value = bulkText,
                    onValueChange = { bulkText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp),
                    minLines = 7,
                    maxLines = 14,
                    colors = myClassFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    label = { Text("متن سؤال‌ها") },
                    placeholder = {
                        Text(
                            "۱. حاصل ۳ × ۴ چیست؟\n۲. پایتخت ایران کجاست؟\n\nیا به‌صورت بلوکی:\nسؤال: ...\nنوع: تستی\nگزینه‌ها: الف|ب|ج|د\nپاسخ: ...\nبارم: 1\nدشواری: متوسط\nمبحث: ضرب",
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
                    Surface(
                        color = MoalemYarColors.Emerald.copy(alpha = 0.28f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.8.dp, MoalemYarColors.Gold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "آماده پیش‌نمایش: ${document.questions.size.toPersianDigits()} سؤال معتبر",
                            color = MoalemYarColors.GoldLight,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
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
                )
            ) { Text("بررسی و پیش‌نمایش", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) }
        }
    )
}
