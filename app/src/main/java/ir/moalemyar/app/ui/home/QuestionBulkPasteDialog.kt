package ir.moalemyar.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.QuestionPackageDocument
import ir.moalemyar.app.data.local.QuestionPackageIO
import ir.moalemyar.app.data.local.QuestionPackageParseResult
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun QuestionBulkPasteDialog(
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
            val result = withContext(Dispatchers.Default) {
                QuestionPackageIO.parseBulkText(
                    bulkText,
                    title.ifBlank { "سؤال‌های واردشده" },
                    subject,
                    grade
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
                modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "متن سؤال‌ها را اینجا Paste کنید. می‌توانید هر سؤال را در یک خط، هر سؤال را در یک بلوک جداگانه، یا جدول کپی‌شده از Excel وارد کنید.",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.78f),
                    fontSize = 11.sp
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(120) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("نام بسته") }
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it.take(100) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("درس پیش‌فرض (اختیاری)") }
                )
                OutlinedTextField(
                    value = grade,
                    onValueChange = { grade = it.take(40) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("پایه پیش‌فرض (اختیاری)") }
                )
                OutlinedTextField(
                    value = bulkText,
                    onValueChange = { bulkText = it },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp),
                    minLines = 7,
                    maxLines = 14,
                    label = { Text("متن سؤال‌ها") },
                    placeholder = {
                        Text(
                            "۱. حاصل ۳ × ۴ چیست؟\n۲. پایتخت ایران کجاست؟\n\nیا به‌صورت بلوکی:\nسؤال: ...\nنوع: تستی\nگزینه‌ها: الف|ب|ج|د\nپاسخ: ...\nبارم: ۱",
                            fontSize = 10.sp
                        )
                    }
                )
                if (isParsing) {
                    Text("در حال بررسی و آماده‌سازی سؤال‌ها…", color = MoalemYarColors.GoldLight, fontSize = 11.sp)
                }
                if (document != null) {
                    Text(
                        "آماده پیش‌نمایش: " + document.questions.size.toPersianDigits() + " سؤال",
                        color = MoalemYarColors.GoldLight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else if (parseResult != null) {
                    Text(
                        parseResult.issues.take(4).joinToString("\n") { issue ->
                            if (issue.row > 0) "ردیف " + issue.row.toPersianDigits() + ": " + issue.message else issue.message
                        },
                        color = MoalemYarColors.Ivory,
                        fontSize = 10.5.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { document?.let(onPrepare) },
                enabled = document != null,
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text("بررسی و پیش‌نمایش", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) }
        }
    )
}
