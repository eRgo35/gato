package com.c2yz.gato.cat

import kotlin.math.max
import kotlin.random.Random

// The cat lives on a 32 x 28 grid. Every pose is a function of the tick t (one tick = 125 ms, 8 fps).
// Ported from the design canvas (Cat.dc.html); keep the two in step.

const val GRID_W = 32
const val GRID_H = 28
const val TICK_MS = 125L

enum class Pose { IDLE, WALK, PET, EAT, PLAY, SLEEP, SURPRISE, DRAG, GROOM, POUNCE, TALK, YAWN, ASK }

/** One filled cell run on the grid. Colour is 0xAARRGGBB. */
data class Px(val x: Int, val y: Int, val w: Int, val h: Int, val color: Long)

const val INK = 0xFF1B1B1BL
private const val WHITE = 0xFFFFFFFFL
private const val DARK = 0xFF34343FL
private const val EARDARK = 0xFF2B2B33L
private const val CREAM = 0xFFF3E6CFL
private const val POINTBASE = 0xFFF6E7CBL

/** A base fur colour; its shade paints stripes and tips. Each fur carries its own face colours. */
class Fur(val fur: Long, val shade: Long, val mouth: Long, val inner: Long, val blush: Long, val nose: Long)

val FURS: Map<String, Fur> = linkedMapOf(
    "ginger" to Fur(0xFFF2913D, 0xFFC8621F, INK, 0xFFFFB3C6, 0xFFFF6F91, 0xFFFF6F91),
    "cream" to Fur(0xFFF6E7CB, 0xFFD8BF94, INK, 0xFFFFB3C6, 0xFFFF9FB0, 0xFFFF7F9E),
    "caramel" to Fur(0xFFE8C39E, 0xFFC08B5C, INK, 0xFFFFB3C6, 0xFFFF8F8F, 0xFFFF7F9E),
    "snow" to Fur(0xFFFFFFFF, 0xFFC9C9D6, INK, 0xFFFFB3C6, 0xFFFF9FC0, 0xFFFF7F9E),
    "smoke" to Fur(0xFF9AA7C7, 0xFF74809F, INK, 0xFFFFB3C6, 0xFFFF8FB0, 0xFFFF7F9E),
    "cocoa" to Fur(0xFF5A3E2B, 0xFF3D2A1C, 0xFFE8D2B8, 0xFFE9A0A0, 0xFFFF9FB0, 0xFF2A1C12),
    "coal" to Fur(0xFF41414F, 0xFF30303C, 0xFFC9C9D6, 0xFFFF9FC0, 0xFFFF7FA6, 0xFFFF9FC0),
)
val EYES: Map<String, Long> = linkedMapOf("ink" to INK, "gold" to 0xFFFFD23F, "green" to 0xFF9BE15D, "blue" to 0xFF3D8BFD)

/**
 * Every cat is a small set of choices, one per gene; [resolve] turns them into what [build] draws.
 * Stored as the dotted string fur.pattern.body.coat.ears.tail.eyes.move.
 */
data class Genes(
    val fur: String = "ginger",
    val pattern: String = "stripe",
    val body: String = "slim",
    val coat: String = "short",
    val ears: String = "pointy",
    val tail: String = "long",
    val eyes: String = "ink",
    val move: String = "pounce",
) {
    operator fun get(key: String): String = when (key) {
        "fur" -> fur; "pattern" -> pattern; "body" -> body; "coat" -> coat
        "ears" -> ears; "tail" -> tail; "eyes" -> eyes; else -> move
    }

    fun with(key: String, v: String): Genes = when (key) {
        "fur" -> copy(fur = v); "pattern" -> copy(pattern = v); "body" -> copy(body = v); "coat" -> copy(coat = v)
        "ears" -> copy(ears = v); "tail" -> copy(tail = v); "eyes" -> copy(eyes = v); else -> copy(move = v)
    }

    /** This cat with another cat's look: every gene but the favourite move. */
    fun lookOf(other: Genes) = other.copy(move = move)

    fun encode(): String = KEYS.joinToString(".") { this[it] }

    companion object {
        val OPTIONS: Map<String, List<String>> = linkedMapOf(
            "fur" to FURS.keys.toList(),
            "pattern" to listOf("solid", "stripe", "tabby", "tux", "calico", "points", "earspot", "bib"),
            "body" to listOf("slim", "round"),
            "coat" to listOf("short", "long"),
            "ears" to listOf("pointy", "tall", "small", "tufted"),
            "tail" to listOf("long", "bushy", "stub"),
            "eyes" to EYES.keys.toList(),
            "move" to listOf("pounce", "groom", "talk", "yawn", "ask"),
        )
        val KEYS = OPTIONS.keys.toList()

        /** Unknown or missing parts fall back to the first option. */
        fun decode(s: String): Genes {
            val v = s.split(".")
            return KEYS.foldIndexed(Genes()) { i, g, k ->
                val opts = OPTIONS.getValue(k)
                g.with(k, v.getOrNull(i)?.takeIf { it in opts } ?: opts[0])
            }
        }

        fun random(r: Random): Genes = KEYS.fold(Genes()) { g, k -> g.with(k, OPTIONS.getValue(k).random(r)) }
    }
}

