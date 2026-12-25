package com.vaultgram.app.data.local

import android.content.Context

class VaultPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("vaultgram_prefs", Context.MODE_PRIVATE)

    fun getDefaultGroupEmoji(): String {
        return prefs.getString(KEY_DEFAULT_EMOJI, "✉️") ?: "✉️"
    }

    fun getDefaultGroupColor(): Long {
        return prefs.getLong(KEY_DEFAULT_COLOR, 0xFFC86B3CL)
    }

    fun setDefaultGroupIcon(emoji: String, colorHex: Long) {
        prefs.edit()
            .putString(KEY_DEFAULT_EMOJI, emoji.ifBlank { "✉️" })
            .putLong(KEY_DEFAULT_COLOR, colorHex)
            .apply()
    }

    fun isWarmTheme(): Boolean {
        return prefs.getBoolean(KEY_IS_WARM_THEME, true)
    }

    fun setWarmTheme(isWarm: Boolean) {
        prefs.edit()
            .putBoolean(KEY_IS_WARM_THEME, isWarm)
            .apply()
    }

    companion object {
        private const val KEY_DEFAULT_EMOJI = "default_group_emoji"
        private const val KEY_DEFAULT_COLOR = "default_group_color"
        private const val KEY_IS_WARM_THEME = "is_warm_theme"
    }
}
