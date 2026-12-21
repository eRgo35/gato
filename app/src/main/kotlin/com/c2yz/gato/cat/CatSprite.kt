package com.c2yz.gato.cat

import kotlin.math.max

// The cat lives on a 32 x 28 grid. Every pose is a function of the tick t (one tick = 125 ms, 8 fps).
// Ported from the design canvas (Cat.dc.html); keep the two in step.

const val GRID_W = 32
const val GRID_H = 28
const val TICK_MS = 125L

enum class Pose { IDLE, WALK, PET, EAT, PLAY, SLEEP, SURPRISE, DRAG }

/** One filled cell run on the grid. Colour is 0xAARRGGBB. */
data class Px(val x: Int, val y: Int, val w: Int, val h: Int, val color: Long)

const val INK = 0xFF1B1B1BL
private const val WHITE = 0xFFFFFFFFL

enum class Coat(
    val fur: Long, val ear: Long, val stripe: Long?, val tip: Long,
    val eye: Long, val mouth: Long, val inner: Long, val blush: Long, val nose: Long,
) {
    GINGER(0xFFF2913D, 0xFFF2913D, 0xFFC8621F, 0xFFC8621F, INK, INK, 0xFFFFB3C6, 0xFFFF6F91, 0xFFFF6F91),
    SNOW(0xFFFFFFFF, 0xFF2B2B33, null, 0xFF2B2B33, INK, INK, 0xFFFFB3C6, 0xFFFF9FC0, 0xFFFF7F9E),
    COAL(0xFF41414F, 0xFF41414F, 0xFF30303C, 0xFF30303C, 0xFFFFD23F, 0xFFC9C9D6, 0xFFFF9FC0, 0xFFFF7FA6, 0xFFFF9FC0);

    companion object {
        fun of(name: String?): Coat = entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: GINGER
    }
}

private val TAILS: Map<String, List<IntArray>> = mapOf(
    "wag0" to listOf(intArrayOf(24, 21, 3, 2), intArrayOf(26, 17, 2, 4), intArrayOf(27, 15, 2, 2)),
    "wag1" to listOf(intArrayOf(24, 21, 3, 2), intArrayOf(26, 17, 2, 4), intArrayOf(25, 15, 2, 2)),
    "wag2" to listOf(intArrayOf(24, 21, 3, 2), intArrayOf(26, 17, 2, 4), intArrayOf(28, 16, 2, 2)),
    "walkA" to listOf(intArrayOf(5, 21, 3, 2), intArrayOf(4, 18, 2, 3), intArrayOf(3, 16, 2, 2)),
    "walkB" to listOf(intArrayOf(5, 21, 3, 2), intArrayOf(4, 18, 2, 3), intArrayOf(2, 17, 2, 2)),
    "up" to listOf(intArrayOf(24, 19, 2, 2), intArrayOf(25, 14, 2, 5), intArrayOf(25, 12, 2, 2)),
    "upB" to listOf(intArrayOf(24, 19, 2, 2), intArrayOf(25, 14, 2, 5), intArrayOf(26, 12, 2, 2)),
    "hang" to listOf(intArrayOf(24, 20, 2, 2), intArrayOf(25, 22, 2, 3), intArrayOf(25, 25, 2, 2)),
    "wrap" to listOf(intArrayOf(24, 23, 4, 2), intArrayOf(27, 21, 2, 2)),
)
private val HEART = listOf("XX.XX", "XXXXX", ".XXX.", "..X..")
private val ZED = listOf("XXXX", "..X.", ".X..", "XXXX")

private fun runs(rows: List<String>, x0: Int, y0: Int): List<IntArray> {
    val out = mutableListOf<IntArray>()
    rows.forEachIndexed { y, row ->
        var x = 0
        while (x < row.length) {
            if (row[x] != 'X') { x++; continue }
            var e = x
            while (e < row.length && row[e] == 'X') e++
            out += intArrayOf(x0 + x, y0 + y, e - x, 1)
            x = e
        }
    }
    return out
}

