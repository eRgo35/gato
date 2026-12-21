package com.c2yz.gato.cat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Kotlin sprite must draw exactly what the design canvas (Cat.dc.html) draws. */
class CatSpriteTest {
    private val golden: Map<String, String> by lazy {
        val text = javaClass.classLoader!!.getResource("cat-golden.json")!!.readText()
        Regex("\"([^\"]+)\":\"([^\"]*)\"").findAll(text).associate { it.groupValues[1] to it.groupValues[2] }
    }

    private fun css(c: Long): String {
        val a = (c ushr 24) and 0xFF
        val rgb = String.format("#%06x", c and 0xFFFFFF)
        return if (a == 0xFFL) rgb else rgb + String.format("%02x", a)
    }

    @Test
    fun matchesTheDesignFrameForFrame() {
        assertTrue(golden.size > 100)
        for ((key, want) in golden) {
            val (pose, coat, t) = key.split("/")
            val got = build(Pose.valueOf(pose.uppercase()), t.toInt(), Coat.of(coat))
                .joinToString(";") { "${it.x},${it.y},${it.w},${it.h},${css(it.color)}" }
            assertEquals(key, want, got)
        }
    }

    @Test
    fun toyDotCanBeLeftOut() {
        val withDot = build(Pose.PLAY, 0, Coat.GINGER)
        val without = build(Pose.PLAY, 0, Coat.GINGER, toyDot = false)
        assertEquals(withDot.size - 2, without.size)
    }

    @Test
    fun unknownCoatFallsBackToGinger() {
        assertEquals(Coat.GINGER, Coat.of("tabby"))
        assertEquals(Coat.COAL, Coat.of("coal"))
    }
}
