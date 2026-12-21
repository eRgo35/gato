package com.c2yz.gato.cat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class BrainsTest {
    private fun Home.steps(n: Int, r: Random = Random(1), reach: Int = 80): Home {
        var s = this
        repeat(n) { s = s.step(r, reach) }
        return s
    }

    @Test
    fun wandersInTenDpStepsWithinReach() {
        var s = Home()
        val r = Random(7)
        var moved = false
        repeat(2000) {
            val before = s.x
            s = s.step(r, reach = 50)
            assertTrue(kotlin.math.abs(s.x - before) in setOf(0, 10))
            assertTrue(s.x in -50..50)
            if (s.x != 0) moved = true
            if (s.walking) assertEquals(Pose.WALK, s.pose)
        }
        assertTrue(moved)
    }

    @Test
    fun reducedMotionKeepsHerInPlace() {
        var s = Home()
        val r = Random(3)
        repeat(500) {
            s = s.step(r, wander = false)
            assertEquals(0, s.x)
            assertTrue(s.pose != Pose.WALK)
        }
    }

    @Test
    fun feedLastsThreeSecondsThenSits() {
        val s = Home().press(Act.FEED)
        assertEquals(Pose.EAT, s.pose)
        assertEquals(Pose.EAT, s.steps(Home.FEED_TICKS - 1).pose)
        assertEquals(Act.NONE, s.steps(Home.FEED_TICKS).act)
    }

    @Test
    fun pressingTheSameButtonAgainStopsIt() {
        assertEquals(Act.NONE, Home().press(Act.PLAY).press(Act.PLAY).act)
    }

    @Test
    fun actionInterruptsWalkingAndReactionStartsAtFrameZero() {
        var s = Home(tick = 100, target = 40, x = 10)
        s = s.press(Act.PET)
        assertEquals(Pose.PET, s.pose)
        assertEquals(0, s.frame)
        assertEquals(null, s.target)
    }

    @Test
    fun strokingKeepsHerPurring() {
        var s = Home().stroke()
        repeat(40) { s = s.step(Random(1)).stroke() }
        assertEquals(Pose.PET, s.pose)
        assertEquals(Act.NONE, s.steps(Home.STROKE_TICKS).act)
    }

    @Test
    fun pokeWakesHerWithASurprise() {
        val s = Home().toggleNight()
        assertEquals(Pose.SLEEP, s.pose)
        val p = s.poke()
        assertEquals(Pose.SURPRISE, p.pose)
        assertEquals(Pose.IDLE, p.steps(Home.POKE_TICKS).pose)
    }

    @Test
    fun sheChasesTheDotThenPounces() {
        var s = Home().press(Act.PLAY).moveDot(43)
        s = s.step(Random(1))
        assertEquals(Pose.WALK, s.pose)
        assertEquals(10, s.x)
        s = s.steps(5)
        assertEquals(40, s.x)
        assertEquals(Pose.PLAY, s.pose)
    }

    @Test
    fun roamingCatTurnsAtTheEdgeAndNapsAfterSitting() {
        var s = Roam(x = 95, dir = 1)
        s = s.step(Random(2), width = 96)
        assertEquals(-1, s.dir)
        s = Roam(rest = 50)
        repeat(30) { s = s.step(Random(2), 300) }
        assertEquals(Pose.SLEEP, s.pose)
    }

    @Test
    fun roamingReactionEnds() {
        var s = Roam().react(Pose.EAT, 24)
        assertEquals(Pose.EAT, s.pose)
        repeat(24) { s = s.step(Random(2), 300) }
        assertTrue(s.pose != Pose.EAT)
    }

    @Test
    fun natureDecidesWhatSheDoes() {
        fun counts(n: Nature, sig: String) = List(4000) { n.pickMove(Random(it), sig) }.groupingBy { it }.eachCount()
        val sleepy = counts(Nature(energy = 10), "")
        val hyper = counts(Nature(energy = 90), "")
        assertTrue(sleepy.getValue(Pose.SLEEP) > 3 * (hyper[Pose.SLEEP] ?: 0))
        assertTrue(hyper.getValue(Pose.WALK) > sleepy.getValue(Pose.WALK))
        val talker = counts(Nature(chat = 50), "talk")
        val plain = counts(Nature(chat = 50), "")
        assertTrue(talker.getValue(Pose.TALK) > plain.getValue(Pose.TALK))
        assertEquals(19, Nature(cuddle = 20).petTicks)
        assertEquals(38, Nature(cuddle = 100).petTicks)
    }

    @Test
    fun homeCatDoesHerMovesAndActionsInterruptThem() {
        var s = Home()
        val r = Random(5)
        val seen = mutableSetOf<Pose>()
        repeat(4000) { s = s.step(r, nature = Nature(play = 90), signature = "pounce"); seen += s.pose }
        assertTrue(Pose.POUNCE in seen && Pose.WALK in seen && Pose.IDLE in seen)
        s = Home(move = Pose.GROOM, moveUntil = 50).press(Act.FEED)
        assertEquals(Pose.EAT, s.pose)
        assertEquals(null, s.move)
    }

    @Test
    fun natureSurvivesStorage() {
        assertEquals(Nature(5, 60, 95, 30), Nature.decode("5.60.95.30"))
        assertEquals(null, Nature.decode("5.60"))
        assertEquals(null, Nature.decode(null))
    }

    @Test fun touchesGetTheirAnswer() {
        val h = Home()
        assertEquals(Pose.BUMP, h.tap(onLeft = true).pose)
        assertTrue(h.tap(onLeft = true).left)
        assertEquals(Pose.SNEEZE, h.tap(false).boop().pose)
        assertEquals(Pose.SLEEP, h.toggleNight().pose)
        assertEquals("at night a tap only wakes it", Pose.SURPRISE, h.toggleNight().tap(false).pose)
        assertEquals(Pose.DIZZY, h.shake().pose)
    }

    @Test fun holdingLastsUntilTheFingerLifts() {
        val r = Random(1)
        var h = Home().hold(onFace = false)
        repeat(500) { h = h.step(r) }
        assertEquals(Pose.KNEAD, h.pose)
        h = h.release()
        repeat(Home.RELEASE_TICKS + 1) { h = h.step(r) }
        assertEquals(Pose.IDLE, h.pose)
        assertEquals(Pose.SLOWBLINK, Home().hold(onFace = true).pose)
    }

    @Test fun napsOnTheChargerUntilUnpluggedOrTouched() {
        val r = Random(1)
        var h = Home().charger(true)
        repeat(2000) { h = h.step(r) }
        assertEquals(Pose.SLEEP, h.pose)
        assertEquals(Pose.BUMP, h.tap(false).pose)
        assertEquals(Pose.IDLE, h.charger(false).step(r).pose)
        var o = Roam().charger(true)
        repeat(2000) { o = o.step(r, 300) }
        assertEquals(Pose.SLEEP, o.pose)
        assertTrue(o.charger(false).step(r, 300).pose != Pose.SLEEP)
    }
}
