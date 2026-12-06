package com.moalemyar

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.drawImage
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * Shows the original full-colour 3D icon artwork from the supplied reference.
 * The 40 artwork cells are selected by exact semantic icon names, not fuzzy
 * substring matching, so unrelated features cannot accidentally collide.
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

/**
 * Cell order follows the reference sheet, left-to-right and top-to-bottom.
 * Aliases share a cell only when they represent the same action or icon family.
 */
private fun iconCollectionCell(rawName: String): Int {
    val name = rawName.lowercase().replace("_", "").replace(" ", "")
    return when (name) {
        // Row 1: home, class, students, library, calendar, attendance,
        // assessment, achievement
        "home", "house" -> 0
        "groups", "group", "person", "accountcircle", "personadd", "personaddalt",
        "people", "family" -> 1
        "school", "badge", "castforeducation" -> 2
        "menubook", "book", "librarybooks", "autostories", "bookmark" -> 3
        "calendarmonth", "editcalendar", "schedule" -> 4
        "assignmentturnedin", "check", "checkcircle", "doneall", "verified" -> 5
        "assessment", "dashboard", "analytics", "leaderboard" -> 6
        "star", "emojievents", "trophy", "spa" -> 7

        // Row 2: tools, assistant, reminders, documents, notes, exam,
        // rewards, motivation
        "build", "construction", "handyman", "add", "addcircleoutline",
        "removecircleoutline", "close" -> 8
        "autoawesome", "lightbulb", "assistant", "smarttoy" -> 9
        "notificationsactive", "notifications", "notification", "alarm" -> 10
        "folderopen", "insertdrivefile", "save", "contentcopy" -> 11
        "editnote", "edit", "note", "description" -> 12
        "quiz", "grading", "exam", "test" -> 13
        "redeem", "cardgiftcard", "gift" -> 14
        "favorite", "loyalty" -> 15

        // Row 3: settings, security, biometrics, sync, search, delete,
        // edit, upload
        "settings", "tune", "brightness" -> 16
        "lock", "key", "security", "shield" -> 17
        "fingerprint" -> 18
        "refresh", "undo", "arrowback", "arrowforward", "expandmore", "wifioff" -> 19
        "search" -> 20
        "delete", "deleteoutline" -> 21
        "modeedit", "editpencil", "pencil" -> 22
        "cloudupload", "upload", "backup" -> 23

        // Row 4: download, share, messages, print, PDF, audio, video, gallery
        "restore", "download" -> 24
        "share", "iosshare" -> 25
        "send", "mail", "email", "message", "sms" -> 26
        "print", "printer" -> 27
        "pictureaspdf", "pdf" -> 28
        "mic", "microphone", "keyboardvoice", "record" -> 29
        "playarrow", "stopcircle", "videocamera", "video" -> 30
        "photocamera", "addaphoto", "photolibrary", "photo", "image" -> 31

        // Row 5: QR, location, timer, reports, tasks, projects, chat, support
        "qr", "qrcode" -> 32
        "location", "map", "place", "pin" -> 33
        "timercountdown", "timer", "scheduleclock", "access_time", "access_time_filled" -> 34
        "piechart", "donut", "report", "insertchart", "piechartoutline" -> 35
        "task", "clipboard", "assignment", "factcheck", "playlistaddcheck" -> 36
        "project", "workspaces", "folderstar" -> 37
        "chat", "forum", "comment", "sms", "message" -> 38
        "support", "headset", "headphones", "help", "contactsupport" -> 39

        // Explicit aliases for the app's current Material icon names.
        "calendar" -> 4
        "castforeducation" -> 2
        "cloudupload" -> 23
        "wifi_off" -> 19
        "spa" -> 7
        else -> 8
    }
}
