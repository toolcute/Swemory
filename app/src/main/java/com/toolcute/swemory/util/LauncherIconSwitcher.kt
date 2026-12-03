package com.toolcute.swemory.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Switches the launcher entry between the dark and the white adaptive icon.
 * Both components are activity-alias entries so the actual screen stays the
 * same and the launcher sees exactly one icon at a time.
 */
object LauncherIconSwitcher {
    fun apply(context: Context, white: Boolean) {
        val packageName = context.packageName
        val dark = ComponentName(packageName, "$packageName.MainActivityDefault")
        val light = ComponentName(packageName, "$packageName.MainActivityWhite")
        val manager = context.packageManager
        val enable = if (white) light else dark
        val disable = if (white) dark else light
        runCatching {
            manager.setComponentEnabledSetting(
                enable,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
            manager.setComponentEnabledSetting(
                disable,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}
