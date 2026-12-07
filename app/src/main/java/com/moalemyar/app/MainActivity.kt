package com.moalemyar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalLayoutDirection

private val Background = Color(0xFF08070B)
private val Gold = Color(0xFFFFA51F)
private val GoldLight = Color(0xFFFFD16A)
private val White = Color(0xFFF4F1F8)
private val Muted = Color(0xFFB7B1C2)
private val Purple = Color(0xFFC65BFF)
private val Blue = Color(0xFF36A9FF)
private val Green = Color(0xFF22D99A)
private val Teal = Color(0xFF20D8D0)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        setContent { MaterialTheme { MoalemYarApp() } }
    }
}

@Composable
fun MoalemYarApp() {
    var selectedTab by remember { mutableIntStateOf(1) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(Modifier.fillMaxSize(), color = Background) {
            Box(Modifier.fillMaxSize()) {
                ReferenceBackdrop()
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                ) {
                    Spacer(Modifier.height(12.dp))
                    Header()
                    Spacer(Modifier.height(11.dp))
                    MainShortcuts()
                    Spacer(Modifier.height(13.dp))
                    ClassSelectors()
                    Spacer(Modifier.height(10.dp))
                    ClassOverview()
                    Spacer(Modifier.height(11.dp))
                    AttendanceStats()
                    Spacer(Modifier.height(14.dp))
                    QuickAccess()
                    Spacer(Modifier.height(11.dp))
                    AttendanceStatus()
                    Spacer(Modifier.height(76.dp))
                }
                BottomBar(selectedTab, { selectedTab = it }, Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

@Composable
private fun ReferenceBackdrop() {
    Box(Modifier.fillMaxSize().background(
        Brush.verticalGradient(listOf(Color(0xFF100D12), Background, Color(0xFF09070A)))
    )) {
        Box(Modifier.offset(x = (-105).dp, y = 110.dp).size(250.dp).blur(95.dp)
            .background(Gold.copy(alpha = .24f), CircleShape))
        Box(Modifier.align(Alignment.CenterEnd).offset(x = 100.dp, y = 250.dp).size(230.dp)
            .blur(100.dp).background(Color(0xFF9B4A19).copy(alpha = .16f), CircleShape))
        Box(Modifier.offset(x = (-70).dp, y = 900.dp).size(220.dp).blur(95.dp)
            .background(Gold.copy(alpha = .15f), CircleShape))
        Canvas(Modifier.fillMaxSize()) {
            val p1 = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, size.height * .25f)
                cubicTo(size.width * .28f, size.height * .30f, size.width * .34f, size.height * .14f, size.width * .62f, size.height * .12f)
                cubicTo(size.width * .84f, size.height * .10f, size.width * .82f, size.height * .22f, size.width, size.height * .19f)
            }
            drawPath(p1, Brush.linearGradient(listOf(Color.Transparent, Gold.copy(alpha = .32f), Color.Transparent)), style = Stroke(width = 1.4.dp.toPx()))
            val p2 = androidx.compose.ui.graphics.Path().apply {
                moveTo(0f, size.height * .59f)
                cubicTo(size.width * .22f, size.height * .64f, size.width * .30f, size.height * .53f, size.width * .55f, size.height * .58f)
                cubicTo(size.width * .78f, size.height * .64f, size.width * .85f, size.height * .54f, size.width, size.height * .61f)
            }
            drawPath(p2, Brush.horizontalGradient(listOf(Gold.copy(alpha = .35f), Color.White.copy(alpha = .08f), Color.Transparent)), style = Stroke(width = 1.dp.toPx()))
            val lowerWave = androidx.compose.ui.graphics.Path().apply {
                moveTo(-size.width * .08f, size.height * .91f)
                cubicTo(size.width * .20f, size.height * .77f, size.width * .29f, size.height * 1.01f, size.width * .55f, size.height * .93f)
                cubicTo(size.width * .78f, size.height * .86f, size.width * .89f, size.height * .98f, size.width * 1.08f, size.height * .87f)
            }
            drawPath(lowerWave, Brush.horizontalGradient(listOf(Gold.copy(alpha = .48f), Color(0xFFFFD18B).copy(alpha = .18f), Color.Transparent)), style = Stroke(width = 2.dp.toPx()))
            val upperSilk = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width * .40f, 0f)
                cubicTo(size.width * .52f, size.height * .07f, size.width * .53f, size.height * .13f, size.width * .69f, size.height * .10f)
                cubicTo(size.width * .83f, size.height * .07f, size.width * .88f, size.height * .01f, size.width * 1.04f, size.height * .04f)
            }
            drawPath(upperSilk, Color.White.copy(alpha = .13f), style = Stroke(width = 1.2.dp.toPx()))
            // Tiny warm glints scattered along the flowing ribbons.
            listOf(
                Offset(size.width * .08f, size.height * .33f),
                Offset(size.width * .91f, size.height * .45f),
                Offset(size.width * .12f, size.height * .72f),
                Offset(size.width * .84f, size.height * .88f)
            ).forEachIndexed { index, point ->
                drawCircle(GoldLight.copy(alpha = .30f - index * .035f), 2.dp.toPx(), point)
                drawCircle(Color.White.copy(alpha = .12f), 4.dp.toPx(), point)
            }
        }
    }
}

