package ir.moalemyar.app.ui.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.EducationalTableData
import ir.moalemyar.app.data.local.EducationalTableType
import ir.moalemyar.app.data.local.MathExerciseType
import ir.moalemyar.app.data.local.MathGeneratorConfig
import ir.moalemyar.app.data.local.StudioGeneratorsAndValidation
import ir.moalemyar.app.data.local.StudioPayload
import ir.moalemyar.app.data.local.TableCellData
import ir.moalemyar.app.ui.home.EditableDropdownField
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits

@Composable
fun StudioMathEditorSection(
    payload: StudioPayload.WorksheetPayload,
    onUpdate: (StudioPayload.WorksheetPayload) -> Unit
) {
    var config by remember { mutableStateOf(payload.mathConfig) }
    val mathSymbols = listOf("+", "−", "×", "÷", "=", "<", ">", "≤", "≥", "⬜", "⁄", "°", "٪")

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "تنظیمات تولید قطعی تمرین ریاضی",
                    color = MoalemYarColors.ForestDeep,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp
                )

                // نوع تمرین
                EditableDropdownField(
                    value = config.exerciseType.persianLabel,
                    onValueChange = { label ->
                        MathExerciseType.entries.firstOrNull { it.persianLabel == label }?.let { t ->
                            config = config.copy(exerciseType = t)
                        }
                    },
                    label = "نوع تمرین ریاضی",
                    options = MathExerciseType.entries.map { it.persianLabel },
                    modifier = Modifier.fillMaxWidth(),
                    isLightSurface = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = config.count.toString(),
                        onValueChange = { config = config.copy(count = it.toIntOrNull()?.coerceIn(1, 25) ?: 8) },
                        label = { Text("تعداد سؤال") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = config.minValue.toString(),
                        onValueChange = { config = config.copy(minValue = it.toIntOrNull() ?: 1) },
                        label = { Text("حداقل عدد") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = config.maxValue.toString(),
                        onValueChange = { config = config.copy(maxValue = it.toIntOrNull() ?: 99) },
                        label = { Text("حداکثر عدد") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("نمایش شکل و دیاگرام هندسی/کسر", fontSize = 11.5.sp, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold)
                    Switch(
                        checked = config.includeVectorDiagram,
                        onCheckedChange = { config = config.copy(includeVectorDiagram = it) }
                    )
                }

                Button(
                    onClick = {
                        val newBlocks = StudioGeneratorsAndValidation.generateMathBlocks(config)
                        onUpdate(payload.copy(blocks = newBlocks, mathConfig = config))
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("تولید تمرین‌های جدید ریاضی", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }
            }
        }

        // نوار ابزار درج سریع نمادهای ریاضی
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MoalemYarColors.ForestDeep.copy(alpha = 0.9f))
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("نمادهای سریع ریاضی:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(mathSymbols) { sym ->
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MoalemYarColors.Emerald)
                                .clickable {
                                    // درج نماد در اولین بلوک یا انتها
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(sym, color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudioTableEditorSection(
    payload: StudioPayload.TablePayload,
    onUpdate: (StudioPayload.TablePayload) -> Unit
) {
    var table by remember { mutableStateOf(payload.table) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("تنظیمات ساختار جدول آموزشی", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)

                    EditableDropdownField(
                        value = table.tableType.persianLabel,
                        onValueChange = { label ->
                            EducationalTableType.entries.firstOrNull { it.persianLabel == label }?.let { t ->
                                table = table.copy(tableType = t)
                            }
                        },
                        label = "نوع جدول",
                        options = EducationalTableType.entries.map { it.persianLabel },
                        modifier = Modifier.fillMaxWidth(),
                        isLightSurface = true
                    )

                    OutlinedTextField(
                        value = table.caption,
                        onValueChange = { table = table.copy(caption = it); onUpdate(StudioPayload.TablePayload(table)) },
                        label = { Text("عنوان / شرح بالای جدول") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = table.rows.toString(),
                            onValueChange = { r ->
                                val n = r.toIntOrNull()?.coerceIn(1, 30) ?: 4
                                table = table.copy(rows = n, rowHeightsPt = List(n) { 30f })
                                onUpdate(StudioPayload.TablePayload(table))
                            },
                            label = { Text("تعداد ردیف") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = table.cols.toString(),
                            onValueChange = { c ->
                                val n = c.toIntOrNull()?.coerceIn(1, 12) ?: 3
                                table = table.copy(cols = n, columnWeights = List(n) { 1f })
                                onUpdate(StudioPayload.TablePayload(table))
                            },
                            label = { Text("تعداد ستون") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            Text("ویرایش محتوای سلول‌ها:", color = MoalemYarColors.Ivory, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }

        items(table.rows) { r ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ردیف ${(r + 1).toPersianDigits()}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (c in 0 until table.cols) {
                            val cell = table.cellAt(r, c) ?: TableCellData(r, c)
                            OutlinedTextField(
                                value = cell.text,
                                onValueChange = { txt ->
                                    val nextCells = table.cells.filterNot { it.row == r && it.col == c } + cell.copy(text = txt)
                                    table = table.copy(cells = nextCells)
                                    onUpdate(StudioPayload.TablePayload(table))
                                },
                                label = { Text("ستون ${c + 1}") },
                                modifier = Modifier.width(130.dp),
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
