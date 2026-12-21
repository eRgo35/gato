package com.c2yz.gato.cat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The approved frames are kept in cat-golden.json: a change to the sprite must be meant, and that file updated with it. */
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
    fun drawsTheApprovedFrames() {
        assertTrue(golden.size > 100)
        for ((key, want) in golden) {
            val (pose, genes, t) = key.split("/")
            val got = build(Pose.valueOf(pose.uppercase()), t.toInt(), resolve(Genes.decode(genes)))
                .joinToString(";") { "${it.x},${it.y},${it.w},${it.h},${css(it.color)}" }
            assertEquals(key, want, got)
        }
    }

    @Test
    fun toyDotCanBeLeftOut() {
        val withDot = build(Pose.PLAY, 0, resolve(Genes()))
        val without = build(Pose.PLAY, 0, resolve(Genes()), toyDot = false)
        assertEquals(withDot.size - 2, without.size)
    }

    @Test
    fun everythingStaysOnTheGrid() {
        for (k in Genes.KEYS) for (v in Genes.OPTIONS.getValue(k)) for (b in listOf("slim", "round")) for (pose in Pose.entries) for (t in 0 until 32) {
            val g = Genes().with("body", b).with(k, v)
            for (r in build(pose, t, resolve(g))) {
                assertTrue("$pose $g $t $r", r.x >= -1 && r.x + r.w <= GRID_W + 1 && r.y >= -1 && r.y + r.h <= GRID_H)
            }
        }
    }

    @Test
    fun genesRoundTripAndUnknownPartsFallBack() {
        for (p in PRESETS) assertEquals(p.genes, Genes.decode(p.genes.encode()))
        assertEquals(Genes(fur = "coal", pattern = "solid"), Genes.decode("coal.zebra"))
        assertEquals(Genes(fur = "ginger", pattern = "solid"), Genes.decode(""))
    }

    @Test
    fun everyPoseDrawsForEveryGene() {
        for (k in Genes.KEYS) for (v in Genes.OPTIONS.getValue(k)) for (pose in Pose.entries) for (t in 0 until 24) {
            assertTrue(build(pose, t, resolve(Genes().with(k, v))).isNotEmpty())
        }
    }
}