@Composable
private fun Header() {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            Text("فضای مدیریت کلاس", color = White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("سال تحصیلی: ۱۴۰۵-۱۴۰۶", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.width(7.dp))
                Box(Modifier.size(8.dp).background(Gold, CircleShape))
            }
        }
        Spacer(Modifier.width(15.dp))
        RoundIcon(Icons.Rounded.CalendarMonth, false, Purple)
        Spacer(Modifier.width(10.dp))
        RoundIcon(Icons.Rounded.School, true, Gold)
    }
}

@Composable
private fun RoundIcon(icon: ImageVector, active: Boolean, color: Color) {
    Box(
        Modifier.size(48.dp).clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(0xFF34303A), Color(0xFF101016))))
            .border(1.dp, color.copy(alpha = if (active) .75f else .24f), CircleShape)
            .then(if (active) Modifier.shadow(13.dp, CircleShape, ambientColor = Gold, spotColor = Gold) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = if (active) GoldLight else Color(0xFFC8C2D8), modifier = Modifier.size(29.dp))
        if (!active) Box(Modifier.align(Alignment.TopEnd).offset((-1).dp, 1.dp).size(9.dp).background(Color.Red, CircleShape))
    }
}

@Composable
private fun MainShortcuts() {
    var selectedShortcut by remember { mutableIntStateOf(0) }
    Row(
        Modifier.fillMaxWidth().height(178.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1.12f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShortcutTile("نمای کلی", Icons.Rounded.GridView, selectedShortcut == 0, Modifier.weight(1f)) { selectedShortcut = 0 }
                ShortcutTile("حضور و غیاب", Icons.Rounded.FactCheck, selectedShortcut == 1, Modifier.weight(1f)) { selectedShortcut = 1 }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShortcutTile("تدریس", Icons.Rounded.CastConnected, selectedShortcut == 2, Modifier.weight(1f)) { selectedShortcut = 2 }
                ShortcutTile("گروه‌ها و گزارش", Icons.Rounded.BarChart, selectedShortcut == 3, Modifier.weight(1f)) { selectedShortcut = 3 }
            }
        }
        AcademicStillLife(Modifier.weight(.88f).fillMaxHeight())
    }
    Spacer(Modifier.height(10.dp))
    GlassPanel(
        Modifier.fillMaxWidth().clickable { selectedShortcut = 4 },
        radius = 30.dp,
        padding = 15.dp,
        highlighted = selectedShortcut == 4,
        accent = Color(0xFFC9C6E8)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(Icons.Rounded.Groups, null, tint = Color(0xFFC9C6E8), modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(12.dp))
            Text("دانش‌آموزان", color = White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.weight(1f))
            Icon(Icons.Rounded.ChevronLeft, null, tint = Muted)
        }
    }
}

