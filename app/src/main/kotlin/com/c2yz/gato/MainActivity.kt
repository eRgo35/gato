package com.c2yz.gato

import android.media.AudioManager
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.c2yz.gato.roam.RoamService
import com.c2yz.gato.ui.HomeScreen
import com.c2yz.gato.ui.OnboardingScreen
import com.c2yz.gato.ui.SettingsScreen
import com.c2yz.gato.ui.pop

class MainActivity : ComponentActivity() {
    private var settings by mutableStateOf(Settings())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        volumeControlStream = AudioManager.STREAM_MUSIC // the volume keys set how loud it purrs
        settings = Prefs.load(this)
        setContent {
            var inSettings by rememberSaveable { mutableStateOf(false) }
            val notify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { syncRoam() }
            val overlay = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
                update(settings.copy(roam = AndroidSettings.canDrawOverlays(this)))
                askNotifications(notify::launch)
            }
            val onRoam: (Boolean) -> Unit = { on ->
                if (on && !AndroidSettings.canDrawOverlays(this)) {
                    overlay.launch(Intent(AndroidSettings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                } else {
                    update(settings.copy(roam = on))
                    if (on) askNotifications(notify::launch)
                }
            }
            val s = settings
            val screen = when {
                !s.onboarded -> Screen.ONBOARDING
                inSettings -> Screen.SETTINGS
                else -> Screen.HOME
            }
            AnimatedContent(screen, transitionSpec = { moveBetween(initialState, targetState) }, label = "screen") {
                when (it) {
                    Screen.ONBOARDING -> OnboardingScreen(s, ::update, onRoam) { update(s.copy(onboarded = true)) }
                    Screen.SETTINGS -> {
                        BackHandler { inSettings = false }
                        SettingsScreen(s, ::update, onRoam) { inSettings = false }
                    }
                    Screen.HOME -> HomeScreen(s, onSettings = { inSettings = true })
                }
            }
        }
    }

    private enum class Screen { ONBOARDING, HOME, SETTINGS }

    /**
     * Settings slides in over home like a sheet of stickers and bounces to a stop; back slides it
     * away again. Leaving onboarding, home pops up from the middle.
     */
    private fun moveBetween(from: Screen, to: Screen): ContentTransform {
        val sheet = spring<IntOffset>(dampingRatio = 0.72f, stiffness = 420f)
        return when {
            to == Screen.SETTINGS ->
                slideInHorizontally(sheet) { it } togetherWith
                    (slideOutHorizontally(tween(260)) { -it / 4 } + fadeOut(tween(260), 0.6f))
            from == Screen.SETTINGS ->
                ((slideInHorizontally(tween(260)) { -it / 4 } + fadeIn(tween(260), 0.6f)) togetherWith
                    slideOutHorizontally(tween(240)) { it }).apply { targetContentZIndex = -1f }
            else ->
                (scaleIn(pop(), initialScale = 0.7f) + fadeIn(tween(160))) togetherWith
                    (scaleOut(tween(200), targetScale = 1.15f) + fadeOut(tween(200)))
        }
    }

    /** The roaming notification needs this on Android 13+; the cat works without it. */
    private fun askNotifications(launch: (String) -> Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun update(s: Settings) {
        val roamChanged = s.roam != settings.roam || s.onboarded != settings.onboarded
        settings = s
        Prefs.save(this, s)
        if (roamChanged) syncRoam()
    }

    override fun onStart() {
        super.onStart()
        RoamService.appVisible = true
        // Stop in the roaming notification may have turned roaming off while we were away.
        settings = Prefs.load(this)
        // The overlay permission can be revoked while we were away.
        if (settings.roam && !AndroidSettings.canDrawOverlays(this)) update(settings.copy(roam = false))
        syncRoam()
    }

    override fun onStop() {
        super.onStop()
        // The service sees this on its next tick and brings the cat out.
        RoamService.appVisible = false
    }

    /** Starts or stops the roaming cat to match the setting. Only called while the app is in front. */
    private fun syncRoam() {
        val intent = Intent(this, RoamService::class.java)
        if (settings.roam && settings.onboarded && AndroidSettings.canDrawOverlays(this)) {
            startForegroundService(intent)
        } else {
            stopService(intent)
        }
    }
}
