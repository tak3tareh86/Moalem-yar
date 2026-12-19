package ir.moalemyar.app.ui.home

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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.QuestionPackageDocument
import ir.moalemyar.app.data.local.QuestionPackageRecord
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits

@Composable
internal fun QuestionPackagePreviewDialog(
    document: QuestionPackageDocument,
    sourceFile: String,
    isImporting: Boolean = false,
    onDismiss: () -> Unit,
    onImport: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("بازبینی بسته سؤال", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(document.title, color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(
                    listOfNotNull(document.subject.ifBlank { null }, document.grade.ifBlank { null }, sourceFile.ifBlank { null }).joinToString(" • "),
                    color = MoalemYarColors.Ivory.copy(alpha = 0.75f),
                    fontSize = 11.sp
                )
                Text(
                    "تعداد سؤال‌های معتبر: " + document.questions.size.toPersianDigits(),
                    color = MoalemYarColors.GoldLight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                document.questions.take(8).forEachIndexed { index, question ->
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .background(MoalemYarColors.Forest, RoundedCornerShape(10.dp))
                            .padding(9.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("سؤال " + (index + 1).toPersianDigits(), color = MoalemYarColors.GoldLight, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(question.question, color = MoalemYarColors.Ivory, fontSize = 11.5.sp)
                        Text(
                            listOfNotNull(question.subject.ifBlank { null }, question.grade.ifBlank { null }, question.questionType).joinToString(" • "),
                            color = MoalemYarColors.Ivory.copy(alpha = 0.65f),
                            fontSize = 10.sp
                        )
                    }
                }
                if (document.questions.size > 8) {
                    Text("و " + (document.questions.size - 8).toPersianDigits() + " سؤال دیگر…", color = MoalemYarColors.Ivory.copy(alpha = 0.75f), fontSize = 10.5.sp)
                }
                Text(
                    "سؤال‌های تکراری با بانک فعلی تطبیق داده می‌شوند و سؤال‌های موجود دوباره ساخته نمی‌شوند.",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.72f),
                    fontSize = 10.5.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onImport,
                enabled = !isImporting,
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) { Text(if (isImporting) "در حال ثبت..." else "افزودن بسته به بانک", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = MoalemYarColors.Ivory) }
        }
    )
}

@Composable
internal fun QuestionPackageManagerDialog(
    packages: List<QuestionPackageRecord>,
    onDismiss: () -> Unit,
    onExport: (QuestionPackageRecord) -> Unit,
    onDelete: (QuestionPackageRecord) -> Unit,
    onDownloadTemplate: () -> Unit
) {
    var deleteTarget by remember { mutableStateOf<QuestionPackageRecord?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = { Text("بسته‌های سؤال من", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDownloadTemplate,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                ) { Text("دریافت قالب CSV برای تکمیل در Excel", color = MoalemYarColors.GoldLight, fontSize = 11.sp) }
                if (packages.isEmpty()) {
                    Text("هنوز بسته‌ای وارد نشده است.", color = MoalemYarColors.Ivory.copy(alpha = 0.75f), fontSize = 12.sp)
                }
                packages.forEach { pack ->
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .background(MoalemYarColors.Forest, RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(pack.title, color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(
                            listOfNotNull(pack.subject.ifBlank { null }, pack.grade.ifBlank { null }, (pack.questionCount.toPersianDigits() + " سؤال")).joinToString(" • "),
                            color = MoalemYarColors.Ivory.copy(alpha = 0.75f),
                            fontSize = 10.5.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { onExport(pack) }, modifier = Modifier.weight(1f).heightIn(min = 40.dp)) {
                                Text("خروجی", color = MoalemYarColors.GoldLight, fontSize = 10.5.sp)
                            }
                            OutlinedButton(onClick = { deleteTarget = pack }, modifier = Modifier.weight(1f).heightIn(min = 40.dp)) {
                                Text("حذف بسته", color = MoalemYarColors.Ivory, fontSize = 10.5.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("بستن", color = MoalemYarColors.GoldLight) }
        }
    )
    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = MoalemYarColors.ForestDeep,
            title = { Text("حذف بسته؟", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold) },
            text = { Text("فقط اطلاعات بسته حذف می‌شود؛ سؤال‌های آن در بانک سؤال باقی می‌مانند.", color = MoalemYarColors.Ivory, fontSize = 12.sp) },
            confirmButton = {
                Button(
                    onClick = { onDelete(target); deleteTarget = null },
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
                ) { Text("حذف بسته") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("انصراف", color = MoalemYarColors.Ivory) }
            }
        )
    }
}