@Composable
private fun AcademicStillLife(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        // Warm atmospheric glow behind the objects.
        drawCircle(
            Brush.radialGradient(listOf(Gold.copy(alpha = .30f), Color(0xFF9A4317).copy(alpha = .12f), Color.Transparent)),
            radius = w * .72f,
            center = Offset(w * .43f, h * .53f)
        )
        // Floating amber details.
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE0A0), Gold, Color(0xFF8A390D))), w * .095f, Offset(w * .13f, h * .26f))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFD88B), Color(0xFFB65A19), Color(0xFF51240F))), w * .055f, Offset(w * .83f, h * .15f))
        drawCircle(Color(0xFFFFC46A).copy(alpha = .7f), w * .018f, Offset(w * .75f, h * .42f))
        // Stacked books: pages, covers and gold page edges.
        val bookLeft = w * .08f
        val bookWidth = w * .83f
        val bookHeight = h * .15f
        val firstY = h * .68f
        // Soft cast shadow beneath the stacked books.
        drawRoundRect(
            Brush.radialGradient(listOf(Color.Black.copy(alpha = .62f), Color.Transparent)),
            Offset(bookLeft - w * .015f, firstY + h * .09f),
            androidx.compose.ui.geometry.Size(bookWidth + w * .07f, h * .30f),
            androidx.compose.ui.geometry.CornerRadius(w * .10f)
        )
        for (i in 0..1) {
            val y = firstY + i * h * .145f
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFFFFE5B5), Color(0xFFB78A5A), Color(0xFF4A3025))),
                Offset(bookLeft + w * .03f, y),
                androidx.compose.ui.geometry.Size(bookWidth, bookHeight),
                androidx.compose.ui.geometry.CornerRadius(w * .035f)
            )
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFF50301F), Color(0xFF170F10), Color(0xFF08080C))),
                Offset(bookLeft, y - h * .025f),
                androidx.compose.ui.geometry.Size(bookWidth, h * .045f),
                androidx.compose.ui.geometry.CornerRadius(w * .025f)
            )
            drawLine(Gold.copy(alpha = .8f), Offset(bookLeft + w * .08f, y + h * .035f), Offset(bookLeft + bookWidth - w * .06f, y + h * .035f), w * .008f)
            drawLine(Color(0xFFFFDCA2).copy(alpha = .5f), Offset(bookLeft + w * .08f, y + h * .075f), Offset(bookLeft + bookWidth - w * .09f, y + h * .075f), w * .004f)
            // Individual page grooves and a curved leather spine.
            for (line in 0..4) {
                val yy = y + h * (.045f + line * .012f)
                drawLine(Color(0xFF5C402E).copy(alpha = .42f), Offset(bookLeft + w * .13f, yy), Offset(bookLeft + bookWidth - w * .12f, yy), w * .0025f)
            }
            val spine = androidx.compose.ui.graphics.Path().apply {
                moveTo(bookLeft + w * .035f, y - h * .012f)
                cubicTo(bookLeft - w * .005f, y + h * .025f, bookLeft - w * .005f, y + h * .09f, bookLeft + w * .035f, y + h * .14f)
            }
            drawPath(spine, Color(0xFF08070B).copy(alpha = .65f), style = Stroke(width = w * .025f))
        }
        // Graduation cap body and top board.
        val capY = h * .43f
        val cap = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * .12f, capY + h * .10f)
            lineTo(w * .53f, capY)
            lineTo(w * .94f, capY + h * .10f)
            lineTo(w * .55f, capY + h * .22f)
            close()
        }
        drawPath(cap, Brush.linearGradient(listOf(Color(0xFF55515C), Color(0xFF100E15), Color(0xFF302936))))
        val board = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * .10f, capY + h * .09f)
            lineTo(w * .54f, capY - h * .025f)
            lineTo(w * .97f, capY + h * .08f)
            lineTo(w * .55f, capY + h * .20f)
            close()
        }
        drawPath(board, Brush.linearGradient(listOf(Color(0xFF77717D), Color(0xFF17131B), Color(0xFF4B414B))))
        drawPath(board, Color(0xFFFFD08A).copy(alpha = .7f), style = Stroke(width = w * .009f))
        // Polished highlight across the upper bevel of the cap.
        drawLine(Color.White.copy(alpha = .28f), Offset(w * .18f, capY + h * .085f), Offset(w * .53f, capY - h * .005f), w * .006f)
        drawLine(Color(0xFF09080D).copy(alpha = .7f), Offset(w * .55f, capY + h * .20f), Offset(w * .94f, capY + h * .10f), w * .012f)
        // Tassel and its small gold drop.
        drawLine(GoldLight, Offset(w * .55f, capY + h * .09f), Offset(w * .60f, capY + h * .34f), w * .018f)
        drawCircle(Gold, w * .025f, Offset(w * .60f, capY + h * .35f))
        drawCircle(Color(0xFFFFE6B8).copy(alpha = .55f), w * .008f, Offset(w * .594f, capY + h * .344f))
        // Pencil cup with a fan of pencils.
        drawRoundRect(
            Brush.horizontalGradient(listOf(Color(0xFF1A1515), Color(0xFF60402A), Color(0xFF160F11))),
            Offset(w * .02f, h * .53f),
            androidx.compose.ui.geometry.Size(w * .22f, h * .19f),
            androidx.compose.ui.geometry.CornerRadius(w * .025f)
        )
        for (i in 0..4) {
            val x = w * (.055f + i * .043f)
            val lean = if (i % 2 == 0) -w * .035f else w * .025f
            val top = h * (.35f - (i % 3) * .035f)
            val tip = androidx.compose.ui.graphics.Path().apply {
                moveTo(x + lean - w * .012f, top + h * .035f)
                lineTo(x + lean, top)
                lineTo(x + lean + w * .012f, top + h * .035f)
            }
            drawLine(Color(0xFF1B171B), Offset(x, h * .55f), Offset(x + lean, top + h * .035f), w * .025f, cap = StrokeCap.Round)
            drawPath(tip, Color(0xFFFFD69A))
            drawLine(Gold.copy(alpha = .8f), Offset(x + lean, top + h * .04f), Offset(x + lean, top + h * .065f), w * .012f)
        }
        // Subtle illuminated desk curve.
        val desk = androidx.compose.ui.graphics.Path().apply {
            moveTo(0f, h * .86f)
            cubicTo(w * .28f, h * .78f, w * .60f, h * .94f, w, h * .84f)
        }
        drawPath(desk, Gold.copy(alpha = .65f), style = Stroke(width = 1.3.dp.toPx()))
    }
}

