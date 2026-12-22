package com.c2yz.gato

import android.content.Context
import com.c2yz.gato.cat.Genes
import com.c2yz.gato.cat.Nature
import com.c2yz.gato.cat.preset
import kotlin.random.Random

/** Everything the app remembers. Kept on the device only. */
data class Settings(
    val name: String = "",
    /** Its look and favourite move. */
    val genes: Genes = Genes(),
    /** Its personality sliders. */
    val nature: Nature = Nature(),
    val roam: Boolean = false,
    /** The purr is felt. */
    val purr: Boolean = true,
    /** The purr is heard. */
    val purrSound: Boolean = false,
    /** Now and then it says something encouraging. */
    val cheer: Boolean = false,
    val onboarded: Boolean = false,
    /** How high above the bottom of the screen the roaming cat walks, in dp. */
    val roamY: Int = 72,
    /** How big the roaming cat is, 1..10. */
    val roamSize: Int = 4,
) {
    /** One cell of the roaming cat in dp: from 1.5 (48 dp wide) to 6 (192 dp wide). */
    val roamCell get() = 1f + roamSize * 0.5f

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
            purrSound = p.getBoolean("purrSound", false),
            cheer = p.getBoolean("cheer", false),
            onboarded = p.getBoolean("onboarded", false),
            roamY = p.getInt("roamY", 72),
            roamSize = p.getInt("roamSize", 4).coerceIn(1, 10),
        )
        if (stored != null) return s
        // 1.0 kept one of three coats: it stays that cat. A new install starts from a random cat.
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
            .putBoolean("purrSound", s.purrSound)
            .putBoolean("cheer", s.cheer)
            .putBoolean("onboarded", s.onboarded)
            .putInt("roamY", s.roamY)
            .putInt("roamSize", s.roamSize)
            .apply()
    }
}
