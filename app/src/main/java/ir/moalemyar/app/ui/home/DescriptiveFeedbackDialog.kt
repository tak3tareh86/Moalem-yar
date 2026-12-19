package ir.moalemyar.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.GridCells
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import ir.moalemyar.app.data.local.DescriptiveFeedbackBank
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits

@Composable
internal fun DescriptiveFeedbackDialog(
    initialSubject: String = "همه دروس",
    initialLevel: String = "همه سطوح",
    onDismiss: () -> Unit,
    onSelectFeedback: (String) -> Unit
) {
    var selectedSubject by remember {
        val normalized = if (initialSubject in DescriptiveFeedbackBank.getSubjects()) initialSubject else "همه دروس"
        mutableStateOf(normalized)
    }
    var selectedLevel by remember {
        val normalized = if (initialLevel in DescriptiveFeedbackBank.getLevels()) initialLevel else "همه سطوح"
        mutableStateOf(normalized)
    }

    var subjectMenuExpanded by remember { mutableStateOf(false) }
    var levelMenuExpanded by remember { mutableStateOf(false) }

    val feedbackList = remember(selectedSubject, selectedLevel) {
        DescriptiveFeedbackBank.filter(selectedSubject, selectedLevel)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = MoalemYarColors.Gold,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text("بانک بازخوردهای استاندارد توصیفی", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                    Text("توصیه‌های مصوب آموزش و پرورش ویژه کارنامه", color = MoalemYarColors.Ivory.copy(alpha = 0.78f), fontSize = 11.sp)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("انتخاب درس:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                FilterThreeColumnDropdown(
                    selected = selectedSubject,
                    options = DescriptiveFeedbackBank.getSubjects(),
                    expanded = subjectMenuExpanded,
                    onExpandedChange = { subjectMenuExpanded = it },
                    onSelected = { selectedSubject = it },
                    accent = MoalemYarColors.Gold
                )

                Text("سطح عملکرد:", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                FilterThreeColumnDropdown(
                    selected = selectedLevel,
                    options = DescriptiveFeedbackBank.getLevels(),
                    expanded = levelMenuExpanded,
                    onExpandedChange = { levelMenuExpanded = it },
                    onSelected = { selectedLevel = it },
                    accent = MoalemYarColors.Emerald
                )
                // لیست بازخوردها
                Text(
                    text = "${feedbackList.size.toPersianDigits()} بازخورد پیشنهادی:",
                    color = MoalemYarColors.Ivory.copy(alpha = 0.85f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(feedbackList) { item ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MoalemYarColors.IvoryLight)
                                .clickable { onSelectFeedback(item.text) }
                                .padding(11.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(item.subject, color = MoalemYarColors.Emerald, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(MoalemYarColors.Gold.copy(alpha = 0.2f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(item.level, color = MoalemYarColors.ForestDeep, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Text(item.text, color = MoalemYarColors.ForestDeep, fontSize = 11.sp, lineHeight = 17.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("بستن", color = MoalemYarColors.GoldLight, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun FilterThreeColumnDropdown(
    selected: String,
    options: List<String>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelected: (String) -> Unit,
    accent: Color
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MoalemYarColors.Forest)
                .border(0.8.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                .clickable { onExpandedChange(true) }
                .padding(horizontal = 12.dp, vertical = 11.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(selected, color = MoalemYarColors.Ivory, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("⌄", color = MoalemYarColors.GoldLight, fontSize = 17.sp)
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            modifier = Modifier.background(MoalemYarColors.ForestDeep).width(300.dp)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.heightIn(max = 220.dp).padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                gridItems(options) { option ->
                    val picked = selected == option
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (picked) accent else MoalemYarColors.Forest)
                            .border(0.7.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                            .clickable {
                                onSelected(option)
                                onExpandedChange(false)
                            }
                            .padding(horizontal = 4.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            option,
                            color = if (picked) MoalemYarColors.ForestDeep else MoalemYarColors.Ivory,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}