@Composable
private fun ShortcutTile(
    title: String,
    icon: ImageVector,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val fg = if (active) GoldLight else Color(0xFFD8D5E4)
    val scale by animateFloatAsState(if (active) 1.015f else 1f, tween(190), label = "shortcutScale")
    GlassPanel(
        modifier.graphicsLayer { scaleX = scale; scaleY = scale }
            .height(80.dp).clickable(onClick = onClick),
        radius = 29.dp,
        padding = 13.dp,
        highlighted = active,
        accent = if (active) Gold else Purple
    ) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(29.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ChevronLeft, null, tint = fg.copy(alpha = .85f))
                Spacer(Modifier.weight(1f))
                Text(title, color = White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun ClassSelectors() {
    var selectedGrade by remember { mutableStateOf("پایه ۱") }
    var selectedClass by remember { mutableStateOf("الف") }
    val classOptions = remember { mutableStateListOf("الف", "ب", "ج", "د") }
    var showAddClass by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Column(Modifier.weight(1f)) {
            Text("پایه تحصیلی", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(end = 8.dp, bottom = 7.dp))
            SelectorBox(selectedGrade, Icons.Rounded.School, listOf("پایه ۱", "پایه ۲", "پایه ۳", "پایه ۴", "پایه ۵", "پایه ۶")) { selectedGrade = it }
        }
        Column(Modifier.weight(1f)) {
            Text("کلاس", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(end = 8.dp, bottom = 7.dp))
            SelectorBox(selectedClass, Icons.Rounded.Groups, classOptions) { selectedClass = it }
        }
        Box(
            Modifier.padding(bottom = 1.dp).size(62.dp).clip(CircleShape)
                .background(Brush.linearGradient(listOf(Color(0xFFFFC45B), Color(0xFFE8750B))))
                .border(1.dp, GoldLight, CircleShape)
                .shadow(12.dp, CircleShape, ambientColor = Gold, spotColor = Gold)
                .clickable { showAddClass = !showAddClass },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(32.dp)) }
        DropdownMenu(
            expanded = showAddClass,
            onDismissRequest = { showAddClass = false },
            modifier = Modifier.background(Color(0xFF211C27))
        ) {
            DropdownMenuItem(
                text = { Text("افزودن کلاس جدید", color = GoldLight) },
                onClick = {
                    val next = listOf("هـ", "و", "ز", "ح").firstOrNull { it !in classOptions }
                    if (next != null) {
                        classOptions.add(next)
                        selectedClass = next
                    }
                    showAddClass = false
                }
            )
            DropdownMenuItem(
                text = { Text("مدیریت کلاس‌ها", color = White) },
                onClick = { showAddClass = false }
            )
        }
    }
}

