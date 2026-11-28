package ge.renovatori.app.ui.theme

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Light / system / dark choice from the footer theme switch (iOS `ThemePreference`), in UI order. */
enum class ThemePreference(val storageValue: String, val title: String) {
    Light("light", "ღია"),
    System("system", "სისტემური"),
    Dark("dark", "მუქი");

    /** Whether the app draws dark, given the system's current setting. */
    fun isDark(systemDark: Boolean): Boolean = when (this) {
        Light -> false
        System -> systemDark
        Dark -> true
    }

    companion object {
        /** The stored choice; missing or unknown values fall back to following the system. */
        fun fromStorage(value: String?): ThemePreference = entries.firstOrNull { it.storageValue == value } ?: System
    }
}

/** Keeps the chosen theme across launches (SharedPreferences) and publishes it to the UI. */
object ThemeStore {
    private const val PREFS = "settings"
    private const val KEY = "theme"

    private var prefs: SharedPreferences? = null
    private val _preference = MutableStateFlow(ThemePreference.System)
    val preference: StateFlow<ThemePreference> = _preference.asStateFlow()

    /** Reads the stored choice; call once from `Application.onCreate`, before any screen draws. */
    fun init(context: Context) {
        val store = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = store
        _preference.value = ThemePreference.fromStorage(store.getString(KEY, null))
    }

    fun set(value: ThemePreference) {
        prefs?.edit()?.putString(KEY, value.storageValue)?.apply()
        _preference.value = value
    }
}
