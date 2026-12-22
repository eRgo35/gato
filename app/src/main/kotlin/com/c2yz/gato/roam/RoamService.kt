package com.c2yz.gato.roam

import com.c2yz.gato.ui.cheerLine
import com.c2yz.gato.ui.SpeechBubble
import com.c2yz.gato.cat.Cheer
import com.c2yz.gato.cat.OWN
import android.content.IntentFilter
import android.content.Context
import android.content.BroadcastReceiver
import kotlin.math.sqrt
import com.c2yz.gato.cat.onFace
import com.c2yz.gato.cat.SNEEZE_TICKS
import com.c2yz.gato.cat.PURRING
import com.c2yz.gato.cat.Genes
import com.c2yz.gato.cat.Home
import com.c2yz.gato.cat.build
import com.c2yz.gato.cat.resolve
import com.c2yz.gato.cat.GRID_W
import com.c2yz.gato.cat.GRID_H
import com.c2yz.gato.cat.DIZZY_TICKS
import com.c2yz.gato.Senses
import com.c2yz.gato.Purr
import android.view.VelocityTracker
import android.view.Choreographer
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.drawable.Icon
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.c2yz.gato.MainActivity
import com.c2yz.gato.Prefs
import com.c2yz.gato.R
import com.c2yz.gato.Settings
import com.c2yz.gato.cat.Pose
import com.c2yz.gato.cat.Roam
import com.c2yz.gato.cat.TICK_MS
import com.c2yz.gato.ui.pop
import com.c2yz.gato.ui.Icons
import com.c2yz.gato.ui.Ink
import com.c2yz.gato.ui.LineIcon
import com.c2yz.gato.ui.PixelCat
import com.c2yz.gato.ui.Type
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * The cat that walks along the bottom of the screen over other apps. It hides while Gato itself
 * is open. It has no buttons: it answers to being tapped, held, dragged and thrown, to the phone being
 * shaken and to the charger.
 */
class RoamService : Service() {
    private lateinit var wm: WindowManager
    private val owner = OverlayOwner()
    private val handler = Handler(Looper.getMainLooper())
    private var settings by mutableStateOf(Settings())
    private var roam by mutableStateOf(Roam())
    private var catView: ComposeView? = null
    private var targetView: ComposeView? = null
    /** Hidden from the notification or by dropping it on the ×: it stays away until brought back. */
    private var hidden = false
    private var catScale by mutableFloatStateOf(1f)
    private var dragging by mutableStateOf(false)
    private var snapped by mutableStateOf(false)
    private lateinit var catParams: WindowManager.LayoutParams
    private var wasVisible = false
    private var catSpin by mutableFloatStateOf(0f)
    private var fall: Fall? = null
    private lateinit var purr: Purr
    private lateinit var senses: Senses
    private var purring = false

