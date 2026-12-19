package de.penne.folddock

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/** Dock contents and options; the service listens for changes and redraws. */
class DockPrefs(context: Context) {
    val sp: SharedPreferences = context.getSharedPreferences("dock", Context.MODE_PRIVATE)

    /** App keys "component@userSerial", top to bottom. */
    var apps: List<String>
        get() = sp.getString(APPS, "")!!.split("\n").filter { it.isNotEmpty() }
        set(v) = sp.edit { putString(APPS, v.joinToString("\n")) }

    var onlyHome: Boolean
        get() = sp.getBoolean(ONLY_HOME, true)
        set(v) = sp.edit { putBoolean(ONLY_HOME, v) }

    var onlyUnfolded: Boolean
        get() = sp.getBoolean(ONLY_UNFOLDED, true)
        set(v) = sp.edit { putBoolean(ONLY_UNFOLDED, v) }

    /** Icon size in dp. */
    var iconDp: Int
        get() = sp.getInt(ICON, 44)
        set(v) = sp.edit { putInt(ICON, v) }

    /** Vertical position of the dock's center, 0 = top, 100 = bottom. */
    var position: Int
        get() = sp.getInt(POSITION, 50)
        set(v) = sp.edit { putInt(POSITION, v.coerceIn(0, 100)) }

    companion object {
        const val MAX_APPS = 8
        const val APPS = "apps"
        private const val ONLY_HOME = "onlyHome"
        private const val ONLY_UNFOLDED = "onlyUnfolded"
        private const val ICON = "iconDp"
        private const val POSITION = "position"
    }
}
