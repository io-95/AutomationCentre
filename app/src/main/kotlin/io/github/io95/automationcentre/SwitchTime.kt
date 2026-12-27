package io.github.io95.automationcentre

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

// shortcut: one fixed switch time for the prototype, replaced by real sun times in issue #12
private const val KEY_SWITCH_AT = "switchAt"
const val NO_SWITCH = Long.MAX_VALUE

/** Device-protected, so the wallpaper can read it after a restart before the first unlock. */
private fun prefs(context: Context): SharedPreferences =
    context.createDeviceProtectedStorageContext().getSharedPreferences("prototype", Context.MODE_PRIVATE)

fun readSwitchAt(context: Context): Long = prefs(context).getLong(KEY_SWITCH_AT, NO_SWITCH)

fun writeSwitchAt(context: Context, switchAt: Long) =
    prefs(context).edit { putLong(KEY_SWITCH_AT, switchAt) }

fun isDark(now: Long, switchAt: Long): Boolean = now >= switchAt