/** The ready-made cats: a look and a nature each. */
class Preset(val id: String, val genes: Genes, val nature: Nature)

val PRESETS: List<Preset> = listOf(
    Preset("ginger", Genes("ginger", "stripe", "slim", "short", "pointy", "long", "ink", "pounce"), Nature(60, 70, 50, 60)),
    Preset("snow", Genes("snow", "earspot", "slim", "short", "pointy", "long", "ink", "groom"), Nature(45, 50, 40, 80)),
    Preset("coal", Genes("coal", "stripe", "slim", "short", "pointy", "long", "gold", "yawn"), Nature(35, 55, 30, 50)),
    Preset("tux", Genes("coal", "tux", "slim", "short", "pointy", "long", "green", "groom"), Nature(45, 40, 30, 55)),
    Preset("patch", Genes("ginger", "calico", "slim", "short", "pointy", "long", "ink", "pounce"), Nature(85, 90, 50, 40)),
    Preset("mochi", Genes("cocoa", "points", "slim", "short", "tall", "long", "blue", "talk"), Nature(65, 55, 95, 70)),
    Preset("fluff", Genes("smoke", "bib", "slim", "long", "tufted", "bushy", "ink", "yawn"), Nature(20, 35, 35, 85)),
    Preset("bun", Genes("caramel", "tabby", "round", "short", "small", "stub", "ink", "ask"), Nature(30, 40, 45, 75)),
)

fun preset(id: String?): Preset? = PRESETS.firstOrNull { it.id == id }

/** What [build] needs to know about a cat: colours per part, shapes, extra body cells and markings. */
class Look(
    val fur: Long, val earL: Long, val earR: Long, val paw: Long, val tail: Long, val tip: Long, val stripe: Long?,
    val eye: Long, val mouth: Long, val gape: Long?, val inner: Long, val blush: Long, val nose: Long,
    val ears: String, val tailKind: String, val body: List<IntArray>, val marks: List<Px>,
)

private val ROUND = listOf(intArrayOf(6, 15, 20, 7), intArrayOf(7, 14, 18, 9))
private val RUFF = listOf(
    intArrayOf(7, 16, 1, 4), intArrayOf(6, 17, 1, 2), intArrayOf(24, 16, 1, 4),
    intArrayOf(25, 17, 1, 2), intArrayOf(7, 21, 1, 2), intArrayOf(24, 21, 1, 2),
)

private fun marks(col: Long, vararg r: IntArray) = r.map { Px(it[0], it[1], it[2], it[3], col) }

