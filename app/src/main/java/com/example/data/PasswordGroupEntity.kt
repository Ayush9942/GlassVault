package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "password_groups")
data class PasswordGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val iconKey: String = GroupIconOption.FOLDER.key,
    val colorHex: Long = 0xFF5B8FD9L,
    val createdAt: Long = System.currentTimeMillis()
)

data class PasswordGroup(
    val id: Long = 0L,
    val name: String,
    val icon: GroupIconOption = GroupIconOption.FOLDER,
    val colorHex: Long = 0xFF5B8FD9L,
    val createdAt: Long = System.currentTimeMillis()
) {
    val accentColor: Color get() = Color(colorHex)
}

enum class GroupIconOption(val key: String, val label: String, val icon: ImageVector) {
    FOLDER("FOLDER", "Folder", Icons.Rounded.Folder),
    WORK("WORK", "Work", Icons.Rounded.Work),
    HOME("HOME", "Personal", Icons.Rounded.Home),
    SOCIAL("SOCIAL", "Social", Icons.Rounded.Public),
    FINANCE("FINANCE", "Finance", Icons.Rounded.AccountBalance),
    DEVICES("DEVICES", "Devices", Icons.Rounded.Devices),
    SCHOOL("SCHOOL", "Study", Icons.Rounded.School),
    IDENTITY("IDENTITY", "Accounts", Icons.Rounded.Badge),
    SECURITY("SECURITY", "Secure", Icons.Rounded.Shield),
    STAR("STAR", "Important", Icons.Rounded.Star);

    companion object {
        fun fromKey(key: String?): GroupIconOption =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: FOLDER
    }
}

object GroupColorPalette {
    val options: List<Long> = listOf(
        0xFF5B8FD9L, // Calm Blue
        0xFF4FA886L, // Sage Green
        0xFF8389C7L, // Soft Indigo
        0xFFC99846L, // Warm Amber
        0xFFB57A96L, // Muted Rose
        0xFF58A6B0L, // Calm Teal
        0xFFD47A6AL, // Soft Coral
        0xFF7B8798L  // Neutral Slate
    )
}
