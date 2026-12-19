package ir.moalemyar.app.ui.home

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Rotate90DegreesCcw
import androidx.compose.material.icons.filled.Rotate90DegreesCw
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.moalemyar.app.R
import ir.moalemyar.app.data.local.LocalClass
import ir.moalemyar.app.ui.theme.MoalemYarColors
import ir.moalemyar.app.ui.theme.toPersianDigits
import ir.moalemyar.app.util.StudentPhotoUtils
import kotlin.math.roundToInt

private val TEACHER_ROLE_PRESETS = listOf(
    "آموزگار پایه اول",
    "آموزگار پایه دوم",
    "آموزگار پایه سوم",
    "آموزگار پایه چهارم",
    "آموزگار پایه پنجم",
    "آموزگار پایه ششم",
    "معلم چندپایه",
    "معلم تخصصی (ورزش / هنر / قرآن)",
    "معاون آموزشی",
    "مدیر مدرسه"
)

/**
 * کارت اصلی و شیک پروفایل معلم در بالای صفحه خانه (جایگزین بنر ثابت).
 * شامل عکس پروفایل تعاملی، دکمه‌های سریع افزودن/تنظیم/چرخش/حذف عکس و خلاصه اطلاعات روزانه.
 */
@Composable
internal fun TeacherProfileHeroCard(
    teacherName: String,
    teacherSchool: String,
    teacherRole: String,
    teacherPhotoPath: String,
    activeClass: LocalClass?,
    classCount: Int,
    studentCount: Int,
    onPickPhoto: () -> Unit,
    onAdjustCurrentPhoto: () -> Unit,
    onDeletePhoto: () -> Unit,
    onEditProfile: () -> Unit
) {
    val avatarBitmap = remember(teacherPhotoPath) { StudentPhotoUtils.loadBitmap(teacherPhotoPath) }
    var confirmDelete by remember { mutableStateOf(false) }

    val displayName = teacherName.ifBlank { "معلم گرامی، خوش آمدید" }
    val roleLabel = teacherRole.ifBlank { "آموزگار دوره ابتدایی" }
    val schoolLabel = teacherSchool.ifBlank { "نام مدرسه ثبت نشده" }

    val heroGradient = remember {
        Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to MoalemYarColors.ForestDeep,
                0.55f to MoalemYarColors.Forest,
                1.0f to MoalemYarColors.Emerald.copy(alpha = 0.92f)
            )
        )
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = MoalemYarColors.Gold.copy(alpha = 0.22f),
                spotColor = MoalemYarColors.ForestDeep.copy(alpha = 0.45f)
            )
            .clip(RoundedCornerShape(24.dp))
            .background(heroGradient)
            .border(
                width = 1.1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        MoalemYarColors.Gold.copy(alpha = 0.9f),
                        MoalemYarColors.TurquoiseLight.copy(alpha = 0.55f),
                        MoalemYarColors.Gold.copy(alpha = 0.72f)
                    )
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .padding(14.dp)
            .testTag("home_teacher_hero_card")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            // ردیف بالا: عکس پروفایل معلم + نام/سمت/مدرسه + دکمه ویرایش مشخصات
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // قاب دایره‌ای بزرگ عکس پروفایل معلم
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clickable {
                            if (avatarBitmap != null) onAdjustCurrentPhoto() else onPickPhoto()
                        }
                        .testTag("home_teacher_avatar_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MoalemYarColors.GoldLight,
                                        MoalemYarColors.Gold,
                                        MoalemYarColors.TurquoiseLight
                                    )
                                )
                            )
                            .padding(2.4.dp)
                            .clip(CircleShape)
                            .background(MoalemYarColors.ForestDeep),
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarBitmap != null) {
                            Image(
                                bitmap = avatarBitmap.asImageBitmap(),
                                contentDescription = "عکس پروفایل معلم",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(R.drawable.profile),
                                contentDescription = "تصویر پیش‌فرض پروفایل معلم",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(56.dp)
                                    .padding(2.dp)
                            )
                        }
                    }

                    // نشانگر کوچک دوربین در گوشه پایین
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MoalemYarColors.Gold)
                            .border(2.dp, MoalemYarColors.ForestDeep, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddAPhoto,
                            contentDescription = "تغییر عکس پروفایل",
                            tint = MoalemYarColors.ForestDeep,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                // اطلاعات هویتی معلم
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onEditProfile),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = displayName,
                        color = MoalemYarColors.GoldLight,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Badge,
                            contentDescription = null,
                            tint = MoalemYarColors.TurquoiseLight,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = roleLabel,
                            color = MoalemYarColors.OnDark,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = null,
                            tint = MoalemYarColors.Gold.copy(alpha = 0.85f),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = schoolLabel,
                            color = MoalemYarColors.Ivory.copy(alpha = 0.86f),
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // دکمه ویرایش مشخصات معلم (لمس ۴۸dp)
                IconButton(
                    onClick = onEditProfile,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MoalemYarColors.ForestDeep.copy(alpha = 0.65f))
                        .border(0.9.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .testTag("home_edit_profile_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "ویرایش مشخصات معلم",
                        tint = MoalemYarColors.GoldLight,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // نوار دکمه‌های سریع مدیریت عکس پروفایل
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroActionChip(
                    label = if (avatarBitmap == null) "افزودن عکس" else "عکس جدید",
                    icon = Icons.Default.PhotoLibrary,
                    isAccent = avatarBitmap == null,
                    modifier = Modifier.weight(1f).testTag("home_pick_photo_btn"),
                    onClick = onPickPhoto
                )

                if (avatarBitmap != null) {
                    HeroActionChip(
                        label = "تنظیم و چرخش",
                        icon = Icons.Default.Tune,
                        isAccent = true,
                        modifier = Modifier.weight(1.25f).testTag("home_adjust_photo_btn"),
                        onClick = onAdjustCurrentPhoto
                    )
                    HeroActionChip(
                        label = "حذف",
                        icon = Icons.Default.Delete,
                        isDanger = true,
                        modifier = Modifier.testTag("home_delete_photo_btn"),
                        onClick = { confirmDelete = true }
                    )
                } else {
                    HeroActionChip(
                        label = "ویرایش مشخصات",
                        icon = Icons.Default.Edit,
                        modifier = Modifier.weight(1.2f).testTag("home_edit_profile_chip"),
                        onClick = onEditProfile
                    )
                }
            }

            HorizontalDivider(color = MoalemYarColors.Gold.copy(alpha = 0.25f), thickness = 0.7.dp)

            // نوار خلاصه اطلاعات ضروری کلاس
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroInfoBadge(
                    icon = Icons.Default.School,
                    text = activeClass?.title?.let { "کلاس $it" } ?: "بدون کلاس فعال"
                )

                HeroInfoBadge(
                    icon = Icons.Default.Groups,
                    text = if (activeClass != null) {
                        "${studentCount.toPersianDigits()} دانش‌آموز"
                    } else {
                        "${classCount.toPersianDigits()} کلاس"
                    }
                )

                val thirdLabel = when {
                    activeClass != null && activeClass.schoolYear.isNotBlank() ->
                        activeClass.schoolYear.toPersianDigits()
                    classCount > 0 ->
                        "${classCount.toPersianDigits()} کلاس"
                    else -> "آفلاین"
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(MoalemYarColors.Gold.copy(alpha = 0.2f))
                        .border(0.7.dp, MoalemYarColors.Gold.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = thirdLabel,
                        color = MoalemYarColors.GoldLight,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = MoalemYarColors.ForestDeep,
            titleContentColor = MoalemYarColors.GoldLight,
            textContentColor = MoalemYarColors.OnDark,
            title = { Text("حذف عکس پروفایل", fontWeight = FontWeight.Bold, fontSize = 15.5.sp) },
            text = {
                Text(
                    "آیا مطمئن هستید که عکس پروفایل معلم حذف شود؟",
                    fontSize = 12.5.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDeletePhoto()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFB3261E),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_delete_teacher_photo")
                ) {
                    Text("حذف عکس", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("انصراف", color = MoalemYarColors.OnDark)
                }
            }
        )
    }
}

