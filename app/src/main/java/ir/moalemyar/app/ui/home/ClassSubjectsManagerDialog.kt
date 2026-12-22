package ir.moalemyar.app.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.data.local.ClassSubjectRecord
import ir.moalemyar.app.data.local.FieldPresetOptions
import ir.moalemyar.app.data.local.IranianElementaryCurriculum
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits

@Composable
internal fun ClassSubjectsManagerDialog(
    localClass: LocalClass,
    subjects: List<ClassSubjectRecord>,
    onAddSubject: (String) -> Unit,
    onDeleteSubject: (ClassSubjectRecord) -> Unit,
    onResetToOfficial: () -> Unit,
    onDismiss: () -> Unit
) {
    var showAddPanel by remember { mutableStateOf(false) }
    var newSubjectTitle by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val normalizedGrade = IranianElementaryCurriculum.normalizeGrade(localClass.grade)
    val gradeDisplay = normalizedGrade.ifBlank { localClass.grade.ifBlank { "ابتدایی" } }
    val existingNormalized = remember(subjects) {
        subjects.map { it.title.trim().lowercase() }.toSet()
    }
    val quickSuggestions = remember(existingNormalized) {
        FieldPresetOptions.customSubjectPresets
            .map { it.trim() }
            .filter { it.isNotBlank() && it.lowercase() !in existingNormalized }
            .distinct()
    }

    fun tryAddSubject(rawTitle: String) {
        val clean = rawTitle.trim()
        when {
            clean.isBlank() -> errorText = "لطفاً نام درس را وارد کنید."
            clean.lowercase() in existingNormalized -> errorText = "درس «$clean» قبلاً در لیست این کلاس وجود دارد."
            else -> {
                onAddSubject(clean)
                newSubjectTitle = ""
                errorText = null
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.Ivory,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(MoalemYarColors.Gold.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = "دروس کلاس ${localClass.title}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "پایه $gradeDisplay • ${subjects.size.toPersianDigits()} درس فعال",
                        color = MoalemYarColors.Ivory.copy(alpha = 0.78f),
                        fontSize = 11.sp
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // دکمه واحد و شفاف برای افزودن درس جدید (حذف فیلد و دکمه موازی قبلی)
                Button(
                    onClick = {
                        showAddPanel = !showAddPanel
                        errorText = null
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (showAddPanel) MoalemYarColors.Emerald else MoalemYarColors.Gold,
                        contentColor = if (showAddPanel) MoalemYarColors.GoldLight else MoalemYarColors.ForestDeep
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("toggle_add_subject_panel_btn")
                ) {
                    Icon(
                        imageVector = if (showAddPanel) Icons.Default.Close else Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (showAddPanel) "بستن بخش افزودن درس" else "افزودن درس جدید",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                AnimatedVisibility(
                    visible = showAddPanel,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.Black.copy(alpha = 0.22f),
                        border = BorderStroke(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = newSubjectTitle,
                                onValueChange = {
                                    newSubjectTitle = it
                                    errorText = null
                                },
                                label = { Text("نام درس دلخواه", fontSize = 11.5.sp) },
                                placeholder = { Text("مثلاً زبان انگلیسی یا رباتیک", fontSize = 11.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = myClassFieldColors(),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { tryAddSubject(newSubjectTitle) }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("custom_subject_input")
                            )

                            Button(
                                onClick = { tryAddSubject(newSubjectTitle) },
                                enabled = newSubjectTitle.isNotBlank(),
                                shape = RoundedCornerShape(11.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MoalemYarColors.Gold,
                                    contentColor = MoalemYarColors.ForestDeep
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("add_custom_subject_button")
                            ) {
                                Text("ثبت درس", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }

                            if (quickSuggestions.isNotEmpty()) {
                                Text(
                                    text = "یا افزودن با یک ضربه:",
                                    color = MoalemYarColors.GoldLight.copy(alpha = 0.9f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    quickSuggestions.chunked(3).forEach { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            rowItems.forEach { preset ->
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MoalemYarColors.Emerald.copy(alpha = 0.42f),
                                                    border = BorderStroke(0.75.dp, MoalemYarColors.Gold.copy(alpha = 0.35f)),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp)
                                                        .clickable { tryAddSubject(preset) }
                                                ) {
                                                    Box(
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = preset,
                                                            color = MoalemYarColors.Ivory,
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 2,
                                                            lineHeight = 13.sp,
                                                            textAlign = TextAlign.Center,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            repeat(3 - rowItems.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }

                            if (errorText != null) {
                                Text(
                                    text = errorText.orEmpty(),
                                    color = Color(0xFFFFB4A9),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "فهرست دروس کلاس:",
                    color = MoalemYarColors.GoldLight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                subjects.forEachIndexed { idx, subj ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MoalemYarColors.Forest)
                            .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.32f), RoundedCornerShape(12.dp))
                            .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MoalemYarColors.Emerald.copy(alpha = 0.65f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (idx + 1).toPersianDigits(),
                                color = MoalemYarColors.GoldLight,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = subj.title,
                            color = MoalemYarColors.IvoryLight,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    if (subj.isCustom) MoalemYarColors.Gold.copy(alpha = 0.22f)
                                    else MoalemYarColors.Emerald
                                )
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (subj.isCustom) "دستی" else "رسمی",
                                color = MoalemYarColors.GoldLight,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(onClick = { onDeleteSubject(subj) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "حذف درس ${subj.title}",
                                tint = Color(0xFFFFB4A9),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onResetToOfficial,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("reset_official_subjects_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = null,
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "همگام‌سازی مجدد با دروس رسمی پایه $gradeDisplay",
                        color = MoalemYarColors.GoldLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Emerald,
                    contentColor = MoalemYarColors.GoldLight
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("تأیید و بستن", fontWeight = FontWeight.Bold)
            }
        }
    )
}
