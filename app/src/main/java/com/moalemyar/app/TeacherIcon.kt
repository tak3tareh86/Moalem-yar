package com.moalemyar.app

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.drawImage
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * One shared, full-colour 3D icon renderer for every screen in Moalem-yar.
 * Each Material symbol is mapped to the closest original dimensional artwork
 * in the 4x4 educational illustration atlas. The atlas artwork retains its
 * own colours, highlights, bevels and cast shadows; caller tint is intentionally
 * not applied because it would flatten/desaturate the 3D illustration.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun TeacherIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified
) {
    val atlas = ImageBitmap.imageResource(R.drawable.teacher_icon_atlas)
    val cell = iconAtlasCell(imageVector.name)
    Canvas(modifier.semantics {
        this.contentDescription = contentDescription ?: imageVector.name
    }) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        drawImage(
            image = atlas,
            srcOffset = IntOffset((cell % 4) * 32, (cell / 4) * 32),
            srcSize = IntSize(32, 32),
            dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)),
            filterQuality = FilterQuality.High
        )
    }
}

private fun iconAtlasCell(rawName: String): Int {
    val name = rawName.lowercase()
    return when {
        listOf("home", "house").any(name::contains) -> 0
        listOf("school", "classroom", "class", "teach", "castforeducation", "board").any(name::contains) -> 1
        listOf("group", "people", "person", "student", "account", "badge", "family").any(name::contains) -> 2
        listOf("book", "menu", "autoStories", "library", "bookmark", "chapter").any(name::contains) -> 3
        listOf("calendar", "date", "event", "today", "schedule", "editcalendar").any(name::contains) -> 4
        listOf("tool", "grid", "add", "remove", "delete", "edit", "search", "close", "arrow", "refresh", "tune", "photo", "camera", "image", "folder", "file", "share", "copy", "send", "play", "stop", "route", "tree", "expand", "more", "palette", "spa").any(name::contains) -> 5
        listOf("assistant", "autoawesome", "lightbulb", "smart", "spark").any(name::contains) -> 6
        listOf("notification", "bell", "reminder", "alarm").any(name::contains) -> 7
        listOf("check", "fact", "task", "assignment", "done", "verified", "clipboard", "backup", "restore", "lock", "fingerprint", "shield", "key", "security").any(name::contains) -> 8
        listOf("dashboard", "progress", "chart", "analytics", "assessment", "report", "storage", "info", "wifi").any(name::contains) -> 9
        listOf("note", "memo", "history", "description", "text", "write", "message", "comment").any(name::contains) -> 10
        listOf("quiz", "question", "help", "quiz").any(name::contains) -> 11
        listOf("star", "trophy", "award", "emoji", "celebration", "sun").any(name::contains) -> 12
        listOf("setting", "config", "brightness", "phone", "cloud", "storage").any(name::contains) -> 13
        listOf("board", "chalk", "presentation", "cast", "lesson").any(name::contains) -> 14
        listOf("timer", "time", "clock", "watch", "hourglass").any(name::contains) -> 15
        else -> 5
    }
}
