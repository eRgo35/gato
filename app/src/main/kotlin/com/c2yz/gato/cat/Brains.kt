package com.c2yz.gato.cat

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * The four personality sliders, 0..100 each: energy (sleepy..hyper), play (lazy..hunter),
 * chat (quiet..talker) and cuddle (aloof..lap cat). They pick what it does between walks.
 */
data class Nature(val energy: Int = 50, val play: Int = 50, val chat: Int = 50, val cuddle: Int = 50) {
    operator fun get(i: Int) = when (i) { 0 -> energy; 1 -> play; 2 -> chat; else -> cuddle }
    fun with(i: Int, v: Int) = when (i) { 0 -> copy(energy = v); 1 -> copy(play = v); 2 -> copy(chat = v); else -> copy(cuddle = v) }
    fun encode() = "$energy.$play.$chat.$cuddle"

    /** How long a pet makes it purr: cuddly cats purr longer. */
    val petTicks: Int get() = (24 * (0.6 + cuddle / 100.0)).roundToInt()

    /** What it does next: WALK, or one of its moves; [signature] (its favourite move gene) counts double. */
    fun pickMove(random: Random, signature: String): Pose {
        val w = listOf(
            Pose.WALK to 10 + energy * 0.6, Pose.YAWN to (100 - energy) * 0.25, Pose.SLEEP to (100 - energy) * 0.15,
            Pose.POUNCE to play * 0.3, Pose.TALK to chat * 0.3, Pose.ASK to cuddle * 0.2, Pose.GROOM to 10.0,
        ).map { (p, v) -> p to if (p.name.equals(signature, ignoreCase = true)) v * 2 else v }
        var r = random.nextDouble() * w.sumOf { it.second }
        for ((p, v) in w) { r -= v; if (r < 0) return p }
        return Pose.WALK
    }

    fun moveTicks(p: Pose): Int = when (p) {
        Pose.SLEEP -> 48 + ((100 - energy) * 0.6).toInt()
        Pose.TALK -> 16
        Pose.ASK -> 32
        else -> 24
    }

    /** The pause between two things: sleepy cats sit longer. */
    fun restTicks(random: Random): Int = 12 + ((100 - energy) * 0.3).toInt() + random.nextInt(24)

    companion object {
        fun decode(s: String?): Nature? {
            val v = s?.split(".")?.map { it.toIntOrNull()?.coerceIn(0, 100) } ?: return null
            if (v.size != 4 || v.any { it == null }) return null
            return Nature(v[0]!!, v[1]!!, v[2]!!, v[3]!!)
        }

        fun random(r: Random) = Nature(10 + 5 * r.nextInt(17), 10 + 5 * r.nextInt(17), 10 + 5 * r.nextInt(17), 10 + 5 * r.nextInt(17))
    }
}

/** The poses it takes by itself. */
val OWN = setOf(Pose.IDLE, Pose.WALK, Pose.YAWN, Pose.GROOM, Pose.POUNCE, Pose.TALK, Pose.ASK, Pose.SLEEP)

/** The poses in which it purrs. */
val PURRING = setOf(Pose.PET, Pose.BUMP, Pose.KNEAD)

const val SNEEZE_TICKS = 18
const val DIZZY_TICKS = 28

/**
 * When it says something encouraging: from tick [due] on, as soon as it is free, for [CHEER_TICKS]. Free is
 * minding its own business, a nap on the charger included: not being touched, fed or played with.
 * [n] counts the lines.
 */
data class Cheer(val due: Int, val n: Int, val until: Int = 0) {
    fun step(tick: Int, every: Int, free: Boolean) =
        if (tick >= due && free) Cheer(tick + every, n + 1, tick + CHEER_TICKS) else this

    /** The number of the line to show now, or null for none. */
    fun line(tick: Int, free: Boolean): Int? = if (tick < until && free) n else null
}

const val CHEER_TICKS = 48

/** What the home-screen buttons start. */
enum class Act { NONE, PET, FEED, PLAY }

/**
 * The home-screen cat, one value per tick (125 ms). x is its offset from the screen centre and y how far
 * it has walked up from its usual place, both in dp and moved in steps of 10. Every action interrupts whatever it was doing.
 */
