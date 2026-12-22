package ir.moalemyar.app.ui.studio

import androidx.compose.foundation.background
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.MoalemYarGradients
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.FlashcardItem
import ir.moalemyar.app.data.local.StudioPayload
import ir.moalemyar.app.data.local.StudioProjectRecord
import ir.moalemyar.app.ui.home.EditableDropdownField
import ir.moalemyar.app.ui.theme.toPersianDigits

@Composable
fun StudioReadingEditorSection(
    payload: StudioPayload.ReadingPayload,
    onUpdate: (StudioPayload.ReadingPayload) -> Unit
) {
    var r = payload.reading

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
                    Text("ویرایش متن خوانداری و درک مطلب", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)

                    OutlinedTextField(
                        value = r.passageTitle,
                        onValueChange = { r = r.copy(passageTitle = it); onUpdate(StudioPayload.ReadingPayload(r)) },
                        label = { Text("عنوان متن خوانداری") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = r.passageText,
                        onValueChange = { r = r.copy(passageText = it); onUpdate(StudioPayload.ReadingPayload(r)) },
                        label = { Text("متن اصلی داستان یا درس") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 8
                    )

                    OutlinedTextField(
                        value = r.mainIdeaPrompt,
                        onValueChange = { r = r.copy(mainIdeaPrompt = it); onUpdate(StudioPayload.ReadingPayload(r)) },
                        label = { Text("پرسش پیام یا موضوع اصلی") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = r.mainIdeaAnswer,
                        onValueChange = { r = r.copy(mainIdeaAnswer = it); onUpdate(StudioPayload.ReadingPayload(r)) },
                        label = { Text("پاسخ نمونه پیام اصلی (مخصوص نسخه معلم)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun StudioDictationEditorSection(
    payload: StudioPayload.DictationPayload,
    onUpdate: (StudioPayload.DictationPayload) -> Unit
) {
    var d = payload.dictation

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
                    Text("تنظیمات تمرین املا و واژه‌آموزی", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)

                    EditableDropdownField(
                        value = d.mode,
                        onValueChange = { d = d.copy(mode = it); onUpdate(StudioPayload.DictationPayload(d)) },
                        label = "حالت املا",
                        options = listOf("word_list", "missing_letter", "correct_word", "passage"),
                        modifier = Modifier.fillMaxWidth(),
                        isLightSurface = true
                    )

                    OutlinedTextField(
                        value = d.lessonTitle,
                        onValueChange = { d = d.copy(lessonTitle = it); onUpdate(StudioPayload.DictationPayload(d)) },
                        label = { Text("عنوان درس / فصل") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = d.wordList.joinToString("\n"),
                        onValueChange = { lines ->
                            val list = lines.lines().map { it.trim() }.filter { it.isNotBlank() }
                            d = d.copy(wordList = list)
                            onUpdate(StudioPayload.DictationPayload(d))
                        },
                        label = { Text("فهرست کلمات املا (هر خط یک کلمه)") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 6
                    )
                }
            }
        }
    }
}

@Composable
fun StudioFlashcardEditorSection(
    payload: StudioPayload.FlashcardPayload,
    onUpdate: (StudioPayload.FlashcardPayload) -> Unit
) {
    var fc = payload.flashcardSet

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("مجموعه فلش‌کارت (${fc.cards.size.toPersianDigits()} کارت)", color = MoalemYarColors.Ivory, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Button(
                    onClick = {
                        val newCard = FlashcardItem(
                            id = "fc_${System.nanoTime()}",
                            frontText = "روی کارت جدید",
                            backText = "پشت کارت"
                        )
                        fc = fc.copy(cards = fc.cards + newCard)
                        onUpdate(StudioPayload.FlashcardPayload(fc))
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("افزودن کارت", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        itemsIndexed(fc.cards, key = { _, c -> c.id }) { idx, card ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("کارت ${(idx + 1).toPersianDigits()}", fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep, fontSize = 11.5.sp)
                        IconButton(
                            onClick = {
                                val nextCards = fc.cards.toMutableList().apply { removeAt(idx) }
                                fc = fc.copy(cards = nextCards)
                                onUpdate(StudioPayload.FlashcardPayload(fc))
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف", tint = Color(0xFF9E2A2B), modifier = Modifier.size(16.dp))
                        }
                    }
                    OutlinedTextField(
                        value = card.frontText,
                        onValueChange = { t ->
                            val nextCards = fc.cards.toMutableList().apply { set(idx, card.copy(frontText = t)) }
                            fc = fc.copy(cards = nextCards)
                            onUpdate(StudioPayload.FlashcardPayload(fc))
                        },
                        label = { Text("روی کارت (پرسش)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = card.backText,
                        onValueChange = { t ->
                            val nextCards = fc.cards.toMutableList().apply { set(idx, card.copy(backText = t)) }
                            fc = fc.copy(cards = nextCards)
                            onUpdate(StudioPayload.FlashcardPayload(fc))
                        },
                        label = { Text("پشت کارت (پاسخ)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

/**
 * حالت مطالعه تعاملی و آفلاین فلش‌کارت‌ها (پشت و رو، ورق‌زدن، تصادفی).
 */
@Composable
fun StudioFlashcardStudyScreen(
    project: StudioProjectRecord,
    onDismiss: () -> Unit
) {
    val payload = project.payload as? StudioPayload.FlashcardPayload ?: return
    val cards = payload.flashcardSet.cards
    var currentIndex by remember { mutableIntStateOf(0) }
    var showBack by remember { mutableStateOf(false) }

    if (cards.isEmpty()) {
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
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold)) {
                Text("بازگشت", color = MoalemYarColors.ForestDeep)
            }
        }
        return
    }

    val currentCard = cards[currentIndex.coerceIn(0, cards.size - 1)]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MoalemYarGradients.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "مطالعه فلش‌کارت: ${project.title}",
                color = MoalemYarColors.GoldLight,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Forest, contentColor = MoalemYarColors.GoldLight)
            ) { Text("خروج از مطالعه") }
        }

        // کارت تعاملی با قابلیت کلیک برای ورق‌زدن
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .clickable { showBack = !showBack },
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = if (showBack) MoalemYarColors.Emerald else MoalemYarColors.IvoryLight),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (showBack) "پشت کارت (پاسخ)" else "روی کارت (پرسش)",
                    color = if (showBack) MoalemYarColors.GoldLight else MoalemYarColors.MutedInk,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = if (showBack) currentCard.backText else currentCard.frontText,
                    color = if (showBack) MoalemYarColors.OnDark else MoalemYarColors.ForestDeep,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "(برای ورق‌زدن کارت ضربه بزنید)",
                    color = if (showBack) MoalemYarColors.Ivory.copy(alpha = 0.7f) else MoalemYarColors.MutedInk,
                    fontSize = 10.sp
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { if (currentIndex > 0) { currentIndex--; showBack = false } },
                enabled = currentIndex > 0,
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) {
                Icon(Icons.Default.ChevronRight, contentDescription = null)
                Text("قبلی")
            }

            Text(
                text = "کارت ${(currentIndex + 1).toPersianDigits()} از ${cards.size.toPersianDigits()}",
                color = MoalemYarColors.Ivory,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )

            Button(
                onClick = { if (currentIndex < cards.size - 1) { currentIndex++; showBack = false } },
                enabled = currentIndex < cards.size - 1,
                colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
            ) {
                Text("بعدی")
                Icon(Icons.Default.ChevronLeft, contentDescription = null)
            }
        }
    }
}
