package com.c2yz.gato.cat

import kotlin.math.abs
import kotlin.random.Random

/** What the home-screen buttons start. */
enum class Act { NONE, PET, FEED, PLAY }

/**
 * The home-screen cat, one value per tick (125 ms). x is her offset from the screen centre in dp,
 * moved in steps of 10. Every action interrupts whatever she was doing.
 */
data class Home(
    val tick: Int = 0,
    val x: Int = 0,
    val target: Int? = null,
    val wait: Int = 24,
    val left: Boolean = false,
    val act: Act = Act.NONE,
    val since: Int = 0,
    val until: Int = 0,
    val night: Boolean = false,
    val pokeUntil: Int = -1,
    /** In PLAY: where the red dot is, as an offset like [x]; null until it is dragged. */
    val dot: Int? = null,
) {
    val poking get() = tick < pokeUntil
    val walking get() = target != null

    val pose: Pose
        get() = when {
            night -> Pose.SLEEP
            poking -> Pose.SURPRISE
            act == Act.PET -> Pose.PET
            act == Act.FEED -> Pose.EAT
            act == Act.PLAY -> if (walking) Pose.WALK else Pose.PLAY
            walking -> Pose.WALK
            else -> Pose.IDLE
        }

    /** The animation time of the current pose: reactions start from their first frame. */
    val frame: Int
        get() = when (pose) {
            Pose.IDLE, Pose.WALK, Pose.SLEEP -> tick
            else -> tick - since
        }

    private fun start(a: Act, ticks: Int) =
        copy(act = a, since = tick, until = tick + ticks, night = false, pokeUntil = -1, target = null, dot = null)

    /** A button press: starts the action, or stops it if it is already on. */
    fun press(a: Act): Home = if (act == a) copy(act = Act.NONE, target = null, dot = null) else when (a) {
        Act.PET -> start(Act.PET, PET_TICKS)
        Act.FEED -> start(Act.FEED, FEED_TICKS)
        Act.PLAY -> start(Act.PLAY, PLAY_TICKS)
        Act.NONE -> copy(act = Act.NONE)
    }

    /** A finger sliding over her: keeps purring as long as the stroking goes on. */
    fun stroke(): Home =
        if (act == Act.PET && !night) copy(until = maxOf(until, tick + STROKE_TICKS))
        else start(Act.PET, STROKE_TICKS)

    fun poke(): Home = copy(act = Act.NONE, night = false, pokeUntil = tick + POKE_TICKS, since = tick, target = null, dot = null)

    fun toggleNight(): Home = copy(night = !night, act = Act.NONE, pokeUntil = -1, target = null, dot = null)

    /** The red dot moved to [to] (an offset like [x]). */
    fun moveDot(to: Int): Home = if (act != Act.PLAY) this else copy(dot = to, until = tick + PLAY_TICKS)

    /**
     * One tick. [reach] is how far from the centre she may walk; [wander] = false (reduced motion)
     * keeps her in place.
     */
    fun step(random: Random, reach: Int = 80, wander: Boolean = true): Home {
        var s = copy(tick = tick + 1)
        if (s.act != Act.NONE && s.tick >= s.until) s = s.copy(act = Act.NONE, target = null, dot = null)
        if (s.act == Act.PLAY && s.dot != null) {
            val goal = (s.dot / 10 * 10).coerceIn(-reach, reach)
            if (abs(goal - s.x) < 10) return s.copy(target = null)
            val nx = s.x + if (goal > s.x) 10 else -10
            return s.copy(x = nx, target = goal, left = goal < s.x)
        }
        if (s.act != Act.NONE || s.night || s.poking || !wander) {
            return if (s.target != null) s.copy(target = null, wait = 24) else s
        }
        val t = s.target
        if (t == null) {
            val w = s.wait - 1
            if (w > 0) return s.copy(wait = w)
            var goal: Int
            do { goal = 10 * (random.nextInt(-8, 9)) } while (goal == s.x || abs(goal) > reach)
            return s.copy(wait = 0, target = goal, left = goal < s.x)
        }
        val nx = s.x + if (t > s.x) 10 else -10
        return if (nx == t) s.copy(x = nx, target = null, wait = 32 + random.nextInt(48))
        else s.copy(x = nx)
    }

    companion object {
        const val PET_TICKS = 24
        const val STROKE_TICKS = 10
        const val FEED_TICKS = 24
        const val PLAY_TICKS = 80
        const val POKE_TICKS = 12
    }
}

/**
 * The roaming cat on top of other apps. x is her left edge in dp along the bottom of the screen.
 * She walks 3 dp a tick, turns at the edges and now and then sits down; sitting long enough, she naps.
 */
data class Roam(
    val tick: Int = 0,
    val x: Int = 30,
    val dir: Int = 1,
    val rest: Int = 0,
    val idle: Int = 0,
    val busy: Pose? = null,
    val busyUntil: Int = 0,
    val since: Int = 0,
    val menu: Boolean = false,
    val dragging: Boolean = false,
) {
    val pose: Pose
        get() = when {
            dragging -> Pose.DRAG
            busy != null && tick < busyUntil -> busy
            menu -> Pose.IDLE
            rest > 0 -> if (idle > 24) Pose.SLEEP else Pose.IDLE
            else -> Pose.WALK
        }
    val frame: Int get() = if (busy != null && tick < busyUntil) tick - since else tick
    val left: Boolean get() = dir < 0

    fun react(p: Pose, ticks: Int) = copy(menu = false, busy = p, busyUntil = tick + ticks, since = tick)

    fun step(random: Random, width: Int): Roam {
        var s = copy(tick = tick + 1)
        if (s.busy != null && s.tick >= s.busyUntil) s = s.copy(busy = null, rest = 0, idle = 0)
        if (s.menu || s.dragging || s.busy != null) return s
        if (s.rest > 0) return s.copy(rest = s.rest - 1, idle = s.idle + 1)
        var nx = s.x + 3 * s.dir
        var d = s.dir
        if (nx >= width || nx <= 0) { d = -d; nx = nx.coerceIn(0, width) }
        val r = if (random.nextFloat() < 0.01f) 40 + random.nextInt(60) else 0
        return s.copy(x = nx, dir = d, rest = r, idle = 0)
    }
}
