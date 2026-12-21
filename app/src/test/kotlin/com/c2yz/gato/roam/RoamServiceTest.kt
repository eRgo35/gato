package com.c2yz.gato.roam

import android.app.NotificationManager
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.c2yz.gato.Prefs
import com.c2yz.gato.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Duration

/** The roaming service starts in the foreground, walks her for a while and stops cleanly. */
@RunWith(RobolectricTestRunner::class)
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
        // Gato in front hides her; leaving it brings her back. Neither may crash.
        RoamService.appVisible = true
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        RoamService.appVisible = false
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        controller.destroy()
    }
}