@Composable
private fun SelectorBox(value: String, icon: ImageVector, options: List<String>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        GlassPanel(
            Modifier.fillMaxWidth().height(38.dp).clickable { expanded = true },
            radius = 25.dp,
            padding = 12.dp
        ) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.ExpandMore, null, tint = Color(0xFFD9D3E5), modifier = Modifier.size(25.dp))
                Spacer(Modifier.weight(1f))
                Text(value, color = White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(10.dp))
                Icon(icon, null, tint = Color(0xFFD4D2E7), modifier = Modifier.size(25.dp))
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(Color(0xFF211C27))
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option, color = if (option == value) GoldLight else White) },
                    onClick = { onSelect(option); expanded = false }
                )
            }
        }
    }
}

@Composable
private fun ClassOverview() {
    GlassPanel(
        Modifier.fillMaxWidth().height(158.dp),
        radius = 34.dp,
        padding = 19.dp,
        highlighted = true,
        accent = Gold
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.clip(CircleShape).background(Gold.copy(alpha = .17f)).border(1.dp, Gold.copy(alpha = .5f), CircleShape).padding(horizontal = 12.dp, vertical = 7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Groups, null, tint = GoldLight, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("دانش‌آموزی کلاس", color = GoldLight, fontSize = 10.sp)
                    }
                }
                Spacer(Modifier.weight(1f))
                GlassIconButton(Icons.Rounded.CalendarMonth, "نمای امروز")
            }
            Spacer(Modifier.height(12.dp))
            Text("پایه ۱  ·  کلاس الف", color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.End))
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                NeonRing("دانش‌آموز", "۰", Green)
                NeonRing("حاضر", "۰", Blue)
                NeonRing("غایب", "۰", Purple)
            }
            Spacer(Modifier.height(5.dp))
        }
    }
}

@Composable
private fun GlassIconButton(icon: ImageVector, label: String) {
    Row(
        Modifier.clip(CircleShape)
            .background(Brush.horizontalGradient(listOf(Color(0x33231E2B), Color(0x66211A27))))
            .border(1.dp, Gold.copy(alpha = .30f), CircleShape)
            .padding(start = 11.dp, end = 7.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, label, tint = Color(0xFFE7DFF1), modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(7.dp))
        Text(label, color = Color(0xFFE0D9E8), fontSize = 11.sp)
    }
}

@Composable
private fun NeonRing(label: String, value: String, color: Color) {
    val progress by animateFloatAsState(targetValue = .80f, animationSpec = tween(1150), label = "ringProgress")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(68.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawArc(color.copy(alpha = .13f), -90f, 360f, false, style = Stroke(5.dp.toPx()))
                drawArc(Brush.sweepGradient(listOf(color.copy(alpha = .35f), color, Color.White.copy(alpha = .7f), color)), -90f, 360f * progress, false, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
            }
            Text(value, color = White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(5.dp))
        Text(label, color = if (color == Purple) Purple else White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun AttendanceStats() {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        SmallMetric("حاضر", "۰", Icons.Rounded.Sync, Green, Modifier.weight(1f))
        SmallMetric("ثبت‌شده", "۰", Icons.Rounded.AssignmentTurnedIn, Blue, Modifier.weight(1f))
        SmallMetric("تأخیر", "۰", Icons.Rounded.History, Purple, Modifier.weight(1f))
    }
}

@Composable
private fun SmallMetric(title: String, value: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    GlassPanel(modifier.height(104.dp), radius = 25.dp, padding = 9.dp, accent = color) {
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier.align(Alignment.TopCenter).padding(top = 2.dp).size(48.dp)
                    .background(Brush.radialGradient(listOf(color.copy(alpha = .17f), Color.Transparent)), CircleShape)
            )
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(icon, null, tint = color, modifier = Modifier.size(22.dp))
                Spacer(Modifier.height(3.dp))
                Text(value, color = White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(title, color = Color(0xFFE1DCE9), fontSize = 11.sp)
            }
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth(.56f).height(2.dp)
                    .clip(CircleShape).background(color.copy(alpha = .48f))
            )
        }
    }
}