enum class Eyes { OPEN, BLINK, HAPPY, CLOSED, WIDE }
enum class Mouth { W, OPEN, O }
enum class Shadow { FULL, SMALL, WIDE, NONE }

sealed interface Extra {
    data class Heart(val x: Int, val y: Int) : Extra
    data class Zed(val x: Int, val y: Int) : Extra
    data class Bang(val x: Int, val y: Int) : Extra
    data class Finger(val x: Int) : Extra
    data class Crumb(val x: Int, val y: Int) : Extra
    data class Dot(val x: Int, val y: Int) : Extra
    data object Bowl : Extra
}

data class Spec(
    var dx: Int = 0, var dy: Int = 0, var sq: Int = 0,
    var legs: IntArray = intArrayOf(2, 2, 2, 2),
    var eyes: Eyes = Eyes.OPEN, var look: Int = 0, var mouth: Mouth = Mouth.W,
    var tail: String = "wag0", var blush: Int = 1, var shadow: Shadow = Shadow.FULL,
    val extras: MutableList<Extra> = mutableListOf(),
)

fun spec(pose: Pose, t: Int): Spec {
    val s = Spec()
    when (pose) {
        Pose.WALK -> {
            val f = t % 4
            s.look = 1; s.tail = if (f < 2) "walkA" else "walkB"
            if (f == 0) s.legs = intArrayOf(1, 2, 1, 2)
            if (f == 2) s.legs = intArrayOf(2, 1, 2, 1)
            if (f == 1 || f == 3) { s.dy = -1; s.legs = intArrayOf(3, 3, 3, 3) }
        }
        Pose.PET -> {
            s.eyes = Eyes.HAPPY; s.blush = 2
            s.sq = (t / 2) % 2
            s.tail = listOf("wag1", "wag0", "wag2", "wag0")[(t / 3) % 4]
            val a = t % 12; val b = (t + 6) % 12
            s.extras += Extra.Heart(2 + if (a > 5) 1 else 0, 14 - a)
            s.extras += Extra.Heart(26 - if (b > 5) 1 else 0, 11 - b)
        }
        Pose.EAT -> {
            s.dy = 1; s.legs = intArrayOf(1, 1, 1, 1); s.eyes = Eyes.BLINK
            s.mouth = if ((t / 2) % 2 == 1) Mouth.OPEN else Mouth.W
            s.tail = listOf("wag0", "wag1", "wag0", "wag2")[(t / 4) % 4]
            s.extras += Extra.Bowl
            if (s.mouth == Mouth.OPEN) {
                s.extras += Extra.Crumb(11 + t % 3, 20 - t % 2)
                s.extras += Extra.Crumb(21 - t % 3, 19)
            }
        }
        Pose.PLAY -> {
            val f = t % 16
            when {
                f < 6 -> {
                    s.sq = 2; s.eyes = Eyes.WIDE; s.tail = if (f % 2 == 1) "up" else "upB"
                    s.dx = if (f >= 2) (if (f % 2 == 1) 1 else -1) else 0
                    s.extras += Extra.Dot(20 + f % 3, 3 + f % 2)
                }
                f < 9 -> {
                    s.dy = intArrayOf(-4, -6, -4)[f - 6]; s.sq = -1; s.legs = intArrayOf(3, 3, 3, 3)
                    s.eyes = Eyes.WIDE; s.tail = "wag2"; s.shadow = Shadow.SMALL
                    if (f < 8) s.extras += Extra.Dot(18, 3)
                }
                f == 9 -> { s.sq = 2; s.dy = 1; s.legs = intArrayOf(1, 1, 1, 1); s.eyes = Eyes.HAPPY }
                f < 13 -> { s.eyes = Eyes.HAPPY; s.mouth = Mouth.OPEN }
            }
        }
        Pose.SLEEP -> {
            s.legs = intArrayOf(0, 0, 0, 0); s.dy = 2; s.sq = 3 - (t / 12) % 2
            s.eyes = Eyes.CLOSED; s.tail = "wrap"; s.shadow = Shadow.WIDE
            val a = t % 32; val b = (t + 16) % 32
            if (a < 20) s.extras += Extra.Zed(24 + a / 7, 13 - a / 2)
            if (b < 20) s.extras += Extra.Zed(24 + b / 7, 13 - b / 2)
        }
        Pose.SURPRISE -> {
            val f = t % 12
            s.eyes = Eyes.WIDE; s.mouth = Mouth.O
            when {
                f < 2 -> { s.dy = -3; s.sq = -1; s.legs = intArrayOf(3, 3, 3, 3); s.shadow = Shadow.SMALL }
                f == 2 -> { s.dy = -1; s.legs = intArrayOf(2, 3, 2, 3) }
                f == 3 -> s.sq = 1
            }
            if (f < 8) s.extras += Extra.Bang(27, 4)
        }
        Pose.DRAG -> {
            s.sq = -1; s.dy = -3; s.legs = intArrayOf(4, 3, 3, 4); s.eyes = Eyes.WIDE; s.mouth = Mouth.O
            s.tail = "hang"; s.shadow = Shadow.NONE
            s.dx = intArrayOf(0, 1, 0, -1)[(t / 3) % 4]
            s.extras += Extra.Finger(14 + s.dx)
        }
        Pose.IDLE -> {
            s.sq = (t / 8) % 2
            s.tail = listOf("wag0", "wag1", "wag0", "wag2")[(t / 3) % 4]
            val c = t % 40
            if (c == 36 || c == 37) s.eyes = Eyes.BLINK
            val g = t % 96
            if (g in 60 until 76) s.look = 1 else if (g in 76 until 84) s.look = -1
        }
    }
    return s
}