    /** The size of the cat's window in dp. */
    private val catW get() = (GRID_W * settings.roamCell).roundToInt()
    private val catH get() = (GRID_H * settings.roamCell).roundToInt()

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int) = (v * density).roundToInt()

    override fun onBind(intent: Intent?) = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WindowManager::class.java)
        owner.start()
        settings = Prefs.load(this)
        purr = Purr(this)
        senses = Senses(
            this,
            onShake = { if (!roam.dragging && !roam.flying) roam = roam.react(Pose.DIZZY, DIZZY_TICKS) },
            onCharger = { roam = roam.charger(it) },
        )
        addTarget()
        addCat()
        registerReceiver(screen, IntentFilter(Intent.ACTION_SCREEN_ON).apply { addAction(Intent.ACTION_SCREEN_OFF) })
        onAppVisible = { handler.post(::refresh) }
        refresh()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        settings = Prefs.load(this)
        resize()
        when (intent?.action) {
            ACTION_STOP -> {
                Prefs.save(this, settings.copy(roam = false))
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_HIDE -> setHidden(true)
            ACTION_SHOW -> setHidden(false)
        }
        startForeground()
        return START_STICKY
    }

    private fun setHidden(h: Boolean) {
        hidden = h
        stopFall()
        val v = catView ?: return
        if (!h) {
            // Back where it last sat, not on the ×.
            catScale = 1f
            roam = roam.copy(up = 0, upGoal = 0)
            catParams.x = dp(roam.x)
            catParams.y = dp(settings.roamY)
            wm.updateViewLayout(v, catParams)
        }
        refresh()
    }

    /** Dropped on the ×: a puff, then it is gone until the notification brings it back. */
    private fun puff() {
        catScale = 0f
        handler.postDelayed({
            if (catScale == 0f) {
                setHidden(true)
                startForeground()
            }
        }, 260)
    }

    override fun onDestroy() {
        onAppVisible = null
        unregisterReceiver(screen)
        handler.removeCallbacksAndMessages(null)
        stopFall()
        senses.stop()
        purr.stop()
        hush()
        catView?.let { wm.removeView(it) }
        catView = null
        targetView?.let { wm.removeView(it) }
        targetView = null
        owner.stop()
        super.onDestroy()
    }

    private fun startForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.roam_channel), NotificationManager.IMPORTANCE_LOW),
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val name = settings.displayName(getString(R.string.default_name))
        val n = Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setLargeIcon(portrait(settings.genes))
            .setContentTitle(getString(if (hidden) R.string.hiding else R.string.roaming, name))
            .setContentText(getString(if (hidden) R.string.hiding_sub else R.string.roaming_sub))
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(action(if (hidden) ACTION_SHOW else ACTION_HIDE, if (hidden) R.string.notif_back else R.string.notif_hide))
            .addAction(action(ACTION_STOP, R.string.notif_stop))
            .build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(1, n)
    }

    private fun action(what: String, label: Int): Notification.Action {
        val pi = PendingIntent.getService(
            this, what.hashCode(), Intent(this, RoamService::class.java).setAction(what), PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Action.Builder(Icon.createWithResource(this, R.drawable.ic_notification), getString(label), pi).build()
    }

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) = refresh()
    }
    private var walking = false
    private var bubble: ComposeView? = null
    private var bubbleRight = false
    private var cheer = Cheer(CHEER_FIRST, Random.nextInt(1000))

    /**
     * Something changed that decides whether the cat is out: Gato itself, the screen or the notification.
     * Out of sight nothing runs at all: no ticks, no motion sensor, no sound.
     */
    private fun refresh() {
        val visible = appVisible
        // Coming back out after the app: pick up a new name, coat, size or purr setting.
        if (wasVisible && !visible) {
            cheer = Cheer(roam.tick + CHEER_FIRST, Random.nextInt(1000))
            val now = Prefs.load(this)
            if (now != settings) {
                settings = now
                resize()
                startForeground()
            }
        }
        wasVisible = visible
        catView?.visibility = if (visible || hidden) View.GONE else View.VISIBLE
        val out = !visible && !hidden && getSystemService(PowerManager::class.java).isInteractive
        if (out == walking) return
        walking = out
        if (out) {
            senses.start()
            handler.post(tick)
        } else {
            handler.removeCallbacks(tick)
            senses.stop()
            purrAlong(false)
            hush()
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            handler.postDelayed(this, TICK_MS)
            purrAlong(roam.pose in PURRING)
            // It climbs at most a third of the way up the screen.
            val heightDp = (resources.displayMetrics.heightPixels / density).toInt()
            val room = (heightDp - catH - settings.roamY).coerceIn(0, heightDp / 3)
            roam = roam.step(Random.Default, widthDp() - catW, settings.nature, settings.genes.move, room)
            if (!roam.dragging && !roam.flying) place()
            cheer()
        }
    }

    /** As it comes out, and every five minutes, it says something encouraging for a few seconds; a tap sends the bubble away. */
    private fun cheer() {
        if (settings.cheer) cheer = cheer.step(roam.tick, CHEER_EVERY, roam.pose in OWN)
        val n = cheer.line(roam.tick, roam.pose in OWN) ?: return hush()
        if (bubble == null) {
            val line = cheerLine(this, n)
            bubbleRight = roam.x + catW / 2 > widthDp() / 2
            bubble = ComposeView(this).apply {
                owner.attach(this)
                setContent { SpeechBubble(line, tailRight = bubbleRight) }
                setOnClickListener { cheer = cheer.copy(until = 0); hush() }
                addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> handler.post(::placeBubble) }
                wm.addView(this, overlayParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT).at(this))
            }
        }
        placeBubble()
    }

    /** Over the cat's ear, on the side where the screen has room for it. */
    private fun WindowManager.LayoutParams.at(v: View) = apply {
        val middle = catParams.x + dp(catW) / 2
        x = (if (bubbleRight) middle - v.width else middle).coerceIn(0, (resources.displayMetrics.widthPixels - v.width).coerceAtLeast(0))
        // The top quarter of the sprite is empty.
        y = catParams.y + dp(catH) * 3 / 4
        // Until it has been measured it would show in the wrong place.
        alpha = if (v.width == 0) 0f else 1f
    }

    private fun placeBubble() {
        val v = bubble ?: return
        val p = v.layoutParams as WindowManager.LayoutParams
        val x = p.x; val y = p.y; val alpha = p.alpha
        p.at(v)
        if (p.x != x || p.y != y || p.alpha != alpha) wm.updateViewLayout(v, p)
    }

    private fun hush() {
        bubble?.let { wm.removeView(it) }
        bubble = null
    }

    /** Gives the cat's window the size from Settings. */
    private fun resize() {
        val v = catView ?: return
        if (catParams.width == dp(catW)) return
        catParams.width = dp(catW)
        catParams.height = dp(catH)
        wm.updateViewLayout(v, catParams)
    }

    /** Let go in the air: it walks down (or up) to its line from here. */
    private fun fromHere() = roam.copy(
        x = (catParams.x / density).toInt(), up = (catParams.y / density).toInt() - settings.roamY, upGoal = 0,
    )

    private fun purrAlong(on: Boolean) {
        if (on && !purring && settings.purrSound) purr.start()
        if (!on && purring) purr.stop()
        purring = on
        if (on && settings.purr && roam.tick % 4 == 0) purr.beat()
    }

    private fun widthDp() = (resources.displayMetrics.widthPixels / density).toInt()

    private fun place() {
        val v = catView ?: return
        val x = dp(roam.x)
        val y = dp(settings.roamY + roam.up)
        if (catParams.x != x || catParams.y != y) {
            catParams.x = x
            catParams.y = y
            wm.updateViewLayout(v, catParams)
        }
    }

    private fun overlayParams(w: Int, h: Int, extra: Int = 0) = WindowManager.LayoutParams(
        w, h,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or extra,
        PixelFormat.TRANSLUCENT,
    ).apply { gravity = Gravity.BOTTOM or Gravity.START }

    @SuppressLint("ClickableViewAccessibility")
    private fun addCat() {
        catParams = overlayParams(dp(catW), dp(catH)).apply {
            x = dp(roam.x)
            y = dp(settings.roamY)
        }
        val v = ComposeView(this).apply {
            owner.attach(this)
            setContent {
                val scale by animateFloatAsState(catScale, if (catScale == 0f) tween(240) else pop(), label = "cat")
                PixelCat(
                    roam.pose, roam.frame, settings.genes, settings.roamCell.dp,
                    // Mirrored, its Zs would be backwards.
                    left = roam.left && roam.pose != Pose.SLEEP,
                    modifier = Modifier.graphicsLayer {
                        scaleX = scale; scaleY = scale; alpha = scale.coerceIn(0f, 1f); rotationZ = catSpin
                    },
                )
            }
            contentDescription = getString(R.string.poke, settings.displayName(getString(R.string.default_name)))
        }
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var downX = 0f; var downY = 0f; var startX = 0; var startY = 0; var moved = false
        var held = false; var tapped = 0L; var touchX = 0f; var touchY = 0f
        val speed = VelocityTracker.obtain()
        val hold = Runnable {
            held = true
            // Touch positions inside the cat's own window, turned into cells of the sprite.
            val x = touchX / dp(catW) * GRID_W
            roam = roam.react(if (onFace(x, touchY / dp(catH) * GRID_H)) Pose.SLOWBLINK else Pose.KNEAD, Home.FOREVER)
        }
        v.setOnTouchListener { view, e ->
            // Measured on the screen: the window itself moves along with the finger.
            val onScreen = MotionEvent.obtain(e).apply { setLocation(e.rawX, e.rawY) }
            if (e.actionMasked == MotionEvent.ACTION_DOWN) speed.clear()
            speed.addMovement(onScreen)
            onScreen.recycle()
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    stopFall() // caught in the air
                    held = false; touchX = e.x; touchY = e.y
                    handler.postDelayed(hold, ViewConfiguration.getLongPressTimeout().toLong())
                    downX = e.rawX; downY = e.rawY; startX = catParams.x; startY = catParams.y; moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = downY - e.rawY // y counts up from the bottom
                    if (!moved && abs(dx) + abs(dy) > slop) {
                        moved = true
                        handler.removeCallbacks(hold)
                        roam = roam.copy(dragging = true, busy = null)
                        dragging = true
                        targetView?.visibility = View.VISIBLE
                    }
                    if (moved) {
                        val m = resources.displayMetrics
                        val x = (startX + dx.roundToInt()).coerceIn(0, m.widthPixels - dp(catW))
                        val y = (startY + dy.roundToInt()).coerceIn(0, m.heightPixels - dp(catH))
                        // Close enough to the × and the cat snaps onto it, shrunk, ready to go.
                        val tx = m.widthPixels / 2f
                        val ty = dp(TARGET_UP).toFloat()
                        snapped = hypot(x + dp(catW) / 2f - tx, y + dp(catH) / 2f - ty) < dp(SNAP)
                        catScale = if (snapped) 0.62f else 1f
                        catParams.x = if (snapped) (tx - dp(catW) / 2f).roundToInt() else x
                        catParams.y = if (snapped) (ty - dp(catH) / 2f).roundToInt() else y
                        wm.updateViewLayout(view, catParams)
                    }
                }
                MotionEvent.ACTION_UP -> {
                    handler.removeCallbacks(hold)
                    if (moved) endDrag()
                    speed.computeCurrentVelocity(1000)
                    val vx = speed.xVelocity; val vy = -speed.yVelocity
                    if (moved && snapped) {
                        snapped = false
                        roam = roam.copy(dragging = false)
                        puff()
                    } else if (moved && hypot(vx, vy) > dp(FLING) && ValueAnimator.areAnimatorsEnabled()) {
                        throwCat(vx, vy)
                    } else if (moved) {
                        settings = settings.copy(roamY = (catParams.y / density).toInt())
                        roam = fromHere().copy(dragging = false).react(Pose.SURPRISE, 12)
                        Prefs.save(this, Prefs.load(this).copy(roamY = settings.roamY))
                    } else {
                        view.performClick()
                        val now = SystemClock.uptimeMillis()
                        if (held) roam = roam.release()
                        // The first tap answers at once; a quick second one turns it into a boop.
                        else if (now - tapped < 300) { tapped = 0; roam = roam.react(Pose.SNEEZE, SNEEZE_TICKS) }
                        else {
                            tapped = now
                            roam = roam.copy(dir = if (e.x < view.width / 2) -1 else 1).react(Pose.BUMP, settings.nature.petTicks)
                        }
                    }
                }
                MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(hold)
                    roam = roam.release()
                    if (moved) {
                        endDrag()
                        roam = fromHere().copy(dragging = false)
                        if (snapped) { snapped = false; setHidden(false) }
                    }
                }
            }
            true
        }
        wm.addView(v, catParams)
        catView = v
    }

    private fun endDrag() {
        dragging = false
        targetView?.visibility = View.GONE
    }

    /** The × the cat can be dropped on to hide. Added before the cat, so the cat is drawn on top. */
    private fun addTarget() {
        val params = overlayParams(
            dp(TARGET_W), dp(TARGET_H), WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
        ).apply {
            x = (resources.displayMetrics.widthPixels - dp(TARGET_W)) / 2
            y = dp(TARGET_UP) - dp(TARGET_H) / 2
        }
        val v = ComposeView(this).apply {
            owner.attach(this)
            setContent { HideTarget(dragging, snapped) }
            visibility = View.GONE
        }
        wm.addView(v, params)
        targetView = v
    }

    /** Thrown at [vx], [vy] px/s (up is positive): it turns over once in the air and lands on its feet where it walks. */
    private fun throwCat(vx: Float, vy: Float) {
        val m = resources.displayMetrics
        val floor = dp(settings.roamY).coerceAtMost(m.heightPixels - dp(catH))
        roam = roam.copy(dragging = false, flying = true, dir = if (vx < 0) -1 else 1)
        val f = Fall(
            catParams.x.toFloat(), catParams.y.toFloat(), vx.coerceIn(-dp(MAX_THROW).toFloat(), dp(MAX_THROW).toFloat()),
            vy.coerceIn(-dp(MAX_THROW).toFloat(), dp(MAX_THROW).toFloat()), dp(GRAVITY).toFloat(),
            floor.toFloat(), (m.widthPixels - dp(catW)).toFloat(), (m.heightPixels - dp(catH)).toFloat(),
        )
        fall = f
        catScale = 0.85f // room to turn inside its own window
        var last = 0L
        Choreographer.getInstance().postFrameCallback(object : Choreographer.FrameCallback {
            override fun doFrame(now: Long) {
                if (fall !== f) return
                val landed = f.step(if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.05f))
                last = now
                catParams.x = f.x.roundToInt(); catParams.y = f.y.roundToInt()
                catSpin = f.spin
                catView?.let { wm.updateViewLayout(it, catParams) }
                if (landed) { stopFall(); roam = roam.react(Pose.LAND, 14) }
                else Choreographer.getInstance().postFrameCallback(this)
            }
        })
    }

    private fun stopFall() {
        if (fall == null) return
        fall = null
        catSpin = 0f
        catScale = 1f
        roam = fromHere().copy(flying = false)
    }

    companion object {
        /** Set by MainActivity: the cat stays out of sight while the app itself is on screen. */
        var appVisible = false
            set(v) { field = v; onAppVisible?.invoke() }
        private var onAppVisible: (() -> Unit)? = null
        private const val CHANNEL = "roam"
        /** Three seconds, then five minutes, in ticks. */
        private const val CHEER_FIRST = 24
        private const val CHEER_EVERY = 2400
        private const val TARGET_W = 180
        private const val TARGET_H = 180
        /** How far up from the bottom the middle of the × sits, and how near it must come to snap. */
        private const val TARGET_UP = 120
        private const val SNAP = 90
        /** In dp: how fast a throw must be, how fast it may be, and how it falls. */
        private const val FLING = 900
        private const val MAX_THROW = 2200
        private const val GRAVITY = 3200
        const val ACTION_HIDE = "com.c2yz.gato.HIDE"
        const val ACTION_SHOW = "com.c2yz.gato.SHOW"
        const val ACTION_STOP = "com.c2yz.gato.STOP"
    }
}

