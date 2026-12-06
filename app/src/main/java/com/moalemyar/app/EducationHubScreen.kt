package com.moalemyar.app

import com.moalemyar.MoalemIcon
import com.moalemyar.TeacherIcon

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class EducationModule(
    val title: String, val subtitle: String, val kind: Int, val icon: MoalemIcon,
    val colors: List<Color>, val accent: Color, val description: String
)

@Composable
fun EducationHubScreen() {
    var selectedGrade by remember { mutableIntStateOf(1) }
    var search by remember { mutableStateOf("") }
    var selectedModule by remember { mutableStateOf<EducationModule?>(null) }
    val modules = remember {
        listOf(
            EducationModule("کتاب‌های درسی", "کتاب‌ها و محتوای پایه", 0, MoalemIcon.TEXTBOOKS, listOf(Color(0xFF123D59), Color(0xFF1B5B78)), Color(0xFF78D8F4), "دسترسی به کتاب‌های درسی و محتوای فصل‌به‌فصل پایه انتخاب‌شده."),
            EducationModule("درس‌نامه‌ها", "مفهوم‌ها و نکته‌های کلیدی", 1, MoalemIcon.LESSON_NOTES, listOf(Color(0xFF35264F), Color(0xFF594078)), Color(0xFFC7A6FF), "درس‌نامه‌های موضوعی، توضیح مفاهیم و نکته‌های مهم هر درس."),
            EducationModule("روش تدریس", "ایده‌ها و الگوهای آموزشی", 2, MoalemIcon.TEACHING_METHODS, listOf(Color(0xFF123B34), Color(0xFF1D6652)), Color(0xFF71E0B8), "الگوهای تدریس، طراحی فعالیت و پیشنهادهای اجرای کلاس."),
            EducationModule("نمونه سؤال", "تمرین و ارزشیابی", 3, MoalemIcon.SAMPLE_QUESTIONS, listOf(Color(0xFF49321D), Color(0xFF76502C)), Color(0xFFF0C17B), "بانک سؤال و تمرین‌های طبقه‌بندی‌شده برای مرور و ارزشیابی."),
            EducationModule("فعالیت‌های مکمل", "بازی و کاربرگ خلاق", 4, MoalemIcon.CREATIVE_ACTIVITIES, listOf(Color(0xFF48283D), Color(0xFF713B5B)), Color(0xFFF0A9CF), "فعالیت‌های عملی، بازی‌های یادگیری و ایده‌های تکمیلی کلاس."),
            EducationModule("مطالب ذخیره‌شده", "محتوای نشان‌شده", 5, MoalemIcon.SAVED_BOOKMARKS, listOf(Color(0xFF263B49), Color(0xFF3B5B6C)), Color(0xFF9DD7E9), "دسترسی یکجا به مطالبی که برای مراجعه بعدی ذخیره کرده‌اید.")
        )
    }
    val visibleModules = modules.filter { search.isBlank() || it.title.contains(search.trim(), true) || it.subtitle.contains(search.trim(), true) }

    Column(Modifier.fillMaxSize().background(Color(0xFFF4F1E8)).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (selectedModule == null) {
            EducationHero()
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(MaterialTheme.colorScheme.surface)
                .border(1.dp, Color(0xFF42617C).copy(alpha = 0.55f), RoundedCornerShape(17.dp))
                .padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                TeacherIcon(MoalemIcon.ACTION_SEARCH, null, tint = Color(0xFF83CDEB), modifier = Modifier.size(21.dp))
                BasicTextField(value = search, onValueChange = { search = it }, singleLine = true, modifier = Modifier.weight(1f),
                    textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp),
                    decorationBox = { inner -> Box { if (search.isBlank()) Text("جست‌وجوی بخش آموزشی...", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp); inner() } })
                if (search.isNotBlank()) TeacherIcon(MoalemIcon.ACTION_CLOSE, "پاک کردن جست‌وجو", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp).clickable { search = "" })
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("پایه تحصیلی", color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    items((1..6).toList()) { grade ->
                        val selected = selectedGrade == grade
                        val bg by animateColorAsState(if (selected) Color(0xFF285777) else Color(0xFF1B2D42), animationSpec = tween(180), label = "grade-tile")
                        Row(Modifier.clip(RoundedCornerShape(13.dp)).background(bg)
                            .border(1.dp, if (selected) Color(0xFF83CDEB) else Color(0xFF40536A), RoundedCornerShape(13.dp))
                            .clickable { selectedGrade = grade }.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("پایه", color = Color(0xFFC8D7E5), fontSize = 10.sp)
                            Text(grade.toPersianEducationDigit(), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("دنیای آموزش", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.weight(1f))
                Text("۶ بخش آموزشی", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
            }
            if (visibleModules.isEmpty()) Text("بخشی با این عبارت پیدا نشد.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(20.dp), textAlign = TextAlign.Center)
            else visibleModules.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { module -> EducationModuleCard(module, Modifier.weight(1f)) { selectedModule = module } }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF172E48), Color(0xFF294B64))))
                .border(1.dp, Color(0xFFB99A5B).copy(alpha = 0.55f), RoundedCornerShape(20.dp)).padding(13.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                Box(Modifier.size(43.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFF47627A)), contentAlignment = Alignment.Center) {
                    TeacherIcon(MoalemIcon.TEACHING_IDEA, null, tint = Color(0xFFF3D18D), modifier = Modifier.size(29.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("یادگیری با ایده‌های تازه", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("پایه ${selectedGrade.toPersianEducationDigit()} انتخاب شده است.", color = Color(0xFFD3E1EC), fontSize = 10.sp)
                }
                TeacherIcon(MoalemIcon.ASSISTANT_QUICK_STAR, null, tint = Color(0xFFF3D18D), modifier = Modifier.size(22.dp))
            }
        } else EducationModuleDetail(selectedModule!!, selectedGrade) { selectedModule = null }
    }
}

@Composable
private fun EducationHero() {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp))
        .background(Brush.linearGradient(listOf(Color(0xFF174E50), Color(0xFF287B70), Color(0xFF3B8E7C))))
        .padding(horizontal = 17.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("ویژه معلمان دوره ابتدایی", color = Color(0xFFC9E8D9), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text("هر درس، یک شروع تازه", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black)
            Text("منابع و ایده‌های آموزشی در یک جا", color = Color(0xFFE1F0E8), fontSize = 10.sp)
        }
        EducationIllustration(0, Modifier.size(105.dp))
    }
}