data class Home(
    val tick: Int = 0,
    val x: Int = 0,
    val y: Int = 0,
    val target: Int? = null,
    val targetY: Int = 0,
    val wait: Int = 24,
    val left: Boolean = false,
    val act: Act = Act.NONE,
    val since: Int = 0,
    val until: Int = 0,
    val night: Boolean = false,
    val pokeUntil: Int = -1,
    /** In PLAY: where the red dot is, as offsets like [x] and [y]; null until it is dragged. */
    val dot: Int? = null,
    val dotY: Int = 0,
    /** One of its own moves (yawn, groom, a nap...), chosen by its nature, until [moveUntil]. */
    val move: Pose? = null,
    val moveUntil: Int = 0,
) {
    val poking get() = tick < pokeUntil
    val walking get() = target != null
    val free get() = pose in OWN && !night

    val pose: Pose
        get() = when {
            night -> Pose.SLEEP
            poking -> Pose.SURPRISE
            act == Act.PET -> Pose.PET
            act == Act.FEED -> Pose.EAT
            act == Act.PLAY -> if (walking) Pose.WALK else Pose.PLAY
            move != null -> move
            walking -> Pose.WALK
            else -> Pose.IDLE
        }

    /** The animation time of the current pose: reactions start from their first frame. */
    val frame: Int
        get() = when (pose) {
            Pose.IDLE, Pose.WALK -> tick
            Pose.SLEEP -> if (night) tick else tick - since
            else -> tick - since
        }

    private fun start(a: Act, ticks: Int) =
        copy(act = a, since = tick, until = tick + ticks, night = false, pokeUntil = -1, target = null, dot = null, move = null)

    /** A button press: starts the action, or stops it if it is already on. */
    fun press(a: Act, petTicks: Int = PET_TICKS): Home = if (act == a) copy(act = Act.NONE, target = null, dot = null) else when (a) {
        Act.PET -> start(Act.PET, petTicks)
        Act.FEED -> start(Act.FEED, FEED_TICKS)
        Act.PLAY -> start(Act.PLAY, PLAY_TICKS)
        Act.NONE -> copy(act = Act.NONE)
    }

    /** A finger sliding over it: keeps purring as long as the stroking goes on. */
    fun stroke(): Home =
        if (act == Act.PET && !night) copy(until = maxOf(until, tick + STROKE_TICKS))
        else start(Act.PET, STROKE_TICKS)

    fun poke(): Home =
        copy(act = Act.NONE, night = false, pokeUntil = tick + POKE_TICKS, since = tick, target = null, dot = null, move = null)

    /** One of the things it does when touched, shaken or put on the charger, for [ticks]. */
    private fun play(p: Pose, ticks: Int) = copy(
        act = Act.NONE, night = false, pokeUntil = -1, target = null, dot = null,
        move = p, since = tick, moveUntil = if (ticks == FOREVER) FOREVER else tick + ticks,
    )

    /** A tap: it bumps its head into the finger and purrs. At night it only wakes up. */
    fun tap(onLeft: Boolean, petTicks: Int = PET_TICKS): Home = if (night) poke() else play(Pose.BUMP, petTicks).copy(left = onLeft)

    /** A second tap right after: a boop on the nose. */
    fun boop(): Home = play(Pose.SNEEZE, SNEEZE_TICKS)

    /** A finger held still: on its face it blinks slowly, anywhere else it kneads, until [release]. */
    fun hold(onFace: Boolean): Home = if (night) this else play(if (onFace) Pose.SLOWBLINK else Pose.KNEAD, FOREVER)

    fun release(): Home = if (move == Pose.SLOWBLINK || move == Pose.KNEAD) copy(moveUntil = tick + RELEASE_TICKS) else this

    fun shake(): Home = play(Pose.DIZZY, DIZZY_TICKS)

    /** On the charger it naps until it is touched or unplugged. */
    fun charger(on: Boolean): Home = when {
        on -> if (night || act != Act.NONE) this else play(Pose.SLEEP, FOREVER)
        move == Pose.SLEEP && moveUntil == FOREVER -> copy(moveUntil = tick)
        else -> this
    }

    fun toggleNight(): Home = copy(night = !night, act = Act.NONE, pokeUntil = -1, target = null, dot = null, move = null)

    /** The red dot moved to [to], [up] (offsets like [x] and [y]). */
    fun moveDot(to: Int, up: Int = 0): Home = if (act != Act.PLAY) this else copy(dot = to, dotY = up, until = tick + PLAY_TICKS)

    private fun towards(goal: Int, goalY: Int) =
        copy(x = x + (goal - x).coerceIn(-10, 10), y = y + (goalY - y).coerceIn(-10, 10))

    /**
     * One tick. [reach] is how far from the centre it may walk and [room] how far up; [wander] = false (reduced motion)
     * keeps it in place. Between walks its [nature] picks its moves; [signature] is its favourite.
     */
    fun step(random: Random, reach: Int = 80, room: Int = 0, wander: Boolean = true, nature: Nature = Nature(), signature: String = ""): Home {
        var s = copy(tick = tick + 1)
        if (s.move != null && s.tick >= s.moveUntil) s = s.copy(move = null, wait = nature.restTicks(random))
        if (s.act != Act.NONE && s.tick >= s.until) s = s.copy(act = Act.NONE, target = null, dot = null)
        if (s.act == Act.PLAY && s.dot != null) {
            val goal = (s.dot / 10 * 10).coerceIn(-reach, reach)
            val goalY = (s.dotY / 10 * 10).coerceIn(0, room)
            if (abs(goal - s.x) < 10 && abs(goalY - s.y) < 10) return s.copy(target = null)
            return s.towards(goal, goalY).copy(target = goal, targetY = goalY, left = if (goal == s.x) s.left else goal < s.x)
        }
        if (s.act != Act.NONE || s.night || s.poking || s.move != null) {
            return if (s.target != null) s.copy(target = null, wait = 24) else s
        }
        if (!wander && s.target != null) return s.copy(target = null, wait = 24)
        val t = s.target
        if (t == null) {
            val w = s.wait - 1
            if (w > 0) return s.copy(wait = w)
            val next = nature.pickMove(random, signature)
            if (next != Pose.WALK) return s.copy(wait = 0, move = next, since = s.tick, moveUntil = s.tick + nature.moveTicks(next))
            if (!wander) return s.copy(wait = nature.restTicks(random))
            var goal: Int
            do { goal = 10 * (random.nextInt(-8, 9)) } while (goal == s.x || abs(goal) > reach)
            // Now and then it also walks up the screen, or back down.
            val goalY = if (room > 0 && random.nextInt(5) < 2) 10 * random.nextInt(room / 10 + 1) else s.y.coerceAtMost(room)
            return s.copy(wait = 0, target = goal, targetY = goalY, left = goal < s.x)
        }
        val n = s.towards(t, s.targetY)
        return if (n.x == t && n.y == s.targetY) n.copy(target = null, wait = nature.restTicks(random)) else n
    }

    companion object {
        const val PET_TICKS = 24
        const val STROKE_TICKS = 10
        const val FEED_TICKS = 24
        const val PLAY_TICKS = 80
        const val POKE_TICKS = 12
        const val RELEASE_TICKS = 8
        const val FOREVER = Int.MAX_VALUE
    }
}