fun resolve(g: Genes): Look {
    val f = FURS[g.fur] ?: FURS.getValue("ginger")
    val round = g.body == "round"
    var fur = f.fur; var earL = f.fur; var earR = f.fur; var paw = f.fur; var tail = f.fur; var tip = f.fur
    var stripe: Long? = null; var mouth = f.mouth; var gape: Long? = null
    var mk: List<Px> = emptyList()
    val body = mutableListOf<IntArray>()
    if (round) body += ROUND
    // Long fur: cheek and hip ruffs, one cell further out on a round body.
    if (g.coat == "long") body += RUFF.map { (x, y, w, h) -> intArrayOf(if (round) (if (x < 16) x - 1 else x + 1) else x, y, w, h) }
    when (g.pattern) {
        "stripe" -> { stripe = f.shade; tip = f.shade }
        "tabby" -> {
            stripe = f.shade; tip = f.shade
            val l = if (round) 6 else 7; val r = if (round) 24 else 23
            mk = marks(
                f.shade, intArrayOf(l, 16, 2, 1), intArrayOf(l, 19, 2, 1), intArrayOf(r, 16, 2, 1),
                intArrayOf(r, 19, 2, 1), intArrayOf(l + 1, 22, 2, 1), intArrayOf(r - 1, 22, 2, 1),
            )
        }
        "tux" -> {
            paw = WHITE; mouth = INK
            mk = marks(WHITE, intArrayOf(15, 12, 2, 4), intArrayOf(14, 16, 4, 2), intArrayOf(13, 18, 6, 6), intArrayOf(12, 20, 8, 4))
        }
        "calico" -> {
            fur = WHITE; paw = WHITE; earL = f.fur; earR = DARK; tail = f.fur; tip = DARK; mouth = INK
            mk = listOf(
                Px(8, 12, 6, 3, f.fur), Px(8, 15, 2, 3, f.fur), Px(19, 12, 5, 2, DARK), Px(21, 14, 3, 1, DARK),
                Px(8, 21, 3, 3, DARK), Px(20, 20, 4, 4, f.fur), Px(22, 19, 2, 1, f.fur),
            )
        }
        "points" -> {
            // Light furs get their shade as the point colour, so the mask still shows.
            val light = g.fur == "snow" || g.fur == "cream" || g.fur == "caramel"
            val pt = if (light) f.shade else f.fur
            val base = if (g.fur == "snow") WHITE else POINTBASE
            fur = base; earL = pt; earR = pt; paw = pt; tail = pt; tip = f.shade; mouth = base; gape = INK
            mk = marks(pt, intArrayOf(14, 17, 4, 1), intArrayOf(13, 18, 6, 4), intArrayOf(14, 22, 4, 1))
        }
        "earspot" -> { earL = EARDARK; tip = EARDARK }
        "bib" -> {
            tip = CREAM
            mk = marks(CREAM, intArrayOf(12, 21, 8, 3), intArrayOf(13, 20, 1, 1), intArrayOf(15, 20, 2, 1), intArrayOf(18, 20, 1, 1))
        }
    }
    return Look(
        fur, earL, earR, paw, tail, tip, stripe, EYES[g.eyes] ?: INK, mouth, gape, f.inner, f.blush, f.nose,
        g.ears, g.tail, body, mk,
    )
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

/** The same tails for other kinds: bushy is one cell thicker, stub is a pom-pom where the tail starts. */
private fun tailOf(kind: String, key: String): List<IntArray> {
    val t = TAILS.getValue(key)
    return when (kind) {
        "bushy" -> t.mapIndexed { i, (x, y, w, h) ->
            if (i == t.lastIndex) intArrayOf(x - 1, y - 1, w + 2, h + 1) else intArrayOf(x, y, w + 1, h + 1)
        }
        "stub" -> listOf(intArrayOf(if (key.startsWith("walk")) t[0][0] - 1 else t[0][0] + 1, t[0][1] - 1, 3, 3))
        else -> t
    }
}

/** Ear rows as (x, y, w), left and right. */
private val EARS: Map<String, Pair<List<IntArray>, List<IntArray>>> = run {
    val pointy = listOf(intArrayOf(9, 9, 2), intArrayOf(9, 10, 3), intArrayOf(9, 11, 4)) to
        listOf(intArrayOf(21, 9, 2), intArrayOf(20, 10, 3), intArrayOf(19, 11, 4))
    mapOf(
        "pointy" to pointy,
        "tall" to (listOf(intArrayOf(9, 8, 1)) + pointy.first to listOf(intArrayOf(22, 8, 1)) + pointy.second),
        "small" to (listOf(intArrayOf(9, 10, 2), intArrayOf(9, 11, 4)) to listOf(intArrayOf(21, 10, 2), intArrayOf(19, 11, 4))),
        "tufted" to pointy,
    )
}

private val HEART = listOf("XX.XX", "XXXXX", ".XXX.", "..X..")
private val ZED = listOf("XXXX", "..X.", ".X..", "XXXX")
private val NOTE = listOf(".XXX", ".X.X", ".X..", "XX..", "XX..")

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
enum class Mouth { W, OPEN, O, YAWN, NONE }
enum class Shadow { FULL, SMALL, WIDE, NONE }

sealed interface Extra {
    data class Heart(val x: Int, val y: Int) : Extra
    data class Zed(val x: Int, val y: Int) : Extra
    data class Note(val x: Int, val y: Int) : Extra
    data class Bang(val x: Int, val y: Int) : Extra
    data class Finger(val x: Int) : Extra
    data class Crumb(val x: Int, val y: Int) : Extra
    data class Dot(val x: Int, val y: Int) : Extra
    data class Paw(val x: Int, val y: Int) : Extra
    data class Tongue(val x: Int, val y: Int) : Extra
    data class Fly(val x: Int, val y: Int) : Extra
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
        Pose.GROOM -> {
            // Licks a raised front paw, now and then wipes it over its ear.
            val f = t % 24
            s.legs = intArrayOf(2, 0, 2, 2); s.eyes = Eyes.CLOSED; s.tail = listOf("wag0", "wag1")[(t / 6) % 2]
            if (f < 16) {
                val up = f % 4 < 2
                s.extras += Extra.Paw(12, if (up) 19 else 20)
                if (up) s.extras += Extra.Tongue(15, 21)
                s.mouth = Mouth.NONE
            } else {
                s.sq = 1; s.look = -1
                s.extras += Extra.Paw(10, if (f < 20) 12 else 13)
            }
        }
        Pose.POUNCE -> {
            // Butt wiggle at a fly, a leap, a proud landing: the fly gets away.
            val f = t % 24
            when {
                f < 10 -> {
                    s.dy = 2; s.sq = 1; s.legs = intArrayOf(1, 1, 1, 1); s.eyes = Eyes.WIDE; s.look = 1
                    s.tail = if (f % 2 == 1) "up" else "upB"; s.dx = if (f >= 4) f % 2 else 0
                    s.extras += Extra.Fly(26 + if (f % 4 < 2) 0 else 1, 5 + f % 2)
                }
                f < 16 -> {
                    s.dy = intArrayOf(-2, -5, -7, -7, -5, -2)[f - 10]; s.sq = -1; s.legs = intArrayOf(3, 3, 3, 3)
                    s.eyes = Eyes.WIDE; s.mouth = Mouth.O; s.tail = "wag2"; s.shadow = Shadow.SMALL; s.look = 1
                    s.extras += Extra.Fly(27 + (f - 10) / 2, 4 - (f - 10) / 3)
                }
                else -> {
                    s.eyes = Eyes.HAPPY; s.blush = 2; s.mouth = if (f < 20) Mouth.OPEN else Mouth.W
                    if (f < 18) { s.sq = 2; s.dy = 1; s.legs = intArrayOf(1, 1, 1, 1) }
                }
            }
        }
        Pose.TALK -> {
            // Two chatty mrrows, then a blink.
            val f = t % 16
            val open = f < 4 || (f in 6 until 10)
            s.mouth = if (open) Mouth.OPEN else Mouth.W
            s.eyes = if (open) Eyes.HAPPY else if (f == 13) Eyes.BLINK else Eyes.OPEN
            s.sq = if (open) 0 else 1; s.blush = if (open) 2 else 1
            s.tail = listOf("wag1", "wag0", "wag2", "wag0")[(t / 2) % 4]
            if (open) s.extras += Extra.Note(if (f < 4) 26 else 2, 6 - f % 4)
        }
        Pose.YAWN -> {
            // Stretches up tall, a huge yawn, then sleepy eyes.
            val f = t % 24
            s.eyes = Eyes.CLOSED
            when {
                f < 4 -> { s.sq = -1; s.dy = -1; s.legs = intArrayOf(3, 3, 3, 3); s.tail = "up" }
                f < 12 -> { s.sq = -1; s.mouth = Mouth.YAWN; s.tail = "upB" }
                f < 14 -> { s.sq = 1; s.eyes = Eyes.BLINK }
                else -> { s.eyes = if (f % 8 < 6) Eyes.BLINK else Eyes.OPEN; s.sq = 1 }
            }
        }
        Pose.ASK -> {
            // Sits up on its back legs, front paws tucked, big hopeful eyes.
            val f = t % 16
            val b = if (f % 8 < 4) 0 else -1
            s.dy = -2 + b; s.legs = intArrayOf(4 - b, 0, 0, 4 - b); s.eyes = if (f == 12) Eyes.BLINK else Eyes.WIDE
            s.mouth = Mouth.O; s.blush = 2
            s.tail = listOf("wag0", "wag1", "wag0", "wag2")[(t / 3) % 4]
            s.extras += Extra.Paw(11, 22 + s.dy)
            s.extras += Extra.Paw(18, 22 + s.dy)
            if (f < 10) s.extras += Extra.Heart(25, 6 - f / 3)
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
 * The cat's cells for one frame, in paint order: shadow, outlines, fills, markings, face, extras.
 * [toyDot] = false leaves out the laser dot of the PLAY pose, for screens that draw their own.
 */
fun build(pose: Pose, t: Int, c: Look, toyDot: Boolean = true): List<Px> {
    val s = spec(pose, max(0, t))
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
    val tail = tailOf(c.tailKind, s.tail)
    tail.forEachIndexed { i, r ->
        solid += Px(r[0] + s.dx, r[1] + s.dy, r[2], r[3], if (i == tail.lastIndex) c.tip else c.tail)
    }
    intArrayOf(9, 12, 18, 21).forEachIndexed { i, lx ->
        if (s.legs[i] > 0) solid += Px(lx + s.dx, 24 + s.dy, 2, s.legs[i], c.paw)
    }
    solid += Px(8 + s.dx, 12 + sq + s.dy, 16, 12 - sq, c.fur)
    // Extra body cells keep to the body: rows under the squash only.
    for ((x, y, w, h) in c.body) {
        val y0 = max(y, 12 + sq)
        if (y + h > y0) solid += Px(x + s.dx, y0 + s.dy, w, y + h - y0, c.fur)
    }
    val (earsL, earsR) = EARS[c.ears] ?: EARS.getValue("pointy")
    for ((x, y, w) in earsL) solid += Px(x + s.dx, y + sq + s.dy, w, 1, c.earL)
    for ((x, y, w) in earsR) solid += Px(x + s.dx, y + sq + s.dy, w, 1, c.earR)
    fun t(x: Int, y: Int, w: Int, h: Int, col: Long) { top += Px(x + s.dx, y + s.dy, w, h, col) }

    for (m in c.marks) {
        if (m.y < 15) t(m.x, m.y + sq, m.w, m.h, m.color)
        else {
            val y0 = max(m.y, 12 + sq)
            if (m.y + m.h > y0) t(m.x, y0, m.w, m.y + m.h - y0, m.color)
        }
    }
    if (c.ears == "tufted") { t(9, 7 + sq, 1, 2, INK); t(22, 7 + sq, 1, 2, INK) }
    val innerY = if (c.ears == "small") 11 else 10
    val innerH = if (c.ears == "small") 1 else 2
    t(10, innerY + sq, 1, innerH, c.inner); t(21, innerY + sq, 1, innerH, c.inner)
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
    val gape = c.gape ?: c.mouth
    when (s.mouth) {
        Mouth.W -> {
            t(13 + l, 20, 1, 1, c.mouth); t(14 + l, 21, 1, 1, c.mouth); t(15 + l, 20, 2, 1, c.mouth)
            t(17 + l, 21, 1, 1, c.mouth); t(18 + l, 20, 1, 1, c.mouth)
        }
        Mouth.OPEN -> { t(14 + l, 20, 4, 2, gape); t(15 + l, 21, 2, 1, 0xFFFF6F91) }
        Mouth.O -> t(15 + l, 20, 2, 2, gape)
        Mouth.YAWN -> { t(14, 20, 4, 3, gape); t(15, 21, 2, 2, 0xFFFF6F91) }
        Mouth.NONE -> {}
    }

    for (e in s.extras) when (e) {
        is Extra.Heart -> over += Triple(0xFFFF5C8A, runs(HEART, e.x, e.y), false)
        is Extra.Zed -> over += Triple(WHITE, runs(ZED, e.x, e.y), false)
        is Extra.Note -> over += Triple(0xFFFFD23F, runs(NOTE, e.x, e.y), false)
        is Extra.Bang -> { top += Px(e.x, e.y, 2, 4, INK); top += Px(e.x, e.y + 5, 2, 2, INK) }
        is Extra.Finger -> over += Triple(0xFFFFD7B5, listOf(intArrayOf(e.x, 0, 4, 9), intArrayOf(e.x + 1, 9, 2, 1)), false)
        is Extra.Crumb -> top += Px(e.x, e.y, 1, 1, 0xFFA0522D)
        is Extra.Dot -> if (toyDot) {
            under += Px(e.x - 1, e.y - 1, 4, 4, 0x55FF2D2D)
            under += Px(e.x, e.y, 2, 2, 0xFFFF2D2D)
        }
        is Extra.Paw -> {
            over += Triple(c.paw, listOf(intArrayOf(e.x + s.dx, e.y, 3, 2)), false)
            over += Triple(c.inner, listOf(intArrayOf(e.x + s.dx + 1, e.y + 1, 1, 1)), true)
        }
        is Extra.Tongue -> over += Triple(0xFFFF6F91, listOf(intArrayOf(e.x + s.dx, e.y + s.dy, 2, 1)), true)
        is Extra.Fly -> {
            top += Px(e.x, e.y, 2, 2, INK)
            top += Px(e.x - 1, e.y - 1, 1, 1, 0xFFCFE8FF)
            top += Px(e.x + 2, e.y - 1, 1, 1, 0xFFCFE8FF)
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
