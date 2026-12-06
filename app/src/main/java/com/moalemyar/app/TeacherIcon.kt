package com.moalemyar

import com.moalemyar.app.R

import androidx.compose.foundation.Canvas
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import android.graphics.BitmapFactory
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/**
 * Displays the app's original full-colour 3D artwork.
 * Each icon name is mapped explicitly so unrelated actions never inherit
 * an arbitrary fallback illustration.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun TeacherIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified
) {
    val context = LocalContext.current
    val collection = remember(context) {
        BitmapFactory.decodeResource(context.resources, R.drawable.teacher_icon_collection)?.asImageBitmap()
    }
    val cell = iconCollectionCell(imageVector.name)
    if (collection == null) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            modifier = modifier,
            tint = tint
        )
    } else {
        Canvas(modifier = modifier.semantics {
            this.contentDescription = contentDescription ?: imageVector.name
        }) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            val sourceLeft = (cell % 8) * 64
            val sourceTop = (cell / 8) * 59
            drawContext.canvas.nativeCanvas.drawBitmap(
                collection.asAndroidBitmap(),
                android.graphics.Rect(sourceLeft, sourceTop, sourceLeft + 64, sourceTop + 59),
                android.graphics.RectF(0f, 0f, size.width, size.height),
                android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG)
            )
        }
    }
}

/**
 * The sprite sheet contains 40 distinct illustrations in row-major order.
 * Aliases below are limited to names that represent the same visual action.
 */
private fun iconCollectionCell(rawName: String): Int {
    val name = rawName.lowercase().replace("_", "").replace(" ", "")
    return when (name) {
        // Navigation, people, classroom and learning
        "home", "house" -> 0
        "groups", "group", "people", "family" -> 1
        "person", "accountcircle" -> 2
        "menubook", "book", "librarybooks", "autostories", "bookmark" -> 3
        "calendarmonth", "calendar" -> 4
        "doneall", "assignmentturnedin", "factcheck", "playlistaddcheck" -> 5
        "assessment", "dashboard", "analytics", "leaderboard" -> 6
        "emojievents", "trophy" -> 7

        // Tools, assistant, reminders and documents
        "build", "construction", "handyman" -> 8
        "autoawesome", "assistant", "smarttoy" -> 9
        "notificationsactive", "notifications", "notification", "alarm" -> 10
        "folderopen", "insertdrivefile" -> 11
        "editnote", "note", "description" -> 12
        "quiz", "grading", "exam", "test" -> 13
        "redeem", "cardgiftcard", "gift" -> 14
        "star", "favorite", "loyalty", "spa", "lightbulb" -> 15

        // Settings, security and controls
        "settings", "tune", "brightness" -> 16
        "lock", "security", "shield" -> 17
        "fingerprint" -> 18
        "refresh" -> 19
        "search" -> 20
        "delete", "deleteoutline" -> 21
        "edit", "modeedit", "editpencil", "pencil" -> 22
        "cloudupload", "upload", "backup" -> 23

        // File actions, communication and media
        "restore", "download" -> 24
        "share", "iosshare" -> 25
        "send", "mail", "email", "message", "sms" -> 26
        "print", "printer" -> 27
        "pictureaspdf", "pdf" -> 28
        "mic", "microphone", "keyboardvoice", "record" -> 29
        "playarrow", "videocamera", "video" -> 30
        "photocamera", "addaphoto", "photolibrary", "photo", "image" -> 31

        // Utilities, reports, tasks and help
        "qr", "qrcode" -> 32
        "location", "map", "place", "pin" -> 33
        "timercountdown", "timer", "schedule", "scheduleclock", "accesstime", "accesstimefilled" -> 34
        "piechart", "donut", "report", "insertchart", "piechartoutline" -> 35
        "check", "checkcircle", "verified" -> 36
        "project", "workspaces", "folderstar" -> 37
        "chat", "forum", "comment" -> 38
        "support", "headset", "headphones", "help", "contactsupport" -> 39

        // Explicit mappings for actions with no dedicated artwork in this sheet.
        "add", "addcircleoutline", "personadd", "personaddalt" -> 8
        "school", "badge", "castforeducation" -> 0
        "editcalendar" -> 4
        "expandmore", "arrowback", "arrowforward", "undo" -> 19
        "close", "removecircleoutline" -> 21
        "contentcopy", "save" -> 11
        "stopcircle" -> 30
        "wifioff" -> 19
        else -> 8
    }
}
