package com.c2yz.gato

import android.content.Context
import com.c2yz.gato.cat.Genes
import com.c2yz.gato.cat.Nature
import com.c2yz.gato.cat.preset
import kotlin.random.Random

/** Everything the app remembers. Kept on the device only. */
data class Settings(
    val name: String = "",
    /** Her look and favourite move. */
    val genes: Genes = Genes(),
    /** Her personality sliders. */
    val nature: Nature = Nature(),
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

    fun load(ctx: Context): Settings {
        val p = sp(ctx)
        val stored = p.getString("genes", null)
        val s = Settings(
            name = p.getString("name", "") ?: "",
            genes = stored?.let { Genes.decode(it) } ?: Genes(),
            nature = Nature.decode(p.getString("nature", null)) ?: Nature(),
            roam = p.getBoolean("roam", false),
            purr = p.getBoolean("purr", true),
            onboarded = p.getBoolean("onboarded", false),
            roamY = p.getInt("roamY", 72),
        )
        if (stored != null) return s
        // 1.0 kept one of three coats: she stays that cat. A new install starts from a random cat.
        val old = preset(p.getString("coat", null)?.lowercase())
        val first = if (old != null) s.copy(genes = old.genes, nature = old.nature)
        else s.copy(genes = Genes.random(Random.Default), nature = Nature.random(Random.Default))
        save(ctx, first)
        return first
    }

    fun save(ctx: Context, s: Settings) {
        sp(ctx).edit()
            .putString("name", s.name)
            .putString("genes", s.genes.encode())
            .putString("nature", s.nature.encode())
            .remove("coat")
            .putBoolean("roam", s.roam)
            .putBoolean("purr", s.purr)
            .putBoolean("onboarded", s.onboarded)
            .putInt("roamY", s.roamY)
            .apply()
    }
}
