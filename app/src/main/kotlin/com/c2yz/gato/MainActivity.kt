package com.c2yz.gato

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

class MainActivity : ComponentActivity() {
    private var settings by mutableStateOf(Settings())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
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
            when {
                !s.onboarded -> OnboardingScreen(s, ::update, onRoam) { update(s.copy(onboarded = true)) }
                inSettings -> {
                    BackHandler { inSettings = false }
                    SettingsScreen(s, ::update, onRoam) { inSettings = false }
                }
                else -> HomeScreen(s, onSettings = { inSettings = true })
            }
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
