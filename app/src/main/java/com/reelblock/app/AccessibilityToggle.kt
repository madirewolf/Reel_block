package com.reelblock.app

import android.content.ComponentName
import android.content.Context
import android.provider.Settings

/**
 * Switches this app's accessibility service on from outside the
 * Accessibility settings screen. It needs a one-time grant over ADB:
 *   adb shell pm grant com.reelblock.app android.permission.WRITE_SECURE_SETTINGS
 * Turning the service off needs no permission: it calls disableSelf().
 */
object AccessibilityToggle {
    private fun flat(context: Context): String =
        ComponentName(context, ReelBlockerService::class.java).flattenToString()

    private fun entries(context: Context): List<String> =
        (Settings.Secure.getString(
            context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: "").split(':').filter { it.isNotBlank() }

    fun isEnabled(context: Context): Boolean = flat(context) in entries(context)

    /** True if the service is on afterwards; false if the grant is missing. */
    fun enable(context: Context): Boolean {
        if (isEnabled(context)) return true
        return try {
            val list = entries(context) + flat(context)
            Settings.Secure.putString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                list.joinToString(":"),
            )
            Settings.Secure.putInt(context.contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
