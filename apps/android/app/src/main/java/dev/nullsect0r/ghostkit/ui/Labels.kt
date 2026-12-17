package dev.nullsect0r.ghostkit.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LocalPolice
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.ui.graphics.vector.ImageVector
import dev.nullsect0r.ghostkit.core.Category

/** Category icons: a category is never told apart by colour alone (one accent, MASTER.md). */
fun Category.icon(): ImageVector = when (this) {
    Category.TRACKER -> Icons.Outlined.TrackChanges
    Category.POLICE -> Icons.Outlined.LocalPolice
    Category.DRONE -> Icons.Outlined.FlightTakeoff
    Category.CAMERA -> Icons.Outlined.Videocam
    Category.ALPR -> Icons.Outlined.PhotoCamera
    Category.AUDIO_SENSOR -> Icons.Outlined.GraphicEq
    Category.RADAR -> Icons.Outlined.Radar
    Category.OTHER -> Icons.Outlined.Devices
}

fun Category.label(): Int = dev.nullsect0r.ghostkit.service.Notifier.categoryName(this)