/** A thrown cat, in px with y up: it bounces softly off the sides and turns over exactly once before [floor]. */
class Fall(
    var x: Float, var y: Float, private var vx: Float, private var vy: Float, private val gravity: Float,
    private val floor: Float, private val right: Float, private val top: Float,
) {
    private var time = 0f
    private val turn = if (vx < 0) -360f else 360f
    private val flight = (vy + sqrt((vy * vy + 2 * gravity * (y - floor)).coerceAtLeast(0f))) / gravity

    val spin get() = if (flight <= 0f) 0f else turn * (time / flight).coerceIn(0f, 1f)

    /** Moves it on by [dt] seconds; true once it stands on the floor. */
    fun step(dt: Float): Boolean {
        time += dt
        vy -= gravity * dt
        x += vx * dt; y += vy * dt
        if (x < 0f || x > right) { x = x.coerceIn(0f, right); vx *= -0.5f }
        if (y > top) { y = top; vy = 0f }
        if (y > floor || vy > 0) return false
        y = floor
        return true
    }
}

/** The round × the cat is dropped on to hide. It pops in while the cat is dragged and swells when the cat is over it. */
@Composable
fun HideTarget(shown: Boolean, snapped: Boolean) {
    val grow by animateFloatAsState(if (!shown) 0f else if (snapped) 1.25f else 1f, pop(), label = "target")
    Column(
        Modifier.fillMaxWidth().graphicsLayer { alpha = grow.coerceIn(0f, 1f) },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.height(52.dp))
        Box(
            Modifier.size(76.dp)
                .graphicsLayer { scaleX = grow; scaleY = grow }
                .background(if (snapped) Ink.cta else Color.White, CircleShape)
                .border(3.dp, Ink.ink, CircleShape),
            contentAlignment = Alignment.Center,
        ) { LineIcon(Icons.close, 30.dp) }
        Text(
            stringResource(if (snapped) R.string.hide_let_go else R.string.hide_target),
            style = Type.button,
            modifier = Modifier.padding(top = 14.dp).background(Color.White, RoundedCornerShape(10.dp))
                .border(2.dp, Ink.ink, RoundedCornerShape(10.dp)).padding(horizontal = 8.dp),
        )
    }
}

