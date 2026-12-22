package com.c2yz.gato

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.BatteryManager
import kotlin.math.sqrt

/** What the cat feels of the phone itself: being shaken and being put on the charger. Needs no permission. */
class Senses(private val ctx: Context, private val onShake: () -> Unit, private val onCharger: (Boolean) -> Unit) {
    private val sensors = ctx.getSystemService(SensorManager::class.java)
    private val shake = ShakeCounter()
    private var charging: Boolean? = null
    private var on = false

    private val motion = object : SensorEventListener {
        override fun onSensorChanged(e: SensorEvent) {
            val g = sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2]) / SensorManager.GRAVITY_EARTH
            if (shake.feel(g, e.timestamp / 1_000_000)) onShake()
        }
        override fun onAccuracyChanged(s: Sensor?, accuracy: Int) {}
    }
    private val battery = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            val now = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
            if (now != charging) { charging = now; onCharger(now) }
        }
    }

    /** It hears at once whether the phone is on the charger, then of every change. */
    fun start() {
        if (on) return
        on = true
        charging = null
        ctx.registerReceiver(battery, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        sensors?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { 
            // Where the hardware can, readings are handed over twice a second instead of waking the app for each.
            sensors.registerListener(motion, it, SensorManager.SENSOR_DELAY_UI, 500_000)
         }
    }

    fun stop() {
        if (!on) return
        on = false
        ctx.unregisterReceiver(battery)
        sensors?.unregisterListener(motion)
    }
}

/** Three hard jolts within a second are a shake; one bump of the table is not. */
class ShakeCounter {
    private var jolts = 0
    private var first = 0L
    private var last = 0L

    /** [g] is the force in units of gravity at [ms]. True once per shake. */
    fun feel(g: Float, ms: Long): Boolean {
        if (g < 2.2f || ms - last < 100) return false
        last = ms
        if (jolts == 0 || ms - first > 1000) { jolts = 1; first = ms; return false }
        if (++jolts < 3) return false
        jolts = 0
        return true
    }
}
