package com.c2yz.gato.roam

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.drawable.Icon
import android.content.pm.ServiceInfo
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.doOnLayout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.c2yz.gato.ui.Sticker
import com.c2yz.gato.ui.Type
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * The cat that walks along the bottom of the screen over other apps. It hides while Gato itself
 * is open, and a tap on it opens a small card of things to do.
 */
class RoamService : Service() {
    private lateinit var wm: WindowManager
    private val owner = OverlayOwner()
    private val handler = Handler(Looper.getMainLooper())
    private var settings by mutableStateOf(Settings())
    private var roam by mutableStateOf(Roam())
    private var catView: ComposeView? = null
    private var cardView: ComposeView? = null
    private var targetView: ComposeView? = null
    /** Hidden from the notification or by dropping it on the ×: it stays away until brought back. */
    private var hidden = false
    private var catScale by mutableFloatStateOf(1f)
    private var dragging by mutableStateOf(false)
    private var snapped by mutableStateOf(false)
    private lateinit var catParams: WindowManager.LayoutParams
    private var wasVisible = true
    private var cardClosedAt = 0L

    private val density get() = resources.displayMetrics.density
    private fun dp(v: Int) = (v * density).roundToInt()

    override fun onBind(intent: Intent?) = null

    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WindowManager::class.java)
        owner.start()
        settings = Prefs.load(this)
        addTarget()
        addCat()
        handler.post(tick)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        settings = Prefs.load(this)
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
        closeCard()
        val v = catView ?: return
        if (h) {
            v.visibility = View.GONE
        } else {
            // Back where it last sat, not on the ×.
            catScale = 1f
            catParams.x = dp(roam.x)
            catParams.y = dp(settings.roamY)
            wm.updateViewLayout(v, catParams)
            v.visibility = if (appVisible) View.GONE else View.VISIBLE
        }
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
        handler.removeCallbacks(tick)
        closeCard()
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
            .setSmallIcon(R.drawable.ic_launcher_foreground)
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
        return Notification.Action.Builder(Icon.createWithResource(this, R.drawable.ic_launcher_foreground), getString(label), pi).build()
    }

    private val tick = object : Runnable {
        override fun run() {
            handler.postDelayed(this, TICK_MS)
            val visible = appVisible
            if (visible != wasVisible) {
                wasVisible = visible
                // Coming back out after the app: pick up a new name, coat or purr setting.
                if (!visible) settings = Prefs.load(this@RoamService)
                closeCard()
                catView?.visibility = if (visible || hidden) View.GONE else View.VISIBLE
            }
            if (visible || hidden || !getSystemService(PowerManager::class.java).isInteractive) return
            roam = roam.step(Random.Default, widthDp() - CAT_W, settings.nature, settings.genes.move)
            if (!roam.dragging) place()
        }
    }

    private fun widthDp() = (resources.displayMetrics.widthPixels / density).toInt()

    private fun place() {
        val v = catView ?: return
        val x = dp(roam.x)
        if (catParams.x != x) {
            catParams.x = x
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
        catParams = overlayParams(dp(CAT_W), dp(CAT_H)).apply {
            x = dp(roam.x)
            y = dp(settings.roamY)
        }
        val v = ComposeView(this).apply {
            owner.attach(this)
            setContent {
                val scale by animateFloatAsState(catScale, if (catScale == 0f) tween(240) else pop(), label = "cat")
                PixelCat(
                    roam.pose, roam.frame, settings.genes, 3.dp, left = roam.left,
                    modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale; alpha = scale.coerceIn(0f, 1f) },
                )
            }
            contentDescription = getString(R.string.poke, settings.displayName(getString(R.string.default_name)))
            visibility = if (appVisible) View.GONE else View.VISIBLE
        }
        wasVisible = appVisible
        val slop = ViewConfiguration.get(this).scaledTouchSlop
        var downX = 0f; var downY = 0f; var startX = 0; var startY = 0; var moved = false
        v.setOnTouchListener { view, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX; downY = e.rawY; startX = catParams.x; startY = catParams.y; moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = downY - e.rawY // y counts up from the bottom
                    if (!moved && abs(dx) + abs(dy) > slop) {
                        moved = true
                        closeCard()
                        roam = roam.copy(dragging = true)
                        dragging = true
                        targetView?.visibility = View.VISIBLE
                    }
                    if (moved) {
                        val m = resources.displayMetrics
                        val x = (startX + dx.roundToInt()).coerceIn(0, m.widthPixels - dp(CAT_W))
                        val y = (startY + dy.roundToInt()).coerceIn(0, m.heightPixels - dp(CAT_H))
                        // Close enough to the × and the cat snaps onto it, shrunk, ready to go.
                        val tx = m.widthPixels / 2f
                        val ty = dp(TARGET_UP).toFloat()
                        snapped = hypot(x + dp(CAT_W) / 2f - tx, y + dp(CAT_H) / 2f - ty) < dp(SNAP)
                        catScale = if (snapped) 0.62f else 1f
                        catParams.x = if (snapped) (tx - dp(CAT_W) / 2f).roundToInt() else x
                        catParams.y = if (snapped) (ty - dp(CAT_H) / 2f).roundToInt() else y
                        wm.updateViewLayout(view, catParams)
                    }
                }
                MotionEvent.ACTION_UP -> {
                    if (moved) endDrag()
                    if (moved && snapped) {
                        snapped = false
                        roam = roam.copy(dragging = false)
                        puff()
                    } else if (moved) {
                        roam = roam.copy(dragging = false, x = (catParams.x / density).toInt()).react(Pose.SURPRISE, 12)
                        settings = settings.copy(roamY = (catParams.y / density).toInt())
                        Prefs.save(this, Prefs.load(this).copy(roamY = settings.roamY))
                    } else {
                        view.performClick()
                        if (cardView != null) closeCard()
                        else if (SystemClock.uptimeMillis() - cardClosedAt > 300) openCard()
                    }
                }
                MotionEvent.ACTION_CANCEL -> if (moved) {
                    endDrag()
                    roam = roam.copy(dragging = false)
                    if (snapped) { snapped = false; setHidden(false) }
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

    @SuppressLint("ClickableViewAccessibility")
    private fun openCard() {
        roam = roam.copy(menu = true)
        val m = resources.displayMetrics
        val cardW = dp(CARD_W)
        // In the lower half the card opens above it; near the top there is no room, so below it.
        val above = catParams.y + dp(CAT_H) / 2 < m.heightPixels / 2
        val params = overlayParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
        ).apply {
            // The window has a clear margin round the card, for its pop: the card itself lands where it did.
            x = (catParams.x + dp(CAT_W) / 2 - cardW / 2).coerceIn(0, (m.widthPixels - cardW).coerceAtLeast(0)) - dp(CARD_POP)
            // Below the cat the card needs its own height, known once laid out: until then the pop keeps it unseen.
            y = if (above) catParams.y + dp(CAT_H) + dp(4) - dp(CARD_POP) else catParams.y
        }
        val v = ComposeView(this).apply {
            owner.attach(this)
            setContent {
                RoamCard(
                    name = settings.displayName(getString(R.string.default_name)),
                    above = above,
                    onAct = ::act,
                    onHide = { setHidden(true); startForeground() },
                    onOpen = {
                        closeCard()
                        startActivity(Intent(this@RoamService, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    },
                )
            }
            setOnTouchListener { _, e ->
                if (e.actionMasked == MotionEvent.ACTION_OUTSIDE) { closeCard(); true } else false
            }
        }
        wm.addView(v, params)
        if (!above) v.doOnLayout {
            params.y = catParams.y - dp(4) + dp(CARD_POP) - it.height
            wm.updateViewLayout(it, params)
        }
        cardView = v
    }

    private fun closeCard() {
        cardView?.let {
            wm.removeView(it)
            cardClosedAt = SystemClock.uptimeMillis()
        }
        cardView = null
        if (roam.menu) roam = roam.copy(menu = false)
    }

    private fun act(p: Pose, ticks: Int) {
        closeCard()
        roam = roam.react(p, ticks)
    }

    companion object {
        /** Set by MainActivity: the cat stays out of sight while the app itself is on screen. */
        @Volatile var appVisible = false
        private const val CHANNEL = "roam"
        private const val CAT_W = 96
        private const val CAT_H = 84
        private const val TARGET_W = 180
        private const val TARGET_H = 180
        /** How far up from the bottom the middle of the × sits, and how near it must come to snap. */
        private const val TARGET_UP = 120
        private const val SNAP = 90
        const val ACTION_HIDE = "com.c2yz.gato.HIDE"
        const val ACTION_SHOW = "com.c2yz.gato.SHOW"
        const val ACTION_STOP = "com.c2yz.gato.STOP"
    }
}

/** The card that opens when you tap the roaming cat. It pops out of the cat: [above] it, the card grows upwards. */
@Composable
fun RoamCard(name: String, above: Boolean, onAct: (Pose, Int) -> Unit, onHide: () -> Unit, onOpen: () -> Unit) {
    val grow = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 550f)) }
    Sticker(
        Modifier
            .padding(CARD_POP.dp)
            .graphicsLayer {
                scaleX = grow.value; scaleY = grow.value
                alpha = ((grow.value - 0.6f) * 4f).coerceIn(0f, 1f)
                transformOrigin = TransformOrigin(0.5f, if (above) 1f else 0f)
            }
            .width(CARD_W.dp),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(name.uppercase(), style = Type.bubble.copy(fontSize = 20.sp), modifier = Modifier.padding(start = 4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                val m = Modifier.weight(1f)
                CardButton(Icons.pet, stringResource(R.string.act_pet), Ink.pet, m) { onAct(Pose.PET, 24) }
                CardButton(Icons.feed, stringResource(R.string.act_feed), Ink.feed, m) { onAct(Pose.EAT, 24) }
                CardButton(Icons.play, stringResource(R.string.act_play), Ink.play, m) { onAct(Pose.PLAY, 32) }
                CardButton(Icons.moon, stringResource(R.string.act_nap), Ink.nap, m) { onAct(Pose.SLEEP, 40) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                Sticker(
                    Modifier.weight(1f).height(46.dp), radius = 16.dp, depth = 3.dp,
                    onClick = onHide, contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LineIcon(Icons.hide, 18.dp)
                        Text(stringResource(R.string.act_hide), style = Type.button, modifier = Modifier.padding(start = 6.dp))
                    }
                }
                Sticker(
                    Modifier.weight(1.4f).height(46.dp), radius = 16.dp, depth = 3.dp, color = Ink.cta,
                    onClick = onOpen, contentAlignment = Alignment.Center,
                ) { Text(stringResource(R.string.open_gato), style = Type.button) }
            }
        }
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

@Composable
private fun CardButton(icon: ImageVector, label: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Sticker(
        modifier.height(64.dp), radius = 16.dp, depth = 3.dp, color = color, onClick = onClick,
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LineIcon(icon, 20.dp)
            BasicText(
                label, style = Type.button.copy(fontSize = 12.sp), maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 12.sp),
                modifier = Modifier.padding(horizontal = 3.dp),
            )
        }
    }
}

private const val CARD_W = 300
private const val CARD_POP = 16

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
