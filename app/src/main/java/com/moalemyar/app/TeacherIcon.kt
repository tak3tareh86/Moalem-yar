package com.moalemyar.app

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.drawImage
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * Every app icon is rendered from the unified original 3D icon atlas.
 * Unknown/future Material glyphs deliberately use the 3D toolbox illustration,
 * never the former flat-glyph fallback.
 */
@Composable
fun TeacherIcon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified
) {
    val assetIndex = when (imageVector.name) {
        // Navigation and classroom destinations
        "Home" -> 0
        "School", "CastForEducation", "Spa", "WbSunny", "LightMode", "DarkMode", "SettingsBrightness" -> 1
        "Groups", "Person", "PersonAdd", "PersonAddAlt", "AccountCircle", "Badge" -> 2
        "MenuBook", "AutoStories", "Book" -> 3
        "CalendarMonth", "EditCalendar" -> 4
        "GridView", "Build", "Palette", "Storage", "PhoneAndroid" -> 5
        "AutoAwesome" -> 6
        "NotificationsActive", "Schedule", "Alarm", "AddAlarm", "AccessTime" -> 7

        // Teaching, assessment, records, and achievements
        "FactCheck", "Assignment", "AssignmentTurnedIn", "CheckCircle", "Verified", "DoneAll", "Check" -> 8
        "Assessment", "Star", "TaskAlt", "Calculate", "WifiOff" -> 9
        "EditNote", "Save", "Edit", "Create", "Note", "InsertDriveFile" -> 10
        "Quiz", "Help", "Info" -> 11
        "EmojiEvents", "Trophy" -> 12
        "Settings", "Tune" -> 13
        "TeachingStudio", "Route", "AccountTree", "History" -> 14
        "Timer", "PlayArrow", "StopCircle" -> 15

        // Actions and utilities: every known glyph is explicitly registered.
        "Add", "AddCircle", "AddCircleOutline", "Remove", "RemoveCircle", "RemoveCircleOutline" -> 2
        "Delete", "DeleteOutline" -> 5
        "Undo", "Refresh", "ArrowForward", "ExpandMore", "Close" -> 5
        "Search" -> 5
        "ContentCopy", "Share", "Send", "CloudUpload", "CloudOff", "Backup", "Restore" -> 5
        "FolderOpen", "Key", "Lock", "Shield", "Gesture", "Fingerprint" -> 5
        "PictureAsPdf", "PhotoLibrary", "PhotoCamera", "AddAPhoto" -> 5

        // Unknown glyphs are a programming error, never a generic/default icon.
        else -> error("Missing dedicated 3D TeacherIcon registration for: ${imageVector.name}")
    }

    // Keep the legacy tint parameter for call-site compatibility; original artwork
    // owns its colors so all destinations retain one coherent 3D visual language.
    @Suppress("UNUSED_VARIABLE")
    val ignoredTint = tint
    val atlas: ImageBitmap = ImageBitmap.imageResource(R.drawable.teacher_icon_atlas)
    Canvas(
        modifier = modifier.semantics {
            this.contentDescription = contentDescription ?: imageVector.name
        }
    ) {
        val cell = 32
        val column = assetIndex % 4
        val row = assetIndex / 4
        drawImage(
            image = atlas,
            srcOffset = IntOffset(column * cell, row * cell),
            srcSize = IntSize(cell, cell),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
            alpha = 1f
        )
    }
}
