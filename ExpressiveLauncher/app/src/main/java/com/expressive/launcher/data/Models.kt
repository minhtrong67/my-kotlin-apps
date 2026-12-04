package com.expressive.launcher.data

import android.content.ComponentName
import android.content.pm.LauncherActivityInfo
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import com.expressive.launcher.icons.IconShape

@Immutable
class AppEntry(
    val key: String,
    val label: String,
    val packageName: String,
    val component: ComponentName,
    val user: UserHandle,
    val info: LauncherActivityInfo,
) {
    override fun equals(other: Any?) = other is AppEntry && other.key == key && other.label == label
    override fun hashCode() = key.hashCode()
}

data class LauncherSettings(
    val themedIcons: Boolean = true,
    val shape: IconShape = IconShape.Cookie,
    val columns: Int = 4,
)
