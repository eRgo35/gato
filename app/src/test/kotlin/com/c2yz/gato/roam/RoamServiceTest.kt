package com.c2yz.gato.roam

import org.junit.Assert.assertNotEquals
import android.graphics.Bitmap
import org.robolectric.annotation.GraphicsMode
import android.app.NotificationManager
import android.graphics.drawable.BitmapDrawable
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.c2yz.gato.Prefs
import com.c2yz.gato.Settings
import com.c2yz.gato.ShakeCounter
import com.c2yz.gato.purrSound
import android.app.Notification
import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Duration

/** The roaming service starts in the foreground, walks the cat for a while and stops cleanly. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RoamServiceTest {
    @Test fun startsWalksAndStops() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        Prefs.save(app, Settings(name = "Miso", roam = true, onboarded = true))
        RoamService.appVisible = false
        val controller = Robolectric.buildService(RoamService::class.java).create().startCommand(0, 1)
        val service = controller.get()
        assertTrue(shadowOf(service).isLastForegroundNotificationAttached || shadowOf(service).lastForegroundNotification != null)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(5))
        val nm = app.getSystemService(NotificationManager::class.java)
        assertEquals("roam", nm.getNotificationChannel("roam").id)
        // Gato in front hides it; leaving Gato brings it back. Neither may crash.
        RoamService.appVisible = true
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        RoamService.appVisible = false
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        controller.destroy()
    }

    @Test fun notificationHidesBringsBackAndStops() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        Prefs.save(app, Settings(name = "Miso", roam = true, onboarded = true))
        RoamService.appVisible = false
        val controller = Robolectric.buildService(RoamService::class.java).create().startCommand(0, 1)
        val service = controller.get()
        fun title() = shadowOf(service).lastForegroundNotification.extras.getString(Notification.EXTRA_TITLE)
        fun actions() = shadowOf(service).lastForegroundNotification.actions.map { it.title.toString() }
        assertEquals("Miso is roaming", title())
        assertEquals(listOf("Hide", "Stop"), actions())

        service.onStartCommand(Intent(RoamService.ACTION_HIDE), 0, 2)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2))
        assertEquals("Miso is hiding", title())
        assertEquals(listOf("Bring it back", "Stop"), actions())

        service.onStartCommand(Intent(RoamService.ACTION_SHOW), 0, 3)
        assertEquals("Miso is roaming", title())

        service.onStartCommand(Intent(RoamService.ACTION_STOP), 0, 4)
        assertFalse(Prefs.load(app).roam)
        assertTrue(shadowOf(service).isStoppedBySelf)
        controller.destroy()
    }

    @Test fun notificationShowsYourOwnCatAndFollowsItsChanges() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val ginger = Settings(name = "Miso", roam = true, onboarded = true)
        Prefs.save(app, ginger)
        RoamService.appVisible = false
        val controller = Robolectric.buildService(RoamService::class.java).create().startCommand(0, 1)
        val service = controller.get()
        // Android may shrink the picture, so one spot of plain fur is compared.
        fun forehead(b: Bitmap) = b.getPixel(b.width * 42 / 100, b.height * 42 / 100)
        fun picture() = shadowOf(service).lastForegroundNotification.getLargeIcon().loadDrawable(app).let { (it as BitmapDrawable).bitmap }
        assertEquals(forehead(portrait(ginger.genes)), forehead(picture()))

        RoamService.appVisible = true
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        val changed = ginger.copy(name = "Coal", genes = ginger.genes.with("fur", "coal"))
        Prefs.save(app, changed)
        RoamService.appVisible = false
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        assertEquals("Coal is roaming", shadowOf(service).lastForegroundNotification.extras.getString(Notification.EXTRA_TITLE))
        assertEquals(forehead(portrait(changed.genes)), forehead(picture()))
        assertNotEquals(forehead(portrait(ginger.genes)), forehead(picture()))
        controller.destroy()
    }

    @Test fun outOfSightNothingRuns() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        Prefs.save(app, Settings(name = "Miso", roam = true, onboarded = true, roamSize = 10, cheer = true))
        RoamService.appVisible = false
        val controller = Robolectric.buildService(RoamService::class.java).create().startCommand(0, 1)
        val looper = shadowOf(Looper.getMainLooper())
        looper.idleFor(Duration.ofSeconds(302)) // past its first kind word
        controller.get().onStartCommand(Intent(RoamService.ACTION_HIDE), 0, 2)
        looper.idleFor(Duration.ofSeconds(5))
        assertEquals(Duration.ZERO, looper.nextScheduledTaskTime)
        controller.get().onStartCommand(Intent(RoamService.ACTION_SHOW), 0, 3)
        assertTrue(looper.nextScheduledTaskTime > Duration.ZERO)
        controller.destroy()
    }

    @Test fun aThrownCatTurnsOnceAndLandsOnItsFeetOnScreen() {
        for (vx in listOf(-6000f, -500f, 3000f)) for (vy in listOf(-3000f, 0f, 6000f)) {
            val f = Fall(400f, 900f, vx, vy, gravity = 8000f, floor = 200f, right = 800f, top = 2000f)
            var frames = 0
            while (!f.step(1 / 60f)) { frames++; assertTrue(f.x in 0f..800f && f.y in 200f..2000f && frames < 600) }
            assertEquals(200f, f.y)
        }
    }

    @Test fun onlyRepeatedHardJoltsAreAShake() {
        val s = ShakeCounter()
        assertFalse(s.feel(3f, 1000))
        assertFalse("one bump", s.feel(3f, 5000))
        assertFalse(s.feel(1.2f, 5150))
        assertFalse(s.feel(3f, 5200))
        assertTrue(s.feel(3f, 5400))
    }

    @Test fun thePurrIsQuietOffByDefaultAndLoopsWithoutAClick() {
        val p = purrSound()
        assertFalse(Settings().purrSound)
        assertTrue(p.maxOf { it.toInt() } in 3_000..5_500)
        assertTrue(kotlin.math.abs(p.first().toInt()) < 200 && kotlin.math.abs(p.last().toInt()) < 200)
        java.io.File("build/purr.raw").outputStream().use { o -> for (v in p) { o.write(v.toInt()); o.write(v.toInt() shr 8) } }
    }
}
