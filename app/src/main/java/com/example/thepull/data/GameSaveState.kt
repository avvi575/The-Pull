package com.example.thepull.data

import android.content.Context
import android.content.SharedPreferences

class GameSaveState(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("the_pull_save_state", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_COINS = "coins"
        private const val KEY_HIGH_SCORE = "high_score"
        private const val KEY_CURRENT_THEME = "current_theme"
        private const val KEY_TENSION_LEVEL = "tension_level"
        private const val KEY_GUIDE_LEVEL = "guide_level"
        private const val KEY_RELOAD_LEVEL = "reload_level"
        private const val KEY_MULTISHOT_LEVEL = "multishot_level"

        const val THEME_MEDIEVAL = "medieval"
        const val THEME_MODERN = "modern"
        const val THEME_FUTURISTIC = "futuristic"

        val THEMES = listOf(THEME_MEDIEVAL, THEME_MODERN, THEME_FUTURISTIC)
    }

    var coins: Int
        get() = prefs.getInt(KEY_COINS, 0)
        set(value) = prefs.edit().putInt(KEY_COINS, value).apply()

    var highScore: Int
        get() = prefs.getInt(KEY_HIGH_SCORE, 0)
        set(value) = prefs.edit().putInt(KEY_HIGH_SCORE, value).apply()

    var currentTheme: String
        get() = prefs.getString(KEY_CURRENT_THEME, THEME_MEDIEVAL) ?: THEME_MEDIEVAL
        set(value) = prefs.edit().putString(KEY_CURRENT_THEME, value).apply()

    var tensionLevel: Int
        get() = prefs.getInt(KEY_TENSION_LEVEL, 1)
        set(value) = prefs.edit().putInt(KEY_TENSION_LEVEL, value).apply()

    var guideLevel: Int
        get() = prefs.getInt(KEY_GUIDE_LEVEL, 1)
        set(value) = prefs.edit().putInt(KEY_GUIDE_LEVEL, value).apply()

    var reloadLevel: Int
        get() = prefs.getInt(KEY_RELOAD_LEVEL, 1)
        set(value) = prefs.edit().putInt(KEY_RELOAD_LEVEL, value).apply()

    var multishotLevel: Int
        get() = prefs.getInt(KEY_MULTISHOT_LEVEL, 1)
        set(value) = prefs.edit().putInt(KEY_MULTISHOT_LEVEL, value).apply()

    // Upgraded Game stats
    val tensionPower: Float
        get() = 12f + (tensionLevel - 1) * 3f  // Base launch speed increases with level

    val guideDotsCount: Int
        get() = 5 + (guideLevel - 1) * 8       // Number of prediction dots displayed

    val reloadDelayMs: Long
        get() = maxOf(400L, 2000L - (reloadLevel - 1) * 400L) // Faster reload speeds

    val projectileCount: Int
        get() = multishotLevel                  // Number of projectiles launched

    fun resetProgress() {
        prefs.edit().clear().apply()
    }
}
