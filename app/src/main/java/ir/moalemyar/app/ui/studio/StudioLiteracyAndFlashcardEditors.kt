package ir.moalemyar.app.ui.studio

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.DictationChoiceItem
import ir.moalemyar.app.data.local.DictationGroupItem
import ir.moalemyar.app.data.local.DictationMissingItem
import ir.moalemyar.app.data.local.FlashcardItem
import ir.moalemyar.app.data.local.StudioAssetsManager
import ir.moalemyar.app.data.local.StudioBlock
import ir.moalemyar.app.data.local.StudioBlockType
import ir.moalemyar.app.data.local.StudioPayload
import ir.moalemyar.app.data.local.StudioProjectRecord
import ir.moalemyar.app.data.local.VocabItem
import ir.moalemyar.app.ui.home.EditableDropdownField
import ir.moalemyar.app.ui.home.lightCardFieldColors
import ir.moalemyar.app.ui.home.myClassFieldColors
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import ir.moalemyar.app.ui.theme.toPersianDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioReadingEditorSection(
    payload: StudioPayload.ReadingPayload,
    onUpdate: (StudioPayload.ReadingPayload) -> Unit,
    onTextUpdate: (StudioPayload.ReadingPayload) -> Unit = onUpdate
) {
    val r = payload.reading
    val fieldColors = lightCardFieldColors()
    val passageTypes = listOf("داستان کوتاه", "متن علمی", "گزارش", "شعر", "گفت‌وگو", "متن آموزشی")
    val readingLevels = listOf("ساده", "مناسب پایه", "چالشی")
    val wordCount = remember(r.passageText) {
        r.passageText.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
    val estimatedSeconds = remember(wordCount, r.fluencyTargetWpm) {
        if (wordCount > 0 && r.fluencyTargetWpm > 0) ((wordCount * 60f) / r.fluencyTargetWpm).toInt().coerceAtLeast(1) else 0
    }

    fun patch(next: ir.moalemyar.app.data.local.ReadingMaterialData) = onUpdate(StudioPayload.ReadingPayload(next))
    fun patchText(next: ir.moalemyar.app.data.local.ReadingMaterialData) = onTextUpdate(StudioPayload.ReadingPayload(next))

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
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
                    Text("ویرایش متن خوانداری و درک مطلب", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)

                    OutlinedTextField(
                        value = r.passageTitle,
                        onValueChange = { patchText(r.copy(passageTitle = it)) },
                        label = { Text("عنوان متن خوانداری") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EditableDropdownField(
                            value = r.passageType,
                            onValueChange = { patch(r.copy(passageType = it)) },
                            label = "نوع متن",
                            options = passageTypes,
                            modifier = Modifier.weight(1f),
                            isLightSurface = true
                        )
                        EditableDropdownField(
                            value = r.readingLevel,
                            onValueChange = { patch(r.copy(readingLevel = it)) },
                            label = "سطح دشواری",
                            options = readingLevels,
                            modifier = Modifier.weight(1f),
                            isLightSurface = true
                        )
                    }

                    OutlinedTextField(
                        value = r.passageText,
                        onValueChange = { patchText(r.copy(passageText = it)) },
                        label = { Text("متن اصلی داستان یا درس") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 8
                    )

                    if (wordCount > 0) {
                        val timeText = if (estimatedSeconds > 0) {
                            val mins = estimatedSeconds / 60
                            val secs = estimatedSeconds % 60
                            val formatted = if (mins > 0 && secs > 0) "${mins.toPersianDigits()} دقیقه و ${secs.toPersianDigits()} ثانیه"
                            else if (mins > 0) "${mins.toPersianDigits()} دقیقه"
                            else "${secs.toPersianDigits()} ثانیه"
                            " • زمان تقریبی خواندن: $formatted"
                        } else ""
                        Text(
                            text = "تعداد واژه‌ها: ${wordCount.toPersianDigits()} واژه$timeText",
                            color = MoalemYarColors.Emerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = if (r.fluencyTargetWpm > 0) r.fluencyTargetWpm.toString() else "",
                            onValueChange = { v ->
                                val num = v.filter(Char::isDigit).toIntOrNull()?.coerceIn(0, 300) ?: 0
                                patchText(r.copy(fluencyTargetWpm = num))
                            },
                            label = { Text("هدف روان‌خوانی (کلمه/دقیقه)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = r.teacherInstructions,
                        onValueChange = { patchText(r.copy(teacherInstructions = it)) },
                        label = { Text("راهنمای معلم برای اجرای خواندن (اختیاری)") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("نمایش خطوط پاسخ زیر تمرین‌ها", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep)
                        Switch(
                            checked = r.showWritingLines,
                            onCheckedChange = { patch(r.copy(showWritingLines = it)) },
                            colors = SwitchDefaults.colors(checkedTrackColor = MoalemYarColors.Emerald, checkedThumbColor = MoalemYarColors.GoldLight)
                        )
                    }

                    OutlinedTextField(
                        value = r.mainIdeaPrompt,
                        onValueChange = { patchText(r.copy(mainIdeaPrompt = it)) },
                        label = { Text("پرسش پیام یا موضوع اصلی") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = r.mainIdeaAnswer,
                        onValueChange = { patchText(r.copy(mainIdeaAnswer = it)) },
                        label = { Text("پاسخ نمونه پیام اصلی (نسخه معلم)") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // واژگان جدید
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("واژگان کلیدی (${r.vocabItems.size.toPersianDigits()})", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                        TextButton(
                            onClick = { patch(r.copy(vocabItems = r.vocabItems + VocabItem("", "", ""))) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                            Text("افزودن واژه", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    r.vocabItems.forEachIndexed { idx, v ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = v.word,
                                    onValueChange = { txt ->
                                        val next = r.vocabItems.toMutableList().apply { set(idx, v.copy(word = txt)) }
                                        patchText(r.copy(vocabItems = next))
                                    },
                                    label = { Text("واژه") },
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = v.meaning,
                                    onValueChange = { txt ->
                                        val next = r.vocabItems.toMutableList().apply { set(idx, v.copy(meaning = txt)) }
                                        patchText(r.copy(vocabItems = next))
                                    },
                                    label = { Text("معنی") },
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        val next = r.vocabItems.toMutableList().apply { removeAt(idx) }
                                        patch(r.copy(vocabItems = next))
                                    }
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "حذف واژه", tint = Color(0xFF9E2A2B), modifier = Modifier.size(18.dp))
                                }
                            }
                            OutlinedTextField(
                                value = v.example,
                                onValueChange = { txt ->
                                    val next = r.vocabItems.toMutableList().apply { set(idx, v.copy(example = txt)) }
                                    patchText(r.copy(vocabItems = next))
                                },
                                label = { Text("جمله نمونه (اختیاری)") },
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // مرتب‌سازی جمله‌ها
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("جمله‌های به‌هم‌ریخته (${r.sentenceOrderItems.size.toPersianDigits()})", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                        TextButton(
                            onClick = { patch(r.copy(sentenceOrderItems = r.sentenceOrderItems + "")) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                            Text("افزودن جمله", color = MoalemYarColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    r.sentenceOrderItems.forEachIndexed { idx, s ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedTextField(
                                value = s,
                                onValueChange = { txt ->
                                    val next = r.sentenceOrderItems.toMutableList().apply { set(idx, txt) }
                                    patchText(r.copy(sentenceOrderItems = next))
                                },
                                label = { Text("جمله ${(idx + 1).toPersianDigits()}") },
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    val next = r.sentenceOrderItems.toMutableList().apply { removeAt(idx) }
                                    patch(r.copy(sentenceOrderItems = next))
                                }
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف جمله", tint = Color(0xFF9E2A2B), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // سؤالات درک مطلب
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("سؤالات درک مطلب (${r.comprehensionQuestions.size.toPersianDigits()})", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                        Button(
                            onClick = {
                                val q = StudioBlock(id = "rq_${System.nanoTime()}", type = StudioBlockType.SHORT_ANSWER, text = "")
                                patch(r.copy(comprehensionQuestions = r.comprehensionQuestions + q))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("سؤال جدید", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    r.comprehensionQuestions.forEachIndexed { idx, q ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White)
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("سؤال ${(idx + 1).toPersianDigits()}", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MoalemYarColors.ForestDeep)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        enabled = idx > 0,
                                        onClick = {
                                            val next = r.comprehensionQuestions.toMutableList().apply {
                                                val tmp = get(idx); set(idx, get(idx - 1)); set(idx - 1, tmp)
                                            }
                                            patch(r.copy(comprehensionQuestions = next))
                                        }
                                    ) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = "انتقال به بالا", tint = if (idx > 0) MoalemYarColors.ForestDeep else Color.Gray, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        enabled = idx < r.comprehensionQuestions.lastIndex,
                                        onClick = {
                                            val next = r.comprehensionQuestions.toMutableList().apply {
                                                val tmp = get(idx); set(idx, get(idx + 1)); set(idx + 1, tmp)
                                            }
                                            patch(r.copy(comprehensionQuestions = next))
                                        }
                                    ) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = "انتقال به پایین", tint = if (idx < r.comprehensionQuestions.lastIndex) MoalemYarColors.ForestDeep else Color.Gray, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            val next = r.comprehensionQuestions.toMutableList().apply { removeAt(idx) }
                                            patch(r.copy(comprehensionQuestions = next))
                                        }
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف سؤال", tint = Color(0xFF9E2A2B), modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    StudioBlockType.SHORT_ANSWER,
                                    StudioBlockType.LONG_ANSWER,
                                    StudioBlockType.MULTIPLE_CHOICE,
                                    StudioBlockType.TRUE_FALSE
                                ).forEach { qt ->
                                    FilterChip(
                                        selected = q.type == qt,
                                        onClick = {
                                            val updated = if (qt == StudioBlockType.MULTIPLE_CHOICE && q.options.isEmpty()) {
                                                q.copy(type = qt, options = listOf("گزینه ۱", "گزینه ۲", "گزینه ۳", "گزینه ۴"), writingLines = 0)
                                            } else if (qt == StudioBlockType.TRUE_FALSE) {
                                                q.copy(type = qt, writingLines = 0)
                                            } else {
                                                q.copy(type = qt, writingLines = if (qt == StudioBlockType.LONG_ANSWER) 4 else 2)
                                            }
                                            val next = r.comprehensionQuestions.toMutableList().apply { set(idx, updated) }
                                            patch(r.copy(comprehensionQuestions = next))
                                        },
                                        label = { Text(qt.persianLabel, fontSize = 10.sp) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = q.text,
                                onValueChange = { txt ->
                                    val next = r.comprehensionQuestions.toMutableList().apply { set(idx, q.copy(text = txt)) }
                                    patchText(r.copy(comprehensionQuestions = next))
                                },
                                label = { Text("صورت سؤال") },
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (q.type == StudioBlockType.MULTIPLE_CHOICE) {
                                OutlinedTextField(
                                    value = q.options.joinToString("\n"),
                                    onValueChange = { raw ->
                                        val opts = if (raw.isBlank()) emptyList() else raw.lines()
                                        val next = r.comprehensionQuestions.toMutableList().apply { set(idx, q.copy(options = opts)) }
                                        patchText(r.copy(comprehensionQuestions = next))
                                    },
                                    label = { Text("گزینه‌ها (هر خط یک گزینه)") },
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 4
                                )
                            } else if (q.type == StudioBlockType.SHORT_ANSWER || q.type == StudioBlockType.LONG_ANSWER) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("تعداد خط پاسخ:", fontSize = 10.5.sp, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold)
                                    listOf(0, 1, 2, 3, 4, 6).forEach { ln ->
                                        FilterChip(
                                            selected = q.writingLines == ln,
                                            onClick = {
                                                val next = r.comprehensionQuestions.toMutableList().apply { set(idx, q.copy(writingLines = ln)) }
                                                patch(r.copy(comprehensionQuestions = next))
                                            },
                                            label = { Text(ln.toPersianDigits(), fontSize = 10.sp) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            }
                            if (q.type == StudioBlockType.MULTIPLE_CHOICE && q.options.any { it.isNotBlank() }) {
                                Text("انتخاب گزینه صحیح:", fontSize = 10.5.sp, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    q.options.filter { it.isNotBlank() }.forEach { opt ->
                                        FilterChip(
                                            selected = q.answerKey == opt,
                                            onClick = {
                                                val next = r.comprehensionQuestions.toMutableList().apply { set(idx, q.copy(answerKey = opt)) }
                                                patch(r.copy(comprehensionQuestions = next))
                                            },
                                            label = { Text(opt, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                }
                            } else {
                                OutlinedTextField(
                                    value = q.answerKey,
                                    onValueChange = { ans ->
                                        val next = r.comprehensionQuestions.toMutableList().apply { set(idx, q.copy(answerKey = ans)) }
                                        patchText(r.copy(comprehensionQuestions = next))
                                    },
                                    label = { Text("پاسخ نمونه (نسخه معلم)") },
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private val dictationModeOptions = listOf(
    "word_list" to "فهرست واژه",
    "sentence_list" to "جمله‌ها",
    "passage" to "متن املا",
    "missing_letter" to "حروف جاافتاده",
    "correct_word" to "انتخاب واژه درست",
    "classification" to "دسته‌بندی واژگان"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioDictationEditorSection(
    payload: StudioPayload.DictationPayload,
    onUpdate: (StudioPayload.DictationPayload) -> Unit,
    onTextUpdate: (StudioPayload.DictationPayload) -> Unit = onUpdate
) {
    val d = payload.dictation
    val fieldColors = lightCardFieldColors()
    val currentModeLabel = dictationModeOptions.firstOrNull { it.first == d.mode }?.second ?: "فهرست واژه"
    var showBulkWordDialog by remember { mutableStateOf(false) }
    var bulkWordText by remember { mutableStateOf("") }

    fun patch(next: ir.moalemyar.app.data.local.DictationMaterialData) = onUpdate(StudioPayload.DictationPayload(next))
    fun patchText(next: ir.moalemyar.app.data.local.DictationMaterialData) = onTextUpdate(StudioPayload.DictationPayload(next))

    val otherModesWithData = remember(d) {
        buildList {
            if (d.mode != "word_list" && d.wordList.any { it.isNotBlank() }) add("فهرست واژه")
            if (d.mode != "sentence_list" && d.sentences.any { it.isNotBlank() }) add("جمله‌ها")
            if (d.mode != "passage" && d.passage.isNotBlank()) add("متن املا")
            if (d.mode != "missing_letter" && d.missingLetterItems.isNotEmpty()) add("حروف جاافتاده")
            if (d.mode != "correct_word" && d.correctWordItems.isNotEmpty()) add("انتخاب واژه درست")
            if (d.mode != "classification" && d.classificationGroups.isNotEmpty()) add("دسته‌بندی واژگان")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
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
                    Text("تنظیمات تمرین املا و واژه‌آموزی", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)

                    EditableDropdownField(
                        value = currentModeLabel,
                        onValueChange = { label ->
                            val code = dictationModeOptions.firstOrNull { it.second == label }?.first ?: "word_list"
                            patch(d.copy(mode = code))
                        },
                        label = "نوع تمرین املا",
                        options = dictationModeOptions.map { it.second },
                        modifier = Modifier.fillMaxWidth(),
                        isLightSurface = true
                    )

                    if (otherModesWithData.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MoalemYarColors.Gold.copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "در چاپ فقط حالت فعال («$currentModeLabel») چاپ می‌شود. داده ذخیره‌شده در حالت‌های دیگر (${otherModesWithData.joinToString("، ")}) محفوظ است.",
                                color = MoalemYarColors.ForestDeep,
                                fontSize = 10.5.sp,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = d.lessonTitle,
                            onValueChange = { patchText(d.copy(lessonTitle = it)) },
                            label = { Text("عنوان درس") },
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = d.chapter,
                            onValueChange = { patchText(d.copy(chapter = it)) },
                            label = { Text("فصل") },
                            colors = fieldColors,
                            modifier = Modifier.weight(0.7f)
                        )
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("سطح:", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep, modifier = Modifier.align(Alignment.CenterVertically))
                        listOf("آسان", "متوسط", "دشوار").forEach { lvl ->
                            FilterChip(
                                selected = d.difficulty == lvl,
                                onClick = { patch(d.copy(difficulty = lvl)) },
                                label = { Text(lvl) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MoalemYarColors.Emerald,
                                    selectedLabelColor = MoalemYarColors.GoldLight
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }

                    if (d.mode == "word_list" || d.mode == "sentence_list") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "حالت آزمون املا (مخفی‌سازی واژه‌ها در برگه دانش‌آموز)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MoalemYarColors.ForestDeep,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = d.examHideWords,
                                onCheckedChange = { patch(d.copy(examHideWords = it)) },
                                colors = SwitchDefaults.colors(checkedTrackColor = MoalemYarColors.Emerald, checkedThumbColor = MoalemYarColors.GoldLight)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = d.teacherReferenceNote,
                        onValueChange = { patchText(d.copy(teacherReferenceNote = it)) },
                        label = { Text("یادداشت مرجع معلم (چاپ فقط در نسخه معلم)") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2
                    )
                }
            }
        }

        // فقط بخش حالت فعال نمایش داده می‌شود تا ویرایشگر و چاپ دقیقاً هماهنگ باشند
        when (d.mode) {
            "word_list" -> item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("فهرست کلمات املا (${d.wordList.count { it.isNotBlank() }.toPersianDigits()} واژه)", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp, color = MoalemYarColors.ForestDeep)
                            TextButton(
                                onClick = { bulkWordText = ""; showBulkWordDialog = true },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.ContentPaste, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("افزودن گروهی", color = MoalemYarColors.Emerald, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                        if (d.examHideWords) {
                            Text("در نسخه دانش‌آموز به‌جای واژه‌ها، خانه‌های شماره‌دار خالی برای نوشتن چاپ می‌شود.", fontSize = 10.5.sp, color = MoalemYarColors.Emerald)
                        }
                        OutlinedTextField(
                            value = d.wordList.joinToString("\n"),
                            onValueChange = { lines -> patchText(d.copy(wordList = if (lines.isBlank()) emptyList() else lines.lines())) },
                            label = { Text("هر خط یک کلمه") },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 8
                        )
                    }
                }
            }

            "sentence_list" -> item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("جمله‌های املا (${d.sentences.count { it.isNotBlank() }.toPersianDigits()} جمله)", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp, color = MoalemYarColors.ForestDeep)
                        Text(
                            text = if (d.examHideWords) "در نسخه دانش‌آموز متن جمله مخفی و فقط خط‌چین نوشتن چاپ می‌شود." else "زیر هر جمله یک خط‌چین برای رونویسی و تمرین دانش‌آموز چاپ می‌شود.",
                            fontSize = 10.5.sp,
                            color = MoalemYarColors.Emerald
                        )
                        OutlinedTextField(
                            value = d.sentences.joinToString("\n"),
                            onValueChange = { lines -> patchText(d.copy(sentences = if (lines.isBlank()) emptyList() else lines.lines())) },
                            label = { Text("هر خط یک جمله کامل") },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 8
                        )
                    }
                }
            }

            "passage" -> item {
                val pWords = d.passage.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                val autoLines = (pWords / 7).coerceIn(5, 16)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("متن کامل املا", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp, color = MoalemYarColors.ForestDeep)
                        if (pWords > 0) {
                            Text(
                                text = "${pWords.toPersianDigits()} واژه • تعداد خطوط نوشتن در نسخه دانش‌آموز: ${autoLines.toPersianDigits()} خط",
                                fontSize = 10.5.sp,
                                color = MoalemYarColors.Emerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedTextField(
                            value = d.passage,
                            onValueChange = { patchText(d.copy(passage = it)) },
                            label = { Text("متن املا برای خواندن در کلاس") },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 10
                        )
                    }
                }
            }

            "missing_letter" -> item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("تمرین حروف جاافتاده (${d.missingLetterItems.size.toPersianDigits()})", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp, color = MoalemYarColors.ForestDeep)
                            TextButton(
                                onClick = { patch(d.copy(missingLetterItems = d.missingLetterItems + DictationMissingItem("", "", ""))) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                                Text("افزودن مورد", color = MoalemYarColors.Emerald, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                        d.missingLetterItems.forEachIndexed { idx, item ->
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.White).padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = item.partialWord,
                                        onValueChange = { txt ->
                                            val next = d.missingLetterItems.toMutableList().apply { set(idx, item.copy(partialWord = txt)) }
                                            patchText(d.copy(missingLetterItems = next))
                                        },
                                        label = { Text("واژه ناقص (مثل: مـ...ـدرسه)") },
                                        colors = fieldColors,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = item.fullWord,
                                        onValueChange = { txt ->
                                            val next = d.missingLetterItems.toMutableList().apply { set(idx, item.copy(fullWord = txt)) }
                                            patchText(d.copy(missingLetterItems = next))
                                        },
                                        label = { Text("پاسخ کامل") },
                                        colors = fieldColors,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = {
                                        val next = d.missingLetterItems.toMutableList().apply { removeAt(idx) }
                                        patch(d.copy(missingLetterItems = next))
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = Color(0xFF9E2A2B), modifier = Modifier.size(18.dp))
                                    }
                                }
                                OutlinedTextField(
                                    value = item.hint,
                                    onValueChange = { txt ->
                                        val next = d.missingLetterItems.toMutableList().apply { set(idx, item.copy(hint = txt)) }
                                        patchText(d.copy(missingLetterItems = next))
                                    },
                                    label = { Text("راهنما (در PDF زیر واژه چاپ می‌شود)") },
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            "correct_word" -> item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("انتخاب واژه درست (${d.correctWordItems.size.toPersianDigits()})", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp, color = MoalemYarColors.ForestDeep)
                            TextButton(
                                onClick = { patch(d.copy(correctWordItems = d.correctWordItems + DictationChoiceItem("", listOf("", ""), ""))) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                                Text("افزودن مورد", color = MoalemYarColors.Emerald, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                        d.correctWordItems.forEachIndexed { idx, item ->
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.White).padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = item.prompt,
                                        onValueChange = { txt ->
                                            val next = d.correctWordItems.toMutableList().apply { set(idx, item.copy(prompt = txt)) }
                                            patchText(d.copy(correctWordItems = next))
                                        },
                                        label = { Text("جمله یا راهنما") },
                                        colors = fieldColors,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = {
                                        val next = d.correctWordItems.toMutableList().apply { removeAt(idx) }
                                        patch(d.copy(correctWordItems = next))
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف", tint = Color(0xFF9E2A2B), modifier = Modifier.size(18.dp))
                                    }
                                }
                                OutlinedTextField(
                                    value = item.options.joinToString(" ، "),
                                    onValueChange = { txt ->
                                        val opts = txt.split("،", ",").map { it.trim() }
                                        val next = d.correctWordItems.toMutableList().apply { set(idx, item.copy(options = opts)) }
                                        patchText(d.copy(correctWordItems = next))
                                    },
                                    label = { Text("گزینه‌ها (با ویرگول جدا کنید)") },
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                val nonBlankOpts = item.options.filter { it.isNotBlank() }
                                if (nonBlankOpts.isNotEmpty()) {
                                    Text("واژه صحیح (نسخه معلم):", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        nonBlankOpts.forEach { opt ->
                                            FilterChip(
                                                selected = item.correctWord == opt,
                                                onClick = {
                                                    val next = d.correctWordItems.toMutableList().apply { set(idx, item.copy(correctWord = opt)) }
                                                    patch(d.copy(correctWordItems = next))
                                                },
                                                label = { Text(opt, fontSize = 10.5.sp) },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                    }
                                } else {
                                    OutlinedTextField(
                                        value = item.correctWord,
                                        onValueChange = { txt ->
                                            val next = d.correctWordItems.toMutableList().apply { set(idx, item.copy(correctWord = txt)) }
                                            patchText(d.copy(correctWordItems = next))
                                        },
                                        label = { Text("واژه صحیح (نسخه معلم)") },
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            "classification" -> item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("دسته‌بندی واژگان (${d.classificationGroups.size.toPersianDigits()})", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp, color = MoalemYarColors.ForestDeep)
                            TextButton(
                                onClick = { patch(d.copy(classificationGroups = d.classificationGroups + DictationGroupItem("", emptyList()))) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                                Text("افزودن دسته", color = MoalemYarColors.Emerald, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MoalemYarColors.Emerald.copy(alpha = 0.08f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "در نسخه دانش‌آموز، همه واژه‌ها به‌صورت خودکار مخلوط شده و در کادر «بانک واژگان» بالای برگه چاپ می‌شوند.",
                                fontSize = 10.5.sp,
                                color = MoalemYarColors.ForestDeep,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        d.classificationGroups.forEachIndexed { idx, grp ->
                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.White).padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = grp.groupTitle,
                                        onValueChange = { txt ->
                                            val next = d.classificationGroups.toMutableList().apply { set(idx, grp.copy(groupTitle = txt)) }
                                            patchText(d.copy(classificationGroups = next))
                                        },
                                        label = { Text("نام دسته") },
                                        colors = fieldColors,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = {
                                        val next = d.classificationGroups.toMutableList().apply { removeAt(idx) }
                                        patch(d.copy(classificationGroups = next))
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف دسته", tint = Color(0xFF9E2A2B), modifier = Modifier.size(18.dp))
                                    }
                                }
                                OutlinedTextField(
                                    value = grp.words.joinToString(" ، "),
                                    onValueChange = { txt ->
                                        val ws = txt.split("،", ",").map { it.trim() }.filter { it.isNotBlank() }
                                        val next = d.classificationGroups.toMutableList().apply { set(idx, grp.copy(words = ws)) }
                                        patchText(d.copy(classificationGroups = next))
                                    },
                                    label = { Text("واژه‌های این دسته (با ویرگول جدا کنید)") },
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBulkWordDialog) {
        AlertDialog(
            onDismissRequest = { showBulkWordDialog = false },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.Ivory,
            title = { Text("افزودن گروهی واژگان", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("واژه‌ها را با ویرگول، فاصله خط یا سطر جدید وارد کنید:", fontSize = 11.5.sp)
                    OutlinedTextField(
                        value = bulkWordText,
                        onValueChange = { bulkWordText = it },
                        label = { Text("مثال: مدرسه، کتاب، دفتر") },
                        colors = myClassFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        maxLines = 6
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val added = bulkWordText.split(Regex("[،,\n؛;]"))
                            .map { it.trim() }
                            .filter { it.isNotBlank() }
                        if (added.isNotEmpty()) {
                            patch(d.copy(wordList = d.wordList.filter { it.isNotBlank() } + added))
                        }
                        showBulkWordDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("افزودن", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBulkWordDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("انصراف", color = MoalemYarColors.Ivory)
                }
            }
        )
    }
}

private fun parseBulkFlashcards(raw: String): List<FlashcardItem> {
    val separators = Regex("[|;=\t:]")
    val seed = System.nanoTime()
    return raw.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .mapNotNull { line ->
            val parts = line.split(separators, limit = 2)
            if (parts.size < 2) return@mapNotNull null
            val front = parts[0].trim()
            val back = parts[1].trim()
            if (front.isEmpty() || back.isEmpty()) return@mapNotNull null
            front to back
        }
        .mapIndexed { idx, (front, back) ->
            FlashcardItem(
                id = "fc_${seed}_$idx",
                frontText = front,
                backText = back
            )
        }
        .toList()
}

private fun generateMultiplicationFlashcards(tables: Set<Int>): List<FlashcardItem> {
    val seed = System.nanoTime()
    val out = mutableListOf<FlashcardItem>()
    tables.sorted().forEach { a ->
        for (b in 1..10) {
            out += FlashcardItem(
                id = "fc_mul_${seed}_${a}_$b",
                frontText = "${a.toPersianDigits()} × ${b.toPersianDigits()} = ؟",
                backText = (a * b).toPersianDigits(),
                category = "جدول ضرب ${a.toPersianDigits()}"
            )
        }
    }
    return out
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioFlashcardEditorSection(
    payload: StudioPayload.FlashcardPayload,
    onUpdate: (StudioPayload.FlashcardPayload) -> Unit,
    onStartStudy: (() -> Unit)? = null
) {
    val fc = payload.flashcardSet
    val fieldColors = lightCardFieldColors()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeImageCardId by remember { mutableStateOf<String?>(null) }
    var showAssetPickerForCardId by remember { mutableStateOf<String?>(null) }
    var showBulkPasteDialog by remember { mutableStateOf(false) }
    var showMathGenDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val cardId = activeImageCardId
        if (uri != null && cardId != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) { runCatching { StudioAssetsManager.importImageFromUri(context, uri) } }
                res.onSuccess { asset ->
                    val next = fc.cards.map { if (it.id == cardId) it.copy(imageAssetId = asset.id, imagePath = asset.filePath) else it }
                    onUpdate(StudioPayload.FlashcardPayload(fc.copy(cards = next)))
                }
            }
        }
    }

    val normalizedQuery = searchQuery.trim()
    val filteredCards = remember(fc.cards, normalizedQuery) {
        if (normalizedQuery.isEmpty()) fc.cards
        else fc.cards.filter { card ->
            card.frontText.contains(normalizedQuery, ignoreCase = true) ||
                card.backText.contains(normalizedQuery, ignoreCase = true) ||
                card.category.contains(normalizedQuery, ignoreCase = true)
        }
    }

    fun updateCardById(cardId: String, transform: (FlashcardItem) -> FlashcardItem) {
        val next = fc.cards.map { if (it.id == cardId) transform(it) else it }
        onUpdate(StudioPayload.FlashcardPayload(fc.copy(cards = next)))
    }

    fun moveCardById(cardId: String, delta: Int) {
        val realIdx = fc.cards.indexOfFirst { it.id == cardId }
        val targetIdx = realIdx + delta
        if (realIdx < 0 || targetIdx !in fc.cards.indices) return
        val next = fc.cards.toMutableList().apply {
            val tmp = get(realIdx)
            set(realIdx, get(targetIdx))
            set(targetIdx, tmp)
        }
        onUpdate(StudioPayload.FlashcardPayload(fc.copy(cards = next)))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "تنظیمات مجموعه فلش‌کارت",
                            color = MoalemYarColors.ForestDeep,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        if (onStartStudy != null) {
                            Button(
                                onClick = onStartStudy,
                                enabled = fc.cards.isNotEmpty(),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.heightIn(min = 48.dp).testTag("flashcard_editor_study_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("تست و مطالعه", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = fc.collectionTopic,
                        onValueChange = { onUpdate(StudioPayload.FlashcardPayload(fc.copy(collectionTopic = it))) },
                        label = { Text("موضوع مجموعه (مثال: جدول ضرب، واژگان درس ۳)") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("چاپ پشت‌ورو (در صورت انتخاب حالت دوطرفه)", fontSize = 11.5.sp, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Switch(
                            checked = fc.includeFrontAndBackInPdf,
                            onCheckedChange = { onUpdate(StudioPayload.FlashcardPayload(fc.copy(includeFrontAndBackInPdf = it))) },
                            colors = SwitchDefaults.colors(checkedTrackColor = MoalemYarColors.Emerald, checkedThumbColor = MoalemYarColors.GoldLight)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("نمایش خطوط برش و خط تا", fontSize = 11.5.sp, color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Switch(
                            checked = fc.showCutGuides,
                            onCheckedChange = { onUpdate(StudioPayload.FlashcardPayload(fc.copy(showCutGuides = it))) },
                            colors = SwitchDefaults.colors(checkedTrackColor = MoalemYarColors.Emerald, checkedThumbColor = MoalemYarColors.GoldLight)
                        )
                    }
                    Text(
                        "حالت چاپ (پشت‌ورو آینه‌ای، تاکردنی کنار هم یا فقط روی کارت)، جهت برگرداندن کاغذ و شبکه کارت‌ها از بخش «PDF ← تنظیمات صفحه» قابل تنظیم است.",
                        fontSize = 10.5.sp,
                        color = MoalemYarColors.MutedInk
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (normalizedQuery.isEmpty()) {
                            "کارت‌ها (${fc.cards.size.toPersianDigits()} کارت)"
                        } else {
                            "نتایج فیلتر (${filteredCards.size.toPersianDigits()} از ${fc.cards.size.toPersianDigits()})"
                        },
                        color = MoalemYarColors.Ivory,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Button(
                        onClick = {
                            val newCard = FlashcardItem(
                                id = "fc_${System.nanoTime()}",
                                frontText = "روی کارت جدید",
                                backText = "پشت کارت"
                            )
                            onUpdate(StudioPayload.FlashcardPayload(fc.copy(cards = fc.cards + newCard)))
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("flashcard_add_card_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("افزودن کارت", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { showBulkPasteDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MoalemYarColors.GoldLight),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("flashcard_bulk_paste_button")
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp), tint = MoalemYarColors.GoldLight)
                        Spacer(Modifier.width(4.dp))
                        Text("افزودن گروهی سریع", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { showMathGenDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MoalemYarColors.GoldLight),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("flashcard_math_gen_button")
                    ) {
                        Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(16.dp), tint = MoalemYarColors.GoldLight)
                        Spacer(Modifier.width(4.dp))
                        Text("ساخت جدول ضرب", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (fc.cards.size >= 6) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("جست‌وجو در روی کارت، پشت کارت یا دسته") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MoalemYarColors.GoldLight) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "پاک کردن جست‌وجو", tint = MoalemYarColors.GoldLight)
                                }
                            }
                        },
                        singleLine = true,
                        colors = myClassFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("flashcard_search_input")
                    )
                }
            }
        }

        if (filteredCards.isEmpty() && normalizedQuery.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
                ) {
                    Text(
                        "کارتی مطابق «$normalizedQuery» پیدا نشد.",
                        color = MoalemYarColors.MutedInk,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(18.dp)
                    )
                }
            }
        }

        itemsIndexed(filteredCards, key = { _, c -> c.id }) { _, card ->
            val realIdx = fc.cards.indexOfFirst { it.id == card.id }
            var showExtra by remember(card.id) { mutableStateOf(card.hint.isNotBlank() || card.example.isNotBlank() || card.category.isNotBlank()) }
            val bmp by produceState<android.graphics.Bitmap?>(initialValue = null, card.imagePath) {
                value = if (card.imagePath.isNotBlank()) {
                    withContext(Dispatchers.IO) { StudioAssetsManager.loadAssetBitmap(context, card.imagePath, maxSidePx = 320) }
                } else null
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "کارت ${(realIdx + 1).toPersianDigits()}" + if (card.category.isNotBlank()) " • ${card.category}" else "",
                            fontWeight = FontWeight.Bold,
                            color = MoalemYarColors.ForestDeep,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row {
                            if (realIdx > 0 && normalizedQuery.isEmpty()) {
                                IconButton(onClick = { moveCardById(card.id, -1) }) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = "انتقال به بالا", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (realIdx in 0 until (fc.cards.size - 1) && normalizedQuery.isEmpty()) {
                                IconButton(onClick = { moveCardById(card.id, 1) }) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = "انتقال به پایین", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = {
                                val cloned = card.copy(id = "fc_${System.nanoTime()}")
                                val next = fc.cards.toMutableList().apply {
                                    if (realIdx >= 0) add(realIdx + 1, cloned) else add(cloned)
                                }
                                onUpdate(StudioPayload.FlashcardPayload(fc.copy(cards = next)))
                            }) { Icon(Icons.Default.ContentCopy, contentDescription = "کپی کارت", tint = MoalemYarColors.ForestDeep, modifier = Modifier.size(18.dp)) }
                            IconButton(onClick = {
                                val next = fc.cards.filterNot { it.id == card.id }
                                onUpdate(StudioPayload.FlashcardPayload(fc.copy(cards = next)))
                            }) { Icon(Icons.Default.Delete, contentDescription = "حذف کارت", tint = Color(0xFF9E2A2B), modifier = Modifier.size(18.dp)) }
                        }
                    }

                    OutlinedTextField(
                        value = card.frontText,
                        onValueChange = { t -> updateCardById(card.id) { it.copy(frontText = t) } },
                        label = { Text("روی کارت (پرسش)") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = card.backText,
                        onValueChange = { t -> updateCardById(card.id) { it.copy(backText = t) } },
                        label = { Text("پشت کارت (پاسخ)") },
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (bmp != null) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Image(
                                bitmap = bmp!!.asImageBitmap(),
                                contentDescription = "تصویر کارت",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp))
                            )
                            TextButton(
                                onClick = { updateCardById(card.id) { it.copy(imageAssetId = null, imagePath = "") } },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, tint = Color(0xFF9E2A2B), modifier = Modifier.size(16.dp))
                                Text("حذف تصویر", color = Color(0xFF9E2A2B), fontSize = 11.sp)
                            }
                        }
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                activeImageCardId = card.id
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(15.dp), tint = MoalemYarColors.ForestDeep)
                            Spacer(Modifier.width(4.dp))
                            Text("تصویر از گالری", fontSize = 10.5.sp, color = MoalemYarColors.ForestDeep)
                        }
                        OutlinedButton(
                            onClick = { showAssetPickerForCardId = card.id },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("از کتابخانه", fontSize = 10.5.sp, color = MoalemYarColors.ForestDeep)
                        }
                        TextButton(
                            onClick = { showExtra = !showExtra },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(if (showExtra) "بستن جزئیات" else "راهنما / مثال / دسته", fontSize = 10.5.sp, color = MoalemYarColors.Emerald, fontWeight = FontWeight.Bold)
                            Icon(if (showExtra) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, tint = MoalemYarColors.Emerald, modifier = Modifier.size(16.dp))
                        }
                    }

                    AnimatedVisibility(visible = showExtra) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = card.hint,
                                onValueChange = { t -> updateCardById(card.id) { it.copy(hint = t) } },
                                label = { Text("راهنما (نمایش روی کارت در حالت مطالعه)") },
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = card.example,
                                onValueChange = { t -> updateCardById(card.id) { it.copy(example = t) } },
                                label = { Text("مثال یا کاربرد (پشت کارت)") },
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = card.category,
                                    onValueChange = { t -> updateCardById(card.id) { it.copy(category = t) } },
                                    label = { Text("دسته‌بندی") },
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = card.teacherNote,
                                    onValueChange = { t -> updateCardById(card.id) { it.copy(teacherNote = t) } },
                                    label = { Text("یادداشت معلم") },
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBulkPasteDialog) {
        var bulkText by remember { mutableStateOf("") }
        val parsed = remember(bulkText) { parseBulkFlashcards(bulkText) }
        AlertDialog(
            onDismissRequest = { showBulkPasteDialog = false },
            containerColor = MoalemYarColors.ForestDeep,
            title = { Text("افزودن گروهی سریع فلش‌کارت", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "هر خط را به‌صورت «روی کارت | پشت کارت» بنویسید یا جای‌گذاری کنید. جداکننده‌های مجاز: |  ;  =  :  یا Tab",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.88f),
                        fontSize = 11.5.sp
                    )
                    OutlinedTextField(
                        value = bulkText,
                        onValueChange = { bulkText = it },
                        label = { Text("فهرست کارت‌ها") },
                        placeholder = { Text("پایتخت ایران | تهران\n۷ × ۸ | ۵۶") },
                        colors = myClassFieldColors(),
                        minLines = 5,
                        maxLines = 9,
                        modifier = Modifier.fillMaxWidth().testTag("flashcard_bulk_paste_input")
                    )
                    Text(
                        text = if (parsed.isEmpty()) "هنوز کارت معتبری شناسایی نشده است." else "${parsed.size.toPersianDigits()} کارت آماده افزودن است.",
                        color = if (parsed.isEmpty()) MoalemYarColors.Ivory.copy(alpha = 0.7f) else MoalemYarColors.GoldLight,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (parsed.isNotEmpty()) {
                                    onUpdate(StudioPayload.FlashcardPayload(fc.copy(cards = parsed)))
                                    showBulkPasteDialog = false
                                }
                            },
                            enabled = parsed.isNotEmpty(),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("جایگزینی مجموعه", color = MoalemYarColors.GoldLight, fontSize = 11.sp)
                        }
                        Button(
                            onClick = {
                                if (parsed.isNotEmpty()) {
                                    onUpdate(StudioPayload.FlashcardPayload(fc.copy(cards = fc.cards + parsed)))
                                    showBulkPasteDialog = false
                                }
                            },
                            enabled = parsed.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("flashcard_bulk_append_button")
                        ) {
                            Text("افزودن به انتها", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    TextButton(onClick = { showBulkPasteDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("انصراف", color = MoalemYarColors.Ivory)
                    }
                }
            }
        )
    }

    if (showMathGenDialog) {
        var selectedTables by remember { mutableStateOf(setOf(2, 3, 4, 5)) }
        val allTables = (2..9).toList()
        val generatedCount = selectedTables.size * 10
        AlertDialog(
            onDismissRequest = { showMathGenDialog = false },
            containerColor = MoalemYarColors.ForestDeep,
            title = { Text("ساخت خودکار فلش‌کارت جدول ضرب", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("جدول‌های مورد نظر را انتخاب کنید:", color = MoalemYarColors.Ivory, fontSize = 11.5.sp)
                        TextButton(
                            onClick = {
                                selectedTables = if (selectedTables.size == allTables.size) emptySet() else allTables.toSet()
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                if (selectedTables.size == allTables.size) "لغو همه" else "انتخاب همه",
                                color = MoalemYarColors.GoldLight,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allTables.forEach { n ->
                            val isSelected = n in selectedTables
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedTables = if (isSelected) selectedTables - n else selectedTables + n
                                },
                                label = { Text("جدول ${n.toPersianDigits()}", fontSize = 11.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MoalemYarColors.Gold,
                                    selectedLabelColor = MoalemYarColors.ForestDeep,
                                    labelColor = MoalemYarColors.Ivory
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    Text(
                        "${generatedCount.toPersianDigits()} کارت (ضرب در ۱ تا ۱۰) ساخته می‌شود.",
                        color = MoalemYarColors.GoldLight,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = {
                                val generated = generateMultiplicationFlashcards(selectedTables)
                                if (generated.isNotEmpty()) {
                                    onUpdate(StudioPayload.FlashcardPayload(fc.copy(cards = generated)))
                                    showMathGenDialog = false
                                }
                            },
                            enabled = selectedTables.isNotEmpty(),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("جایگزینی مجموعه", color = MoalemYarColors.GoldLight, fontSize = 11.sp)
                        }
                        Button(
                            onClick = {
                                val generated = generateMultiplicationFlashcards(selectedTables)
                                if (generated.isNotEmpty()) {
                                    onUpdate(StudioPayload.FlashcardPayload(fc.copy(cards = fc.cards + generated)))
                                    showMathGenDialog = false
                                }
                            },
                            enabled = selectedTables.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("flashcard_math_gen_confirm")
                        ) {
                            Text("افزودن به انتها", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    TextButton(onClick = { showMathGenDialog = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("انصراف", color = MoalemYarColors.Ivory)
                    }
                }
            }
        )
    }

    val libraryCardId = showAssetPickerForCardId
    if (libraryCardId != null) {
        StudioImageAssetPickerDialog(
            onDismiss = { showAssetPickerForCardId = null },
            onSelect = { asset ->
                updateCardById(libraryCardId) { it.copy(imageAssetId = asset.id, imagePath = asset.filePath) }
                showAssetPickerForCardId = null
            }
        )
    }
}

/**
 * حالت مطالعه تعاملی و آفلاین فلش‌کارت‌ها با انیمیشن سه‌بعدی ورق‌زدن، تغییر جهت پرسش/پاسخ،
 * نوار پیشرفت، خودارزیابی (بلدم / نیاز به مرور) و کارنامه پایان جلسه.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioFlashcardStudyScreen(
    project: StudioProjectRecord,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val payload = project.payload as? StudioPayload.FlashcardPayload ?: return
    val baseCards = payload.flashcardSet.cards
    var displayCards by remember(baseCards) { mutableStateOf(baseCards) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }
    var showHint by remember { mutableStateOf(false) }
    var reverseDirection by remember { mutableStateOf(false) }
    var masteredIds by remember(baseCards) { mutableStateOf(emptySet<String>()) }
    var reviewIds by remember(baseCards) { mutableStateOf(emptySet<String>()) }
    var sessionComplete by remember { mutableStateOf(false) }

    if (displayCards.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MoalemYarGradients.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("این مجموعه هیچ فلش‌کارتی ندارد.", color = MoalemYarColors.Ivory, fontSize = 14.sp)
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("بازگشت", color = MoalemYarColors.ForestDeep)
            }
        }
        return
    }

    val safeIndex = currentIndex.coerceIn(0, displayCards.size - 1)
    val currentCard = displayCards[safeIndex]
    val cardBmp by produceState<android.graphics.Bitmap?>(initialValue = null, currentCard.imagePath) {
        value = if (currentCard.imagePath.isNotBlank()) {
            withContext(Dispatchers.IO) { StudioAssetsManager.loadAssetBitmap(context, currentCard.imagePath, maxSidePx = 640) }
        } else null
    }

    val flipRotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "flashcard_flip"
    )
    val showingAnswerSide = flipRotation > 90f
    // در حالت عادی: رو=پرسش و پشت=پاسخ | در حالت معکوس: رو=پاسخ و پشت=پرسش
    val showLogicalBack = if (reverseDirection) !showingAnswerSide else showingAnswerSide

    fun markAndAdvance(mastered: Boolean) {
        val id = currentCard.id
        if (mastered) {
            masteredIds = masteredIds + id
            reviewIds = reviewIds - id
        } else {
            reviewIds = reviewIds + id
            masteredIds = masteredIds - id
        }
        showHint = false
        isFlipped = false
        if (safeIndex < displayCards.size - 1) {
            currentIndex = safeIndex + 1
        } else {
            sessionComplete = true
        }
    }

    fun restartDeck(cards: List<FlashcardItem>, keepMastered: Boolean = false) {
        displayCards = cards
        currentIndex = 0
        isFlipped = false
        showHint = false
        sessionComplete = false
        if (!keepMastered) {
            masteredIds = emptySet()
            reviewIds = emptySet()
        } else {
            reviewIds = emptySet()
        }
    }

    val deckIds = remember(displayCards) { displayCards.map { it.id }.toSet() }
    val masteredInDeck = masteredIds.count { it in deckIds }
    val reviewedInDeck = displayCards.count { it.id in masteredIds || it.id in reviewIds }
    val progressRatio = if (displayCards.isEmpty()) 0f else (reviewedInDeck.toFloat() / displayCards.size.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MoalemYarGradients.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // نوار بالا
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "مطالعه: ${project.title}",
                color = MoalemYarColors.GoldLight,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = { restartDeck(displayCards.shuffled(), keepMastered = false) },
                modifier = Modifier.testTag("flashcard_study_shuffle_button")
            ) {
                Icon(Icons.Default.Shuffle, contentDescription = "بر زدن کارت‌ها", tint = MoalemYarColors.GoldLight)
            }
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Forest, contentColor = MoalemYarColors.GoldLight),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("خروج") }
        }

        // نوار پیشرفت و تغییر جهت مطالعه
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "تسلط: ${masteredInDeck.toPersianDigits()} از ${displayCards.size.toPersianDigits()}",
                    color = MoalemYarColors.GoldLight,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp
                )
                FilterChip(
                    selected = reverseDirection,
                    onClick = {
                        reverseDirection = !reverseDirection
                        isFlipped = false
                        showHint = false
                    },
                    leadingIcon = { Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(if (reverseDirection) "پشت ← رو" else "رو ← پشت", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MoalemYarColors.Gold,
                        selectedLabelColor = MoalemYarColors.ForestDeep,
                        selectedLeadingIconColor = MoalemYarColors.ForestDeep,
                        labelColor = MoalemYarColors.Ivory,
                        iconColor = MoalemYarColors.GoldLight
                    ),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("flashcard_study_direction_chip")
                )
            }
            LinearProgressIndicator(
                progress = { progressRatio },
                color = MoalemYarColors.Gold,
                trackColor = Color.White.copy(alpha = 0.2f),
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
            )
        }

        if (sessionComplete) {
            val needReviewCards = baseCards.filter { it.id !in masteredIds }
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MoalemYarColors.Emerald,
                            modifier = Modifier.size(52.dp)
                        )
                        Text(
                            "پایان مرور این دور!",
                            color = MoalemYarColors.ForestDeep,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MoalemYarColors.Emerald.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${masteredIds.size.toPersianDigits()}", color = MoalemYarColors.Emerald, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                                    Text("بلدم", color = MoalemYarColors.ForestDeep, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Surface(
                                color = Color(0xFF9E2A2B).copy(alpha = 0.12f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${needReviewCards.size.toPersianDigits()}", color = Color(0xFF9E2A2B), fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                                    Text("نیاز به مرور", color = MoalemYarColors.ForestDeep, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (needReviewCards.isNotEmpty()) {
                            Button(
                                onClick = { restartDeck(needReviewCards, keepMastered = true) },
                                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("flashcard_review_missed_button")
                            ) {
                                Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("مرور کارت‌های نیاز به تمرین (${needReviewCards.size.toPersianDigits()})", fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = { restartDeck(baseCards, keepMastered = false) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("flashcard_restart_all_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp), tint = MoalemYarColors.ForestDeep)
                            Spacer(Modifier.width(6.dp))
                            Text("شروع دوباره از ابتدا", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            // کارت تعاملی با انیمیشن سه‌بعدی ورق‌زدن
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 300.dp, max = 440.dp)
                        .graphicsLayer {
                            rotationY = flipRotation
                            cameraDistance = 12f * density
                        }
                        .clickable { isFlipped = !isFlipped }
                        .testTag("flashcard_study_card"),
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (showingAnswerSide) MoalemYarColors.Emerald else MoalemYarColors.IvoryLight
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                            .graphicsLayer {
                                if (showingAnswerSide) rotationY = 180f
                            },
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (currentCard.category.isNotBlank()) {
                            Surface(
                                color = if (showingAnswerSide) MoalemYarColors.Gold.copy(alpha = 0.25f) else MoalemYarColors.Emerald.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    currentCard.category,
                                    color = if (showingAnswerSide) MoalemYarColors.GoldLight else MoalemYarColors.Emerald,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                        }
                        Text(
                            text = if (showLogicalBack) "پشت کارت (پاسخ)" else "روی کارت (پرسش)",
                            color = if (showingAnswerSide) MoalemYarColors.GoldLight else MoalemYarColors.MutedInk,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(14.dp))
                        if (!showLogicalBack && cardBmp != null) {
                            Image(
                                bitmap = cardBmp!!.asImageBitmap(),
                                contentDescription = "تصویر فلش‌کارت",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth(0.7f).heightIn(max = 150.dp).clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.height(12.dp))
                        }
                        Text(
                            text = if (showLogicalBack) currentCard.backText else currentCard.frontText,
                            color = if (showingAnswerSide) MoalemYarColors.OnDark else MoalemYarColors.ForestDeep,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 21.sp,
                            textAlign = TextAlign.Center
                        )
                        if (showLogicalBack && currentCard.example.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            Surface(
                                color = if (showingAnswerSide) Color.White.copy(alpha = 0.14f) else MoalemYarColors.Emerald.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "مثال: ${currentCard.example}",
                                    color = if (showingAnswerSide) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep,
                                    fontSize = 12.5.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                        if (!showLogicalBack && currentCard.hint.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            TextButton(
                                onClick = { showHint = !showHint },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    Icons.Default.Lightbulb,
                                    contentDescription = null,
                                    tint = if (showingAnswerSide) MoalemYarColors.GoldLight else MoalemYarColors.Emerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (showHint) currentCard.hint else "نمایش راهنما",
                                    color = if (showingAnswerSide) MoalemYarColors.GoldLight else MoalemYarColors.Emerald,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "(برای ورق‌زدن کارت ضربه بزنید)",
                            color = if (showingAnswerSide) MoalemYarColors.Ivory.copy(alpha = 0.7f) else MoalemYarColors.MutedInk,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            // دکمه‌های خودارزیابی هنگام نمایش پشت کارت
            AnimatedVisibility(visible = isFlipped) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { markAndAdvance(mastered = false) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF9E2A2B), contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("flashcard_mark_review_button")
                    ) {
                        Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("نیاز به مرور", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Button(
                        onClick = { markAndAdvance(mastered = true) },
                        colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Emerald, contentColor = MoalemYarColors.GoldLight),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).testTag("flashcard_mark_mastered_button")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("بلدم!", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            // ناوبری قبلی / بعدی
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { if (safeIndex > 0) { currentIndex = safeIndex - 1; isFlipped = false; showHint = false } },
                    enabled = safeIndex > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.ChevronRight, contentDescription = null)
                    Text("قبلی")
                }

                Text(
                    text = "کارت ${(safeIndex + 1).toPersianDigits()} از ${displayCards.size.toPersianDigits()}",
                    color = MoalemYarColors.Ivory,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )

                Button(
                    onClick = { if (safeIndex < displayCards.size - 1) { currentIndex = safeIndex + 1; isFlipped = false; showHint = false } },
                    enabled = safeIndex < displayCards.size - 1,
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("بعدی")
                    Icon(Icons.Default.ChevronLeft, contentDescription = null)
                }
            }
        }
    }
}