@Composable
private fun EducationModuleCard(module: EducationModule, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(modifier.height(126.dp).shadow(3.dp, shape).clip(shape)
        .background(Color(0xFFFFFEFA))
        .border(1.dp, Color(0xFFE5E4DC), shape)
        .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(module.title, color = Color(0xFF273A38), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2)
            Text(module.subtitle, color = Color(0xFF7C8780), fontSize = 9.sp, lineHeight = 14.sp, maxLines = 2)
            Box(Modifier.width(27.dp).height(3.dp).clip(CircleShape).background(module.accent))
            Text("مشاهده", color = module.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        EducationIllustration(module.kind, Modifier.size(68.dp))
    }
}

@Composable
private fun EducationIllustration(kind: Int, modifier: Modifier = Modifier) {
    val icon = when (kind) {
        0 -> MoalemIcon.TEXTBOOKS
        1 -> MoalemIcon.LESSON_NOTES
        2 -> MoalemIcon.TEACHING_METHODS
        3 -> MoalemIcon.SAMPLE_QUESTIONS
        4 -> MoalemIcon.CREATIVE_ACTIVITIES
        else -> MoalemIcon.SAVED_BOOKMARKS
    }
    TeacherIcon(icon, null, modifier = modifier)
}

@Composable
private fun EducationModuleDetail(module: EducationModule, grade: Int, onBack: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            TeacherIcon(MoalemIcon.ACTION_BACK, "بازگشت", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(25.dp).clickable(onClick = onBack))
            Text("پایه ${grade.toPersianEducationDigit()}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Brush.linearGradient(module.colors))
            .border(1.dp, module.accent.copy(alpha = 0.75f), RoundedCornerShape(24.dp)).padding(19.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EducationIllustration(module.kind, Modifier.size(116.dp))
            Text(module.title, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
            Text(module.description, color = Color.White.copy(alpha = 0.86f), fontSize = 12.sp, lineHeight = 20.sp, textAlign = TextAlign.Center)
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surface)
            .border(1.dp, module.accent.copy(alpha = 0.35f), RoundedCornerShape(20.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("وضعیت این بخش", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text("ساختار و مسیر این بخش آماده شده است؛ اما بانک محتوای اختصاصی آن هنوز به برنامه متصل نشده. برای جلوگیری از نمایش مطالب غیرواقعی، محتوای نمونه یا ساختگی نشان داده نمی‌شود.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, lineHeight = 19.sp)
        }
    }
}

private fun Int.toPersianEducationDigit(): String =
    toString().map { char -> if (char in '0'..'9') ('۰'.code + (char - '0')).toChar() else char }.joinToString("")