@Composable
private fun QuickAccess() {
    var selectedAction by remember { mutableIntStateOf(-1) }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("⚡", fontSize = 20.sp)
            Spacer(Modifier.width(5.dp))
            Text("دسترسی سریع", color = White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(9.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            PillAction("ثبت حضور", Icons.Rounded.CheckBox, Teal, Modifier.weight(1f), selectedAction == 0) { selectedAction = if (selectedAction == 0) -1 else 0 }
            PillAction("پیوندها", Icons.Rounded.Groups, Gold, Modifier.weight(1f), selectedAction == 1) { selectedAction = if (selectedAction == 1) -1 else 1 }
            PillAction("شروع تدریس", Icons.Rounded.CastConnected, Purple, Modifier.weight(1f), selectedAction == 2) { selectedAction = if (selectedAction == 2) -1 else 2 }
        }
    }
}

@Composable
private fun PillAction(
    title: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: () -> Unit = {}
) {
    val scale by animateFloatAsState(if (selected) 1.035f else 1f, tween(180), label = "quickActionScale")
    val shape = RoundedCornerShape(30.dp)
    Row(
        modifier.graphicsLayer { scaleX = scale; scaleY = scale }
            .height(46.dp).clip(shape)
            .background(Brush.linearGradient(
                if (selected) listOf(color.copy(alpha = .42f), Color(0xFF211A27), Color(0xFF100D14))
                else listOf(color.copy(alpha = .25f), Color(0xFF17131D), Color(0xFF0D0B11))
            ))
            .border(if (selected) 1.5.dp else 1.dp, color.copy(alpha = if (selected) 1f else .72f), shape)
            .drawBehind {
                drawLine(Color.White.copy(alpha = if (selected) .24f else .12f), Offset(18f, 1f), Offset(size.width - 18f, 1f), 1.dp.toPx())
                if (selected) drawRoundRect(color.copy(alpha = .10f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2))
            }
            .shadow(if (selected) 13.dp else 7.dp, shape, ambientColor = color, spotColor = color)
            .clickable(onClick = onClick).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.ChevronLeft, null, tint = color)
        Spacer(Modifier.width(3.dp))
        Text(title, color = White, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
        Spacer(Modifier.width(5.dp))
        Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
    }
}

@Composable
private fun AttendanceStatus() {
    GlassPanel(Modifier.fillMaxWidth().height(42.dp), radius = 28.dp, padding = 13.dp) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AccessTime, null, tint = Color(0xFFD5D0E0), modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(9.dp))
            Text("۰ از ۰ حاضر", color = White, fontSize = 12.sp)
            Spacer(Modifier.weight(1f))
            Text("وضعیت حضور امروز", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(9.dp).background(Green, CircleShape).shadow(6.dp, CircleShape, ambientColor = Green))
        }
    }
}