/**
 * The roaming cat on top of other apps. x is its left edge in dp along the bottom of the screen.
 * Now and then it climbs [up] from its line for a while and comes back.
 * It walks 3 dp a tick, turns at the edges and now and then stops: to sit (and, sitting long enough, nap)
 * or to do one of its moves. Sleepy natures stop more often.
 */
data class Roam(
    val tick: Int = 0,
    val x: Int = 30,
    /** How far above its line it is, and is heading, in dp. */
    val up: Int = 0,
    val upGoal: Int = 0,
    val dir: Int = 1,
    val rest: Int = 0,
    val idle: Int = 0,
    val busy: Pose? = null,
    val busyUntil: Int = 0,
    val since: Int = 0,
    /** Thrown, on its way down. */
    val flying: Boolean = false,
    val dragging: Boolean = false,
) {
    val pose: Pose
        get() = when {
            flying -> Pose.FLY
            dragging -> Pose.DRAG
            busy != null && tick < busyUntil -> busy
            rest > 0 -> if (idle > 24) Pose.SLEEP else Pose.IDLE
            else -> Pose.WALK
        }
    val frame: Int get() = if (busy != null && tick < busyUntil) tick - since else tick
    val left: Boolean get() = dir < 0

    fun react(p: Pose, ticks: Int) = copy(busy = p, busyUntil = if (ticks == Home.FOREVER) ticks else tick + ticks, since = tick)

    /** Lets go of a finger that was held on it. */
    fun release() = if (busy == Pose.SLOWBLINK || busy == Pose.KNEAD) copy(busyUntil = tick + Home.RELEASE_TICKS) else this

    /** On the charger it naps until it is touched or unplugged. */
    fun charger(on: Boolean) = when {
        on -> react(Pose.SLEEP, Home.FOREVER)
        busy == Pose.SLEEP -> copy(busyUntil = tick)
        else -> this
    }

    fun step(random: Random, width: Int, nature: Nature = Nature(), signature: String = "", room: Int = 0): Roam {
        var s = copy(tick = tick + 1)
        if (s.busy != null && s.tick >= s.busyUntil) s = s.copy(busy = null, rest = 0, idle = 0)
        if (s.flying || s.dragging || s.busy != null) return s
        if (s.rest > 0) return s.copy(rest = s.rest - 1, idle = s.idle + 1)
        var nx = s.x + 3 * s.dir
        var d = s.dir
        if (nx >= width || nx <= 0) { d = -d; nx = nx.coerceIn(0, width) }
        if (s.up != s.upGoal) s = s.copy(up = s.up + (s.upGoal - s.up).coerceIn(-2, 2))
        else if (room >= 40 && random.nextFloat() < 0.006f) s = s.copy(upGoal = if (s.up > 0) 0 else 40 + random.nextInt(room - 39))
        if (random.nextFloat() < 0.005f + (100 - nature.energy) * 0.0001f) {
            val p = nature.pickMove(random, signature)
            if (p != Pose.WALK && p != Pose.SLEEP) return s.copy(x = nx, dir = d).react(p, nature.moveTicks(p))
            return s.copy(x = nx, dir = d, rest = 40 + random.nextInt(60) + if (p == Pose.SLEEP) 60 else 0, idle = 0)
        }
        return s.copy(x = nx, dir = d, rest = 0, idle = 0)
    }
}
