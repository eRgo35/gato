package com.c2yz.gato

import android.content.Context
import com.c2yz.gato.cat.Coat

/** Everything the app remembers. Kept on the device only. */
data class Settings(
    val name: String = "",
    val coat: Coat = Coat.GINGER,
    val roam: Boolean = false,
    val purr: Boolean = true,
    val onboarded: Boolean = false,
    /** How high above the bottom of the screen the roaming cat walks, in dp. */
    val roamY: Int = 72,
) {
    fun displayName(fallback: String) = name.trim().ifEmpty { fallback }
}

object Prefs {
    private fun sp(ctx: Context) = ctx.getSharedPreferences("gato", Context.MODE_PRIVATE)

    fun load(ctx: Context): Settings = sp(ctx).run {
        Settings(
            name = getString("name", "") ?: "",
            coat = Coat.of(getString("coat", null)),
            roam = getBoolean("roam", false),
            purr = getBoolean("purr", true),
            onboarded = getBoolean("onboarded", false),
            roamY = getInt("roamY", 72),
        )
    }

    fun save(ctx: Context, s: Settings) {
        sp(ctx).edit()
            .putString("name", s.name)
            .putString("coat", s.coat.name)
            .putBoolean("roam", s.roam)
            .putBoolean("purr", s.purr)
            .putBoolean("onboarded", s.onboarded)
            .putInt("roamY", s.roamY)
            .apply()
    }
}
