package com.moalemyar

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
 * Displays the matching full-colour 3D illustration from the supplied app icon
 * reference. The 8x5 collection contains 40 distinct symbols; tint is ignored
 * so the original glossy colours, highlights and shadows remain intact.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun TeacherIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified
) {
    val collection = remember { ImageBitmap.imageResource(R.drawable.teacher_icon_collection) }
    val cell = iconCollectionCell(imageVector.name)
    Canvas(modifier.semantics {
        this.contentDescription = contentDescription ?: imageVector.name
    }) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        drawImage(
            image = collection,
            srcOffset = IntOffset((cell % 8) * 64, (cell / 8) * 59),
            srcSize = IntSize(64, 59),
            dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)),
            filterQuality = FilterQuality.High
        )
    }
}

private fun iconCollectionCell(rawName: String): Int {
    val name = rawName.lowercase().replace("_", "")
    return when {
        listOf("home", "house").any(name::contains) -> 0
        listOf("group", "people", "person", "student", "account", "badge", "family", "classroom", "class", "personadd").any(name::contains) -> 1
        listOf("school", "graduation", "cap").any(name::contains) -> 2
        listOf("book", "menu", "library", "autostories", "bookmark", "chapter").any(name::contains) -> 3
        listOf("calendar", "date", "event", "today", "schedule", "editcalendar").any(name::contains) -> 4
        listOf("castforeducation", "teachingboard", "chalk", "presentation", "lesson", "teach").any(name::contains) -> 2
        listOf("attendance", "checklist", "factcheck", "playlistaddcheck").any(name::contains) -> 5
        listOf("assessment", "barchart", "analytics", "trendingup", "equalizer", "leaderboard").any(name::contains) -> 6
        listOf("trophy", "emojievents", "award", "militarytech").any(name::contains) -> 7
        listOf("build", "construction", "handyman", "toolbox", "hardware").any(name::contains) -> 8
        listOf("assistant", "smarttoy", "robot", "autoawesome", "lightbulb").any(name::contains) -> 9
        listOf("notification", "bell", "reminder", "alarm").any(name::contains) -> 10
        listOf("folder", "folderopen", "foldercopy", "directory").any(name::contains) -> 11
        listOf("note", "memo", "history", "description", "text", "write", "editnote", "draw").any(name::contains) -> 12
        listOf("quiz", "grading", "exam", "test", "schoolgrade").any(name::contains) -> 13
        listOf("gift", "redeem", "cardgiftcard").any(name::contains) -> 14
        listOf("star", "favorite", "loyalty", "motivation", "spa").any(name::contains) -> 15
        listOf("setting", "config", "tune", "brightness", "phone", "storage", "mode", "gesture").any(name::contains) -> 16
        listOf("security", "shield", "lock", "key", "verifieduser").any(name::contains) -> 17
        listOf("fingerprint", "biometric").any(name::contains) -> 18
        listOf("sync", "refresh", "autorenew", "cloudsync", "syncalt", "arrow", "expand", "undo", "wifioff").any(name::contains) -> 19
        listOf("search", "find").any(name::contains) -> 20
        listOf("delete", "trash", "remove", "deleteforever", "close").any(name::contains) -> 21
        listOf("edit", "pencil", "modeedit").any(name::contains) -> 22
        listOf("upload", "cloudupload", "backup").any(name::contains) -> 23
        listOf("download", "restore").any(name::contains) -> 24
        listOf("share", "iosshare", "contentcopy").any(name::contains) -> 25
        listOf("email", "mail", "envelope", "markunread", "send").any(name::contains) -> 26
        listOf("print", "printer").any(name::contains) -> 27
        listOf("pdf", "pictureaspdf", "pictureaspdf").any(name::contains) -> 28
        listOf("mic", "voice", "record", "keyboardvoice").any(name::contains) -> 29
        listOf("video", "movie", "play", "stop", "videocamera").any(name::contains) -> 30
        listOf("gallery", "photo", "image", "collections").any(name::contains) -> 31
        listOf("qr", "qrcode").any(name::contains) -> 32
        listOf("location", "map", "place", "pin", "navigation").any(name::contains) -> 33
        listOf("timer", "time", "clock", "watch", "hourglass").any(name::contains) -> 34
        listOf("piechart", "donut", "report", "insertchart", "pie").any(name::contains) -> 35
        listOf("task", "clipboard", "assignment", "check", "done", "fact", "verified").any(name::contains) -> 36
        listOf("project", "workspaces", "folderstar", "save").any(name::contains) -> 37
        listOf("chat", "forum", "comment", "sms", "message").any(name::contains) -> 38
        listOf("support", "headset", "headphones", "help", "contactsupport").any(name::contains) -> 39
        listOf("addcircle", "addaphto").any(name::contains) -> 1
        listOf("add").any(name::contains) -> 8
        listOf("cloud").any(name::contains) -> 23
        else -> 8
    }
}