@Composable
private fun GlassPanel(
    modifier: Modifier = Modifier,
    radius: androidx.compose.ui.unit.Dp = 24.dp,
    padding: androidx.compose.ui.unit.Dp = 14.dp,
    highlighted: Boolean = false,
    accent: Color = Color(0xFFB6A9D3),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(radius)
    Column(
        modifier.clip(shape)
            .background(Brush.linearGradient(
                listOf(Color(0xE526222D), Color(0xF20F0D15), Color(0xD91B1721)),
                start = Offset.Zero, end = Offset(800f, 700f)
            ))
            .border(
                1.dp,
                Brush.linearGradient(
                    if (highlighted) listOf(GoldLight.copy(alpha = .95f), accent.copy(alpha = .5f), Color.White.copy(alpha = .12f), Gold.copy(alpha = .7f))
                    else listOf(Color.White.copy(alpha = .30f), Color.White.copy(alpha = .07f), accent.copy(alpha = .22f))
                ),
                shape
            )
            .drawBehind {
                drawCircle(
                    Brush.radialGradient(
                        listOf(accent.copy(alpha = if (highlighted) .18f else .075f), Color.Transparent),
                        center = Offset(size.width * .92f, size.height * .08f),
                        radius = size.width * .72f
                    ),
                    radius = size.width * .72f,
                    center = Offset(size.width * .92f, size.height * .08f)
                )
                drawLine(Color.White.copy(alpha = .11f), Offset(18f, 1f), Offset(size.width - 18f, 1f), 1.dp.toPx())
                val reflection = androidx.compose.ui.graphics.Path().apply {
                    moveTo(-size.width * .08f, size.height * .84f)
                    cubicTo(size.width * .20f, size.height * .62f, size.width * .36f, size.height * 1.08f, size.width * .66f, size.height * .88f)
                    cubicTo(size.width * .82f, size.height * .77f, size.width * .94f, size.height * .80f, size.width * 1.08f, size.height * .70f)
                }
                drawPath(
                    reflection,
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = .11f), accent.copy(alpha = if (highlighted) .24f else .08f), Color.Transparent)),
                    style = Stroke(width = 1.1.dp.toPx())
                )
                val glint = androidx.compose.ui.graphics.Path().apply {
                    moveTo(size.width * .12f, size.height * .10f)
                    cubicTo(size.width * .34f, size.height * .02f, size.width * .55f, size.height * .10f, size.width * .78f, size.height * .04f)
                }
                drawPath(glint, Color.White.copy(alpha = .055f), style = Stroke(width = .8.dp.toPx()))
            }
            .then(if (highlighted) Modifier.shadow(13.dp, shape, ambientColor = accent, spotColor = accent) else Modifier)
            .padding(padding),
        content = content
    )
}

@Composable
private fun BottomBar(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val items = listOf(
        Triple("خانه", Icons.Rounded.Home, 0),
        Triple("کلاس", Icons.Rounded.Groups, 1),
        Triple("آموزش", Icons.Rounded.MenuBook, 2),
        Triple("برنامه", Icons.Rounded.CalendarMonth, 3),
        Triple("ابزار", Icons.Rounded.GridView, 4),
        Triple("یادآور", Icons.Rounded.Notifications, 5)
    )
    Row(
        modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 9.dp)
            .clip(RoundedCornerShape(38.dp))
            .background(Brush.verticalGradient(listOf(Color(0xF02B2530), Color(0xF20D0B11))))
            .border(1.dp, Color.White.copy(alpha = .25f), RoundedCornerShape(38.dp))
            .padding(horizontal = 5.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { (label, icon, index) ->
            val active = selected == index
            val tint by animateColorAsState(if (active) Color.White else Color(0xFFB9B3C4), tween(220), label = "navColor")
            val scale by animateFloatAsState(if (active) 1f else .94f, tween(220), label = "navScale")
            Column(
                Modifier.weight(1f).graphicsLayer { scaleX = scale; scaleY = scale }.clip(RoundedCornerShape(25.dp))
                    .then(if (active) Modifier.background(Brush.verticalGradient(listOf(Color(0xFFFFB52E), Color(0xFFB95A08)))).border(1.dp, GoldLight, RoundedCornerShape(25.dp)).shadow(9.dp, RoundedCornerShape(25.dp), ambientColor = Gold, spotColor = Gold) else Modifier)
                    .clickable { onSelect(index) }.padding(vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(if (active) 27.dp else 23.dp))
                Spacer(Modifier.height(4.dp))
                Text(label, color = tint, fontSize = 10.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                if (active) {
                    Spacer(Modifier.height(3.dp))
                    Box(Modifier.width(27.dp).height(3.dp).clip(CircleShape).background(GoldLight))
                }
            }
        }
    }
}