/** What a ComposeView needs to live in a window that has no activity. */
private class OverlayOwner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
    private val registry = LifecycleRegistry(this)
    private val saved = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry
    override val viewModelStore = ViewModelStore()

    fun start() {
        saved.performRestore(null)
        registry.currentState = Lifecycle.State.RESUMED
    }

    fun stop() {
        registry.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
    }

    fun attach(v: View) {
        v.setViewTreeLifecycleOwner(this)
        v.setViewTreeSavedStateRegistryOwner(this)
        v.setViewTreeViewModelStoreOwner(this)
    }
}

/** The user's own cat on the app's yellow, for the notification. */
internal fun portrait(genes: Genes): Bitmap {
    val cat = build(Pose.IDLE, 0, resolve(genes))
    val left = cat.minOf { it.x }; val right = cat.maxOf { it.x + it.w }
    val top = cat.minOf { it.y }; val bottom = cat.maxOf { it.y + it.h }
    val cell = 6
    val side = (maxOf(right - left, bottom - top) + 4) * cell
    val dx = (side - (right - left) * cell) / 2 - left * cell
    val dy = (side - (bottom - top) * cell) / 2 - top * cell
    val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(0xFFFFCF3F.toInt())
    val paint = Paint()
    for (r in cat) {
        paint.color = r.color.toInt()
        canvas.drawRect((dx + r.x * cell).toFloat(), (dy + r.y * cell).toFloat(), (dx + (r.x + r.w) * cell).toFloat(), (dy + (r.y + r.h) * cell).toFloat(), paint)
    }
    return bitmap
}
