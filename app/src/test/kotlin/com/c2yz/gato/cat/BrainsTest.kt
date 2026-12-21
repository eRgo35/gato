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
        repeat(500) { s = s.step(Random(3), wander = false) }
        assertEquals(0, s.x)
        assertEquals(Pose.IDLE, s.pose)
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
        assertTrue(s.pose == Pose.WALK || s.pose == Pose.IDLE)
    }
}