@Composable
private fun HeroActionChip(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    isAccent: Boolean = false,
    isDanger: Boolean = false,
    onClick: () -> Unit
) {
    val bg = when {
        isDanger -> Color(0xFF5A1D1B).copy(alpha = 0.85f)
        isAccent -> MoalemYarColors.Gold
        else -> MoalemYarColors.ForestDeep.copy(alpha = 0.65f)
    }
    val fg = when {
        isDanger -> Color(0xFFFFD2CC)
        isAccent -> MoalemYarColors.ForestDeep
        else -> MoalemYarColors.OnDark
    }
    val borderColor = when {
        isDanger -> Color(0xFFFF8A80).copy(alpha = 0.55f)
        isAccent -> MoalemYarColors.GoldLight
        else -> MoalemYarColors.Gold.copy(alpha = 0.45f)
    }

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(bg)
            .border(0.8.dp, borderColor, RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = fg,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            color = fg,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HeroInfoBadge(
    icon: ImageVector,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MoalemYarColors.TurquoiseLight,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = text,
            color = MoalemYarColors.OnDark.copy(alpha = 0.92f),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * ویرایشگر داخلی عکس پروفایل معلم با قابلیت بزرگ‌نمایی، جابه‌جایی (لمس و کشیدن) و چرخش آزاد و ۹۰ درجه.
 */
@Composable
internal fun TeacherPhotoEditorDialog(
    sourceBitmap: Bitmap,
    onPickAnotherPhoto: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (rotationDegrees: Float, zoom: Float, offsetXFraction: Float, offsetYFraction: Float) -> Unit
) {
    var quarterTurns by remember(sourceBitmap) { mutableStateOf(0f) }
    var fineTilt by remember(sourceBitmap) { mutableFloatStateOf(0f) }
    var zoom by remember(sourceBitmap) { mutableFloatStateOf(1f) }
    var offsetXFraction by remember(sourceBitmap) { mutableFloatStateOf(0f) }
    var offsetYFraction by remember(sourceBitmap) { mutableFloatStateOf(0f) }
    var previewSizePx by remember { mutableFloatStateOf(1f) }

    val totalRotation = quarterTurns + fineTilt

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.OnDark,
        title = {
            Text(
                text = "تنظیم و چرخش عکس پروفایل",
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "عکس را با انگشت بکشید یا با دو انگشت بزرگ‌نمایی کنید.",
                    color = MoalemYarColors.OnDark.copy(alpha = 0.8f),
                    fontSize = 11.sp
                )

                // قاب پیش‌نمایش زنده دایره‌ای
                Box(
                    modifier = Modifier
                        .size(216.dp)
                        .clip(CircleShape)
                        .background(MoalemYarColors.Forest)
                        .border(2.5.dp, MoalemYarColors.Gold, CircleShape)
                        .onSizeChanged { size ->
                            previewSizePx = size.width.coerceAtLeast(1).toFloat()
                        }
                        .pointerInput(sourceBitmap) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                zoom = (zoom * gestureZoom).coerceIn(1f, 3f)
                                offsetXFraction = (offsetXFraction + pan.x / previewSizePx).coerceIn(-0.6f, 0.6f)
                                offsetYFraction = (offsetYFraction + pan.y / previewSizePx).coerceIn(-0.6f, 0.6f)
                            }
                        }
                        .testTag("teacher_photo_editor_preview"),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = sourceBitmap.asImageBitmap(),
                        contentDescription = "پیش‌نمایش تنظیم عکس پروفایل",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                rotationZ = totalRotation
                                translationX = offsetXFraction * previewSizePx
                                translationY = offsetYFraction * previewSizePx
                            }
                    )
                }

                // دکمه‌های چرخش ۹۰ درجه و بازنشانی
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { quarterTurns -= 90f },
                        shape = RoundedCornerShape(11.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("photo_rotate_left_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Rotate90DegreesCcw,
                            contentDescription = "چرخش به چپ",
                            tint = MoalemYarColors.GoldLight,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("چپ", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { quarterTurns += 90f },
                        shape = RoundedCornerShape(11.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("photo_rotate_right_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Rotate90DegreesCw,
                            contentDescription = "چرخش به راست",
                            tint = MoalemYarColors.GoldLight,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("راست", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            quarterTurns = 0f
                            fineTilt = 0f
                            zoom = 1f
                            offsetXFraction = 0f
                            offsetYFraction = 0f
                        },
                        shape = RoundedCornerShape(11.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("photo_reset_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = "بازنشانی تنظیمات",
                            tint = MoalemYarColors.OnDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("اصلی", color = MoalemYarColors.OnDark, fontSize = 11.sp)
                    }
                }

                // اسلایدر چرخش ظریف زاویه
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("تنظیم زاویه (تراز)", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("${fineTilt.roundToInt().toString().toPersianDigits()}°", color = MoalemYarColors.OnDark, fontSize = 11.sp)
                    }
                    Slider(
                        value = fineTilt,
                        onValueChange = { fineTilt = it },
                        valueRange = -45f..45f,
                        colors = SliderDefaults.colors(
                            thumbColor = MoalemYarColors.Gold,
                            activeTrackColor = MoalemYarColors.TurquoiseLight
                        )
                    )
                }

                // اسلایدر بزرگ‌نمایی
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("بزرگ‌نمایی", color = MoalemYarColors.GoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("${"%.1f".format(zoom).toPersianDigits()}×", color = MoalemYarColors.OnDark, fontSize = 11.sp)
                    }
                    Slider(
                        value = zoom,
                        onValueChange = { zoom = it },
                        valueRange = 1f..3f,
                        colors = SliderDefaults.colors(
                            thumbColor = MoalemYarColors.Gold,
                            activeTrackColor = MoalemYarColors.TurquoiseLight
                        )
                    )
                }

                TextButton(onClick = onPickAnotherPhoto) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        tint = MoalemYarColors.TurquoiseLight,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "انتخاب عکس دیگر از گالری",
                        color = MoalemYarColors.TurquoiseLight,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(totalRotation, zoom, offsetXFraction, offsetYFraction) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Gold,
                    contentColor = MoalemYarColors.ForestDeep
                ),
                modifier = Modifier.testTag("save_adjusted_photo_button")
            ) {
                Text("ذخیره عکس", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = MoalemYarColors.OnDark)
            }
        }
    )
}

