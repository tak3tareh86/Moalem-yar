package com.moalemyar.app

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
    val title: String, val subtitle: String, val kind: Int, val icon: ImageVector,
    val colors: List<Color>, val accent: Color, val description: String
)

@Composable
fun EducationHubScreen() {
    var selectedGrade by remember { mutableIntStateOf(1) }
    var search by remember { mutableStateOf("") }
    var selectedModule by remember { mutableStateOf<EducationModule?>(null) }
    val modules = remember {
        listOf(
            EducationModule("کتاب‌های درسی", "کتاب‌ها و محتوای پایه", 0, Icons.Rounded.MenuBook, listOf(Color(0xFF123D59), Color(0xFF1B5B78)), Color(0xFF78D8F4), "دسترسی به کتاب‌های درسی و محتوای فصل‌به‌فصل پایه انتخاب‌شده."),
            EducationModule("درس‌نامه‌ها", "مفهوم‌ها و نکته‌های کلیدی", 1, Icons.Rounded.AutoStories, listOf(Color(0xFF35264F), Color(0xFF594078)), Color(0xFFC7A6FF), "درس‌نامه‌های موضوعی، توضیح مفاهیم و نکته‌های مهم هر درس."),
            EducationModule("روش تدریس", "ایده‌ها و الگوهای آموزشی", 2, Icons.Rounded.CastForEducation, listOf(Color(0xFF123B34), Color(0xFF1D6652)), Color(0xFF71E0B8), "الگوهای تدریس، طراحی فعالیت و پیشنهادهای اجرای کلاس."),
            EducationModule("نمونه سؤال", "تمرین و ارزشیابی", 3, Icons.Rounded.Quiz, listOf(Color(0xFF49321D), Color(0xFF76502C)), Color(0xFFF0C17B), "بانک سؤال و تمرین‌های طبقه‌بندی‌شده برای مرور و ارزشیابی."),
            EducationModule("فعالیت‌های مکمل", "بازی و کاربرگ خلاق", 4, Icons.Rounded.Palette, listOf(Color(0xFF48283D), Color(0xFF713B5B)), Color(0xFFF0A9CF), "فعالیت‌های عملی، بازی‌های یادگیری و ایده‌های تکمیلی کلاس."),
            EducationModule("مطالب ذخیره‌شده", "محتوای نشان‌شده", 5, Icons.Rounded.Bookmark, listOf(Color(0xFF263B49), Color(0xFF3B5B6C)), Color(0xFF9DD7E9), "دسترسی یکجا به مطالبی که برای مراجعه بعدی ذخیره کرده‌اید.")
        )
    }
    val visibleModules = modules.filter { search.isBlank() || it.title.contains(search.trim(), true) || it.subtitle.contains(search.trim(), true) }

    Column(Modifier.fillMaxSize().background(Color(0xFFF4F1E8)).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (selectedModule == null) {
            EducationHero()
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).background(MaterialTheme.colorScheme.surface)
                .border(1.dp, Color(0xFF42617C).copy(alpha = 0.55f), RoundedCornerShape(17.dp))
                .padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                TeacherIcon(Icons.Rounded.Search, null, tint = Color(0xFF83CDEB), modifier = Modifier.size(21.dp))
                BasicTextField(value = search, onValueChange = { search = it }, singleLine = true, modifier = Modifier.weight(1f),
                    textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp),
                    decorationBox = { inner -> Box { if (search.isBlank()) Text("جست‌وجوی بخش آموزشی...", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp); inner() } })
                if (search.isNotBlank()) TeacherIcon(Icons.Rounded.Close, "پاک کردن جست‌وجو", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp).clickable { search = "" })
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
                    TeacherIcon(Icons.Rounded.Lightbulb, null, tint = Color(0xFFF3D18D), modifier = Modifier.size(27.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("یادگیری با ایده‌های تازه", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("پایه ${selectedGrade.toPersianEducationDigit()} انتخاب شده است.", color = Color(0xFFD3E1EC), fontSize = 10.sp)
                }
                TeacherIcon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFFF3D18D), modifier = Modifier.size(20.dp))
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
    Canvas(modifier) {
        val scale = size.minDimension / 100f
        drawContext.transform.scale(scale, scale, Offset.Zero)
        // Contact shadow gives each object a grounded, raised silhouette.
        drawOval(Color(0x350D2024), Offset(13f, 83f), Size(74f, 11f))
        fun rounded(x: Float, y: Float, w: Float, h: Float, r: Float, colors: List<Color>) {
            drawRoundRect(Brush.linearGradient(colors, Offset(x, y), Offset(x + w, y + h)),
                Offset(x, y), Size(w, h), CornerRadius(r))
            drawRoundRect(Color.White.copy(alpha = 0.30f), Offset(x + 3f, y + 2f),
                Size(w - 6f, 2.2f), CornerRadius(2f))
            drawRoundRect(Color.Black.copy(alpha = 0.12f), Offset(x + w - 3f, y + 5f),
                Size(2.5f, h - 10f), CornerRadius(2f))
        }
        when (kind) {
            0 -> { // Thick, open hardback book
                rounded(10f, 30f, 43f, 52f, 7f, listOf(Color(0xFFFFB45C), Color(0xFFB94E27), Color(0xFF71301F)))
                rounded(49f, 30f, 42f, 52f, 7f, listOf(Color(0xFFFFB45C), Color(0xFFB94E27), Color(0xFF71301F)))
                rounded(14f, 22f, 36f, 53f, 5f, listOf(Color.White, Color(0xFFFFF0C9), Color(0xFFD8C28F)))
                rounded(51f, 22f, 35f, 53f, 5f, listOf(Color.White, Color(0xFFFFF0C9), Color(0xFFD8C28F)))
                repeat(4) { i ->
                    drawLine(Color(0xFFB8A77F), Offset(21f, 37f+i*8), Offset(44f, 37f+i*8), 1.7f)
                    drawLine(Color(0xFFB8A77F), Offset(58f, 37f+i*8), Offset(79f, 37f+i*8), 1.7f)
                }
                drawLine(Color(0xFF8C3D26), Offset(50f, 24f), Offset(50f, 77f), 3f)
            }
            1 -> { // Floating lesson notebook and pencil
                rounded(17f, 23f, 62f, 57f, 8f, listOf(Color(0xFFBBA6F5), Color(0xFF7051B3), Color(0xFF443078)))
                rounded(12f, 17f, 62f, 57f, 8f, listOf(Color.White, Color(0xFFE9E0FF), Color(0xFFC9B9F0)))
                rounded(22f, 27f, 43f, 39f, 4f, listOf(Color.White, Color(0xFFF3F0FF), Color(0xFFDCD2F4)))
                repeat(3) { i -> drawLine(Color(0xFF9A82CB), Offset(28f, 37f+i*9), Offset(57f, 37f+i*9), 2f) }
                rounded(72f, 32f, 10f, 48f, 4f, listOf(Color(0xFFFFE08A), Color(0xFFE89A32), Color(0xFFAC5B20)))
                drawPath(Path().apply { moveTo(72f,80f); lineTo(82f,80f); lineTo(77f,91f); close() }, Brush.linearGradient(listOf(Color(0xFFE9C9A0),Color(0xFF8D6041))))
            }
            2 -> { // Freestanding classroom chalkboard
                rounded(7f, 17f, 86f, 63f, 7f, listOf(Color(0xFFD7A06A), Color(0xFF82502F), Color(0xFF4D3024)))
                rounded(13f, 22f, 74f, 50f, 4f, listOf(Color(0xFF4FAF8B), Color(0xFF24775B), Color(0xFF154C3B)))
                drawLine(Color(0xFFEFF8D9), Offset(25f,38f), Offset(57f,38f), 3f)
                drawLine(Color(0xFFEFF8D9), Offset(25f,49f), Offset(72f,49f), 2.4f)
                drawCircle(Color(0xFFFFD16C), 5f, Offset(70f,34f))
                rounded(42f, 79f, 16f, 7f, 3f, listOf(Color(0xFFE5B078), Color(0xFF9C5C34), Color(0xFF65391F)))
            }
            3 -> { // Glossy assessment clipboard
                rounded(20f, 17f, 62f, 69f, 9f, listOf(Color(0xFFFFC078), Color(0xFFBD6C31), Color(0xFF79401F)))
                rounded(27f, 24f, 48f, 57f, 5f, listOf(Color.White, Color(0xFFF2F4EC), Color(0xFFD3DCCF)))
                rounded(39f, 12f, 25f, 14f, 5f, listOf(Color(0xFF9FC6F5), Color(0xFF477CB8), Color(0xFF294B78)))
                repeat(3) { i ->
                    val y=39f+i*13f
                    rounded(33f,y-5f,10f,10f,3f,listOf(Color(0xFF9FE1B4),Color(0xFF399D68),Color(0xFF216342)))
                    drawLine(Color.White,Offset(35f,y),Offset(38f,y+3f),1.8f)
                    drawLine(Color.White,Offset(38f,y+3f),Offset(43f,y-3f),1.8f)
                    drawLine(Color(0xFF9AA69D),Offset(49f,y),Offset(68f,y),2f)
                }
            }
            4 -> { // Sculpted painter palette with raised paint drops
                drawOval(Color(0xFF9C405E), Offset(13f,19f), Size(76f,66f))
                drawOval(Brush.linearGradient(listOf(Color(0xFFFFC6D5),Color(0xFFE8799B),Color(0xFFAC3E68))), Offset(12f,14f), Size(76f,65f))
                drawOval(Color(0xFFFFE8E8), Offset(20f,20f), Size(57f,51f))
                listOf(Color(0xFFFFB34F),Color(0xFF55BDA0),Color(0xFF8C80D7),Color(0xFFE96C85),Color(0xFF4E9CC5)).forEachIndexed { i, color ->
                    val pts=listOf(Offset(31f,35f),Offset(49f,25f),Offset(68f,37f),Offset(62f,58f),Offset(34f,61f))
                    val p=pts[i]
                    drawCircle(Color.Black.copy(alpha=.15f),7.5f,Offset(p.x+1.5f,p.y+2f))
                    drawCircle(Brush.linearGradient(listOf(Color.White,color,color.copy(red=(color.red*.65f).coerceIn(0f,1f),green=(color.green*.65f).coerceIn(0f,1f),blue=(color.blue*.65f).coerceIn(0f,1f))),p,Offset(p.x+8f,p.y+8f)),7.5f,p)
                    drawCircle(Color.White.copy(alpha=.55f),2f,Offset(p.x-2f,p.y-2f))
                }
            }
            else -> { // Stacked books and raised golden bookmark
                rounded(15f,30f,65f,52f,7f,listOf(Color(0xFF9CD9E8),Color(0xFF397E9D),Color(0xFF21465E)))
                rounded(10f,22f,65f,52f,7f,listOf(Color(0xFFB7A7F0),Color(0xFF6D63AE),Color(0xFF39396F)))
                rounded(17f,28f,49f,40f,3f,listOf(Color(0xFFFFF8DF),Color(0xFFE8DDBD),Color(0xFFC5B58D)))
                drawPath(Path().apply { moveTo(57f,10f); lineTo(80f,10f); lineTo(80f,60f); lineTo(68f,51f); lineTo(57f,60f); close() },
                    Brush.linearGradient(listOf(Color(0xFFFFE18A),Color(0xFFE79A32),Color(0xFF9C551E))))
                drawLine(Color.White.copy(alpha=.8f),Offset(61f,14f),Offset(61f,45f),2f)
                drawLine(Color(0xFF9AA99F),Offset(25f,39f),Offset(55f,39f),2f)
                drawLine(Color(0xFF9AA99F),Offset(25f,49f),Offset(51f,49f),2f)
            }
        }
        drawContext.transform.scale(1f/scale, 1f/scale, Offset.Zero)
    }
}

@Composable
private fun EducationModuleDetail(module: EducationModule, grade: Int, onBack: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            TeacherIcon(Icons.Rounded.ArrowForward, "بازگشت", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(25.dp).clickable(onClick = onBack))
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
