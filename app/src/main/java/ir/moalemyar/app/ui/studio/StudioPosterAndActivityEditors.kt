package ir.moalemyar.app.ui.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.ClassroomActivityFormat
import ir.moalemyar.app.data.local.PosterElement
import ir.moalemyar.app.data.local.PosterElementKind
import ir.moalemyar.app.data.local.StudioPayload
import ir.moalemyar.app.ui.home.EditableDropdownField
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits

@Composable
fun StudioPosterEditorSection(
    payload: StudioPayload.PosterPayload,
    onUpdate: (StudioPayload.PosterPayload) -> Unit
) {
    var poster = payload.poster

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
                    Text("طراح پوستر آموزشی و تابلوی کلاس", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)

                    EditableDropdownField(
                        value = poster.frameStyle,
                        onValueChange = { poster = poster.frameStyle.let { _ -> poster.copy(frameStyle = it) }; onUpdate(StudioPayload.PosterPayload(poster)) },
                        label = "سبک کادر پوستر",
                        options = listOf("emerald_gold", "clean_border", "pastel_grid", "none"),
                        modifier = Modifier.fillMaxWidth(),
                        isLightSurface = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("عناصر پوستر (${poster.elements.size.toPersianDigits()} آیتم)", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = MoalemYarColors.ForestDeep)
                        Button(
                            onClick = {
                                val newEl = PosterElement(
                                    id = "el_${System.nanoTime()}",
                                    kind = PosterElementKind.TEXT,
                                    text = "متن جدید پوستر"
                                )
                                poster = poster.copy(elements = poster.elements + newEl)
                                onUpdate(StudioPayload.PosterPayload(poster))
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MoalemYarColors.Gold, contentColor = MoalemYarColors.ForestDeep)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("افزودن عنصر", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        itemsIndexed(poster.elements, key = { _, e -> e.id }) { idx, el ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MoalemYarColors.IvoryLight)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("عنصر ${(idx + 1).toPersianDigits()} • ${el.kind.persianLabel}", fontWeight = FontWeight.Bold, color = MoalemYarColors.ForestDeep, fontSize = 11.5.sp)
                        IconButton(
                            onClick = {
                                val nextElements = poster.elements.toMutableList().apply { removeAt(idx) }
                                poster = poster.copy(elements = nextElements)
                                onUpdate(StudioPayload.PosterPayload(poster))
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف", tint = Color(0xFF9E2A2B), modifier = Modifier.size(16.dp))
                        }
                    }
                    OutlinedTextField(
                        value = el.text,
                        onValueChange = { t ->
                            val nextElements = poster.elements.toMutableList().apply { set(idx, el.copy(text = t)) }
                            poster = poster.copy(elements = nextElements)
                            onUpdate(StudioPayload.PosterPayload(poster))
                        },
                        label = { Text("متن عنصر") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun StudioActivityEditorSection(
    payload: StudioPayload.ActivityPayload,
    onUpdate: (StudioPayload.ActivityPayload) -> Unit
) {
    var act = payload.activity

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
                    Text("سازنده فعالیت و بازی کلاسی", color = MoalemYarColors.ForestDeep, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)

                    EditableDropdownField(
                        value = act.format.persianLabel,
                        onValueChange = { label ->
                            ClassroomActivityFormat.entries.firstOrNull { it.persianLabel == label }?.let { f ->
                                act = act.copy(format = f)
                                onUpdate(StudioPayload.ActivityPayload(act))
                            }
                        },
                        label = "فرمت فعالیت",
                        options = ClassroomActivityFormat.entries.map { it.persianLabel },
                        modifier = Modifier.fillMaxWidth(),
                        isLightSurface = true
                    )

                    OutlinedTextField(
                        value = act.objective,
                        onValueChange = { act = act.copy(objective = it); onUpdate(StudioPayload.ActivityPayload(act)) },
                        label = { Text("هدف آموزشی فعالیت") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = act.materialsNeeded,
                        onValueChange = { act = act.copy(materialsNeeded = it); onUpdate(StudioPayload.ActivityPayload(act)) },
                        label = { Text("وسایل مورد نیاز") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = act.instructions,
                        onValueChange = { act = act.copy(instructions = it); onUpdate(StudioPayload.ActivityPayload(act)) },
                        label = { Text("دستورالعمل و شرح اجرا") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 4
                    )
                }
            }
        }
    }
}