@Composable
internal fun TeacherProfileInfoDialog(
    initialName: String,
    initialSchool: String,
    initialRole: String,
    onDismiss: () -> Unit,
    onSave: (name: String, school: String, role: String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var school by remember(initialSchool) { mutableStateOf(initialSchool) }
    var role by remember(initialRole) { mutableStateOf(initialRole) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MoalemYarColors.ForestDeep,
        titleContentColor = MoalemYarColors.GoldLight,
        textContentColor = MoalemYarColors.OnDark,
        title = {
            Text(
                text = "مشخصات معلم",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام و نام خانوادگی معلم") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("teacher_name_input")
                )
                EditableDropdownField(
                    value = role,
                    onValueChange = { role = it },
                    label = "سمت یا پایه تدریس",
                    options = TEACHER_ROLE_PRESETS,
                    placeholder = "مثلاً آموزگار پایه سوم",
                    testTag = "teacher_role_input",
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = school,
                    onValueChange = { school = it },
                    label = { Text("نام مدرسه (اختیاری)") },
                    singleLine = true,
                    colors = myClassFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("teacher_school_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), school.trim(), role.trim()) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MoalemYarColors.Emerald,
                    contentColor = MoalemYarColors.GoldLight
                ),
                modifier = Modifier.testTag("save_teacher_profile_button")
            ) {
                Text("ذخیره", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = MoalemYarColors.OnDark)
            }
        }
    )
}