/**
 * The cat's cells for one frame, in paint order: shadow, outlines, fills, face, extras.
 * [toyDot] = false leaves out the laser dot of the PLAY pose, for screens that draw their own.
 */
fun build(pose: Pose, t: Int, coat: Coat, toyDot: Boolean = true): List<Px> {
    val tick = max(0, t)
    val c = coat
    val s = spec(pose, tick)
    val under = mutableListOf<Px>()
    val solid = mutableListOf<Px>()
    val top = mutableListOf<Px>()
    // Groups drawn last, each with its own outline unless bare.
    val over = mutableListOf<Triple<Long, List<IntArray>, Boolean>>()
    val sq = s.sq
    val l = s.look

    when (s.shadow) {
        Shadow.FULL -> under += Px(10, 26, 12, 1, 0x29000000)
        Shadow.SMALL -> under += Px(13, 26, 6, 1, 0x29000000)
        Shadow.WIDE -> under += Px(8, 26, 18, 1, 0x29000000)
        Shadow.NONE -> {}
    }
    val tail = TAILS.getValue(s.tail)
    tail.forEachIndexed { i, r ->
        solid += Px(r[0] + s.dx, r[1] + s.dy, r[2], r[3], if (i == tail.size - 1) c.tip else c.fur)
    }
    intArrayOf(9, 12, 18, 21).forEachIndexed { i, lx ->
        if (s.legs[i] > 0) solid += Px(lx + s.dx, 24 + s.dy, 2, s.legs[i], c.fur)
    }
    solid += Px(8 + s.dx, 12 + sq + s.dy, 16, 12 - sq, c.fur)
    for ((x, y, w) in listOf(Triple(9, 9, 2), Triple(9, 10, 3), Triple(9, 11, 4))) {
        solid += Px(x + s.dx, y + sq + s.dy, w, 1, c.ear)
    }
    for ((x, y, w) in listOf(Triple(21, 9, 2), Triple(20, 10, 3), Triple(19, 11, 4))) {
        solid += Px(x + s.dx, y + sq + s.dy, w, 1, c.fur)
    }
    fun t(x: Int, y: Int, w: Int, h: Int, col: Long) { top += Px(x + s.dx, y + s.dy, w, h, col) }

    t(10, 10 + sq, 1, 2, c.inner); t(21, 10 + sq, 1, 2, c.inner)
    c.stripe?.let {
        t(13 + l, 12 + sq, 1, 2, it); t(15 + l, 12 + sq, 2, 1, it); t(18 + l, 12 + sq, 1, 2, it)
    }
    for (ex in intArrayOf(11, 19)) {
        val x = ex + l
        when (s.eyes) {
            Eyes.OPEN -> { t(x, 16, 2, 3, c.eye); t(x, 16, 1, 1, WHITE) }
            Eyes.BLINK -> t(x, 18, 2, 1, c.eye)
            Eyes.HAPPY -> { t(x - 1, 17, 1, 1, c.eye); t(x, 16, 2, 1, c.eye); t(x + 2, 17, 1, 1, c.eye) }
            Eyes.CLOSED -> { t(x - 1, 17, 1, 1, c.eye); t(x, 18, 2, 1, c.eye); t(x + 2, 17, 1, 1, c.eye) }
            Eyes.WIDE -> { t(x, 15, 2, 4, c.eye); t(x, 15, 1, 2, WHITE) }
        }
    }
    val bw = if (s.blush == 2) 3 else 2
    t(10 - bw + l + 1, 19, bw, 1, c.blush); t(21 + l, 19, bw, 1, c.blush)
    t(15 + l, 19, 2, 1, c.nose)
    when (s.mouth) {
        Mouth.W -> {
            t(13 + l, 20, 1, 1, c.mouth); t(14 + l, 21, 1, 1, c.mouth); t(15 + l, 20, 2, 1, c.mouth)
            t(17 + l, 21, 1, 1, c.mouth); t(18 + l, 20, 1, 1, c.mouth)
        }
        Mouth.OPEN -> { t(14 + l, 20, 4, 2, c.mouth); t(15 + l, 21, 2, 1, 0xFFFF6F91) }
        Mouth.O -> t(15 + l, 20, 2, 2, c.mouth)
    }

    for (e in s.extras) when (e) {
        is Extra.Heart -> over += Triple(0xFFFF5C8A, runs(HEART, e.x, e.y), false)
        is Extra.Zed -> over += Triple(WHITE, runs(ZED, e.x, e.y), false)
        is Extra.Bang -> { top += Px(e.x, e.y, 2, 4, INK); top += Px(e.x, e.y + 5, 2, 2, INK) }
        is Extra.Finger -> over += Triple(0xFFFFD7B5, listOf(intArrayOf(e.x, 0, 4, 9), intArrayOf(e.x + 1, 9, 2, 1)), false)
        is Extra.Crumb -> top += Px(e.x, e.y, 1, 1, 0xFFA0522D)
        is Extra.Dot -> if (toyDot) {
            under += Px(e.x - 1, e.y - 1, 4, 4, 0x55FF2D2D)
            under += Px(e.x, e.y, 2, 2, 0xFFFF2D2D)
        }
        Extra.Bowl -> {
            over += Triple(0xFF5BC0EB, listOf(intArrayOf(8, 22, 16, 1), intArrayOf(9, 23, 14, 3)), false)
            over += Triple(0xFFA0522D, listOf(intArrayOf(11, 21, 2, 1), intArrayOf(15, 21, 2, 1), intArrayOf(19, 21, 2, 1)), true)
        }
    }

    val out = ArrayList<Px>(under.size + solid.size * 3 + top.size + 32)
    out += under
    for (r in solid) {
        out += Px(r.x - 1, r.y, r.w + 2, r.h, INK)
        out += Px(r.x, r.y - 1, r.w, r.h + 2, INK)
    }
    out += solid
    out += top
    for ((fill, rects, bare) in over) {
        if (!bare) for (r in rects) {
            out += Px(r[0] - 1, r[1], r[2] + 2, r[3], INK)
            out += Px(r[0], r[1] - 1, r[2], r[3] + 2, INK)
        }
        for (r in rects) out += Px(r[0], r[1], r[2], r[3], fill)
    }
    return out
}
