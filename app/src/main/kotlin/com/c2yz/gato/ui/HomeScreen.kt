package com.c2yz.gato.ui

import java.time.LocalTime
import android.content.Context
import com.c2yz.gato.cat.cheerAt
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.geometry.Size
import com.c2yz.gato.cat.onFace
import com.c2yz.gato.cat.PURRING
import com.c2yz.gato.Senses
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.c2yz.gato.Purr
import com.c2yz.gato.R
import com.c2yz.gato.Settings
import com.c2yz.gato.cat.Act
import com.c2yz.gato.cat.GRID_H
import com.c2yz.gato.cat.GRID_W
import com.c2yz.gato.cat.Home
import com.c2yz.gato.cat.Pose
import com.c2yz.gato.cat.TICK_MS
import com.c2yz.gato.cat.spec
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun HomeScreen(settings: Settings, onSettings: () -> Unit, start: Home = Home()) {
    var home by remember { mutableStateOf(start) }
    // How far up from its usual place there is room to walk, in dp; the stage knows once it is laid out.
    var room by remember { mutableIntStateOf(0) }
    val still = reducedMotion()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val context = LocalContext.current
    val purr = remember { Purr(context) }
    val name = settings.displayName(stringResource(R.string.default_name))

    // Nap floods the screen with night from the nap button; wake pulls it back in.
    val night by animateFloatAsState(if (home.night) 1f else 0f, tween(650), label = "night")

    BoxWithConstraints(Modifier.fillMaxSize().paper(night)) {
        // One grid cell: 10 dp on a normal phone, smaller on narrow ones.
        val px = minOf(10.dp, (maxWidth - 48.dp) / GRID_W)
        val catW = px * GRID_W
        val catH = px * GRID_H
        // How far it walks from the centre: its tail (2 cells in from the sprite's edge) stays on screen.
        val reach = ((maxWidth - catW) / 2 + px * 2).value.toInt().coerceAtLeast(0) / 10 * 10

        LaunchedEffect(lifecycle, reach, still, settings.nature, settings.genes.move) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                val random = Random.Default
                // It feels the phone only while it is on screen.
                val senses = Senses(context, onShake = { home = home.shake() }, onCharger = { home = home.charger(it) })
                senses.start()
                try { while (true) {
                    delay(TICK_MS)
                    home = home.step(random, reach, room, wander = !still, nature = settings.nature, signature = settings.genes.move)
                } } finally { senses.stop() }
            }
        }
        val petting = home.pose in PURRING && (settings.purr || settings.purrSound)
        LaunchedEffect(petting, lifecycle) {
            if (petting) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                if (settings.purrSound) purr.start()
                try { while (true) { if (settings.purr) purr.beat(); delay(Purr.PERIOD_MS) } } finally { purr.stop() }
            }
        }

        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 22.dp, end = 18.dp, top = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    name.uppercase(), style = fitted(listOf(name.uppercase()), Type.title, this@BoxWithConstraints.maxWidth - 100.dp).copy(color = lerp(Ink.ink, Color.White, ((night - 0.8f) * 5f).coerceIn(0f, 1f))),
                    maxLines = 1, modifier = Modifier.weight(1f),
                )
                Sticker(
                    Modifier.size(52.dp), radius = 16.dp, depth = 3.dp,
                    onClick = onSettings, label = stringResource(R.string.settings),
                    contentAlignment = Alignment.Center,
                ) { LineIcon(Icons.menu, 22.dp) }
            }

            CatStage(
                home = home, night = night, settings = settings, name = name, px = px, catW = catW, catH = catH,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                onTap = { home = home.tap(it, settings.nature.petTicks) },
                onBoop = { home = home.boop() },
                onHold = { home = home.hold(it) },
                onRelease = { home = home.release() },
                onStroke = { home = home.stroke() },
                onDot = { x, y -> home = home.moveDot(x, y) },
                onRoom = { room = it },
            )

            val buttons = listOf(
                Triple(Act.PET, Icons.pet, R.string.act_pet),
                Triple(Act.FEED, Icons.feed, R.string.act_feed),
                Triple(Act.PLAY, Icons.play, R.string.act_play),
            )
            val labels = listOf(R.string.act_pet, R.string.act_feed, R.string.act_play, R.string.act_nap, R.string.act_wake).map { stringResource(it) }
            val labelStyle = fitted(labels, Type.button, (this@BoxWithConstraints.maxWidth - 46.dp) / 4 - 20.dp)
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for ((act, icon, label) in buttons) {
                    ActionButton(
                        icon, stringResource(label), labelStyle, actColor(act), on = home.act == act && !home.night,
                        modifier = Modifier.weight(1f),
                    ) { home = home.press(act, settings.nature.petTicks) }
                }
                ActionButton(
                    if (home.night) Icons.sun else Icons.moon,
                    stringResource(if (home.night) R.string.act_wake else R.string.act_nap), labelStyle,
                    Ink.nap, on = home.night, modifier = Modifier.weight(1f),
                ) { home = home.toggleNight() }
            }
        }
    }
}

private fun actColor(a: Act) = when (a) {
    Act.PET -> Ink.pet
    Act.FEED -> Ink.feed
    Act.PLAY -> Ink.play
    Act.NONE -> Color.White
}

@Composable
private fun ActionButton(icon: ImageVector, label: String, labelStyle: TextStyle, color: Color, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Sticker(
        modifier.height(96.dp), selected = on, selectedColor = color, onClick = onClick,
        contentAlignment = Alignment.Center,
    ) {
        // Switched on, the icon hops and wiggles.
        val hop = remember { Animatable(0f) }
        LaunchedEffect(on) {
            if (on) { hop.snapTo(1f); hop.animateTo(0f, spring(dampingRatio = 0.25f, stiffness = 300f)) }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.graphicsLayer {
                translationY = -10.dp.toPx() * hop.value
                rotationZ = -14f * hop.value
            }) { LineIcon(icon, 28.dp) }
            Text(label, style = labelStyle, maxLines = 1, softWrap = false)
        }
    }
}

/** The middle of the screen: the cat, its speech bubble, the hint and, in PLAY, the red dot. */
@Composable
private fun CatStage(
    home: Home, night: Float, settings: Settings, name: String,
    px: Dp, catW: Dp, catH: Dp,
    modifier: Modifier, onTap: (Boolean) -> Unit, onBoop: () -> Unit, onHold: (Boolean) -> Unit, onRelease: () -> Unit,
    onStroke: () -> Unit, onDot: (Int, Int) -> Unit, onRoom: (Int) -> Unit,
) {
    val pose = home.pose
    val density = LocalDensity.current
    val tap by rememberUpdatedState(onTap)
    val boop by rememberUpdatedState(onBoop)
    val hold by rememberUpdatedState(onHold)
    val release by rememberUpdatedState(onRelease)
    val stroke by rememberUpdatedState(onStroke)
    val pokeLabel = stringResource(R.string.poke, name)
    val still = reducedMotion()

    BoxWithConstraints(modifier) {
        val floor = ((maxHeight - catH) * 0.55f).coerceAtLeast(56.dp)
        SideEffect { onRoom((floor - 56.dp).value.toInt().coerceIn(0, 160) / 10 * 10) }
        val catTop = floor - home.y.dp
        val catLeft = (maxWidth - catW) / 2 + home.x.dp

        Box(
            Modifier
                .offset(catLeft, catTop)
                .semantics {
                    contentDescription = pokeLabel
                    onClick { tap(false); true }
                }
                .pointerInput(Unit) {
                    var tapped = 0L
                    detectTapGestures(
                        onPress = { tryAwaitRelease(); release() },
                        onLongPress = { hold(onFace(it.x / size.width * GRID_W, it.y / size.height * GRID_H)) },
                        // The first tap answers at once; a quick second one turns it into a boop.
                        onTap = {
                            val now = SystemClock.uptimeMillis()
                            if (now - tapped < 300) { tapped = 0; boop() } else { tapped = now; tap(it.x < size.width / 2) }
                        },
                    )
                }
                .pointerInput(Unit) { detectDragGestures { change, _ -> change.consume(); stroke() } },
        ) {
            PixelCat(pose, home.frame, settings.genes, px, left = (home.walking || pose == Pose.BUMP) && home.left, toyDot = false)
        }

        // Walking it says nothing; asleep the sprite draws its own Zs. Drawn over the cat.
        // The bubble pops out from its tail, and pops again when it says something new.
        val firstCheer = remember { Random.nextInt(1000) }
        val cheer = if (settings.cheer) cheerAt(home.tick, CHEER_FIRST, CHEER_EVERY, pose) else null
        val say = if (cheer != null) cheerLine(LocalContext.current, firstCheer + cheer) else sayFor(pose)?.let { stringResource(it) }
        AnimatedContent(
            say,
            transitionSpec = {
                val tail = TransformOrigin(0.1f, 1f)
                (scaleIn(pop(), initialScale = 0.2f, transformOrigin = tail) + fadeIn(tween(90))) togetherWith
                    (scaleOut(tween(110), targetScale = 0.5f, transformOrigin = tail) + fadeOut(tween(110))) using
                    SizeTransform(clip = false)
            },
            // Asleep it speaks from the other ear, clear of the Zs. A wide bubble moves left until all of it is on screen.
            modifier = Modifier.layout { measurable, limits ->
                val p = measurable.measure(limits)
                val x = (catLeft + catW * if (pose == Pose.SLEEP) 0.16f else 0.53f).roundToPx().coerceAtMost(limits.maxWidth - p.width - 8.dp.roundToPx())
                layout(p.width, p.height) { p.place(x, 0) }
            }.offset(
                // The sprite's top rows are empty headroom: the tail lands by its ear.
                // When it jumps, the bubble goes up with it.
                y = catTop + px * (9 + if ((pose == Pose.PLAY || pose == Pose.POUNCE) && !still) spec(pose, home.frame).dy else 0) - 60.dp,
            ),
            label = "bubble",
        ) { text -> if (text != null) SpeechBubble(text) }

        // A new hint bounces up in as the old one drops away.
        AnimatedContent(
            if (pose == Pose.IDLE) IDLE_HINTS[home.tick / 200 % IDLE_HINTS.size] else hintFor(pose, home.night),
            transitionSpec = {
                (slideInVertically(pop()) { it / 2 } + fadeIn(tween(150))) togetherWith
                    (slideOutVertically(tween(120)) { -it / 3 } + fadeOut(tween(120)))
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp).offset(y = floor + catH + 14.dp),
            label = "hint",
        ) { res ->
            Text(
                stringResource(res),
                style = Type.body.copy(color = lerp(Ink.ink, Ink.nightText, ((night - 0.4f) * 5f).coerceIn(0f, 1f)), textAlign = TextAlign.Center),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (home.act == Act.PLAY) {
            // The dot starts in front of its nose; the cat chases it wherever it is dragged.
            var dotX by remember { mutableFloatStateOf(Float.NaN) }
            var dotY by remember { mutableFloatStateOf(Float.NaN) }
            val centre = with(density) { (maxWidth / 2).toPx() }
            if (dotX.isNaN()) {
                with(density) {
                    dotX = (catLeft + catW + 12.dp).toPx().coerceAtMost((maxWidth - 56.dp).toPx())
                    dotY = (catTop + px * 24).toPx()
                }
            }
            val nose = with(density) { (catW * 0.3f).toPx() }
            val stageW = with(density) { maxWidth.toPx() }
            val stageH = with(density) { maxHeight.toPx() }
            val edge = with(density) { 24.dp.toPx() }
            // The finger may be anywhere on the stage: the dot jumps to just above it, where it can be seen.
            Box(
                Modifier.fillMaxSize().systemGestureExclusion().pointerInput(Unit) {
                    awaitEachGesture {
                        var at: Offset? = awaitFirstDown().position
                        while (at != null) {
                            dotX = at.x.coerceIn(edge, stageW - edge)
                            dotY = (at.y - 36.dp.toPx()).coerceIn(edge, stageH - edge)
                            onDot((dotX - centre - nose).toDp().value.roundToInt(), (floor + px * 24 - dotY.toDp()).value.roundToInt())
                            val change = awaitPointerEvent().changes.first()
                            change.consume()
                            at = if (change.pressed) change.position else null
                        }
                    }
                },
            )
            val dotLabel = stringResource(R.string.red_dot)
            // It pops into view, and its glow keeps pulsing while it plays.
            val appear = remember { Animatable(0f) }
            LaunchedEffect(Unit) { appear.animateTo(1f, pop()) }
            // Read only while drawing, so the pulse does not recompose the stage every frame.
            val glow = if (reducedMotion()) remember { mutableFloatStateOf(1f) } else rememberInfiniteTransition(label = "glow").animateFloat(
                0.8f, 1.35f, infiniteRepeatable(tween(520), RepeatMode.Reverse), label = "glow",
            )
            Box(
                Modifier
                    .offset { IntOffset(dotX.roundToInt() - 22.dp.roundToPx(), dotY.roundToInt() - 22.dp.roundToPx()) }
                    .size(44.dp)
                    .graphicsLayer { scaleX = appear.value; scaleY = appear.value }
                    .semantics { contentDescription = dotLabel },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(30.dp)
                        .graphicsLayer { scaleX = glow.value; scaleY = glow.value; alpha = 1.6f - glow.value }
                        .background(Ink.laser.copy(alpha = 0.3f), CircleShape),
                )
                Box(Modifier.size(16.dp).background(Ink.laser, CircleShape).border(2.dp, Ink.ink, CircleShape))
            }
        }
    }
}

// Walking it says nothing; chatting draws its notes, begging its hearts.
private fun sayFor(p: Pose) = when (p) {
    Pose.IDLE, Pose.DRAG -> R.string.say_idle
    Pose.PET -> R.string.say_pet
    Pose.EAT -> R.string.say_eat
    Pose.PLAY, Pose.POUNCE -> R.string.say_play
    Pose.SURPRISE -> R.string.say_surprise
    Pose.SLEEP -> R.string.say_sleep
    Pose.YAWN -> R.string.say_yawn
    Pose.BUMP, Pose.KNEAD -> R.string.say_pet
    Pose.SNEEZE -> R.string.say_sneeze
    Pose.WALK, Pose.GROOM, Pose.TALK, Pose.ASK, Pose.SLOWBLINK, Pose.DIZZY, Pose.FLY, Pose.LAND -> null
}

/** With nothing going on, the hints take turns telling what the cat likes. */
private val IDLE_HINTS = listOf(R.string.hint_idle, R.string.hint_idle_boop, R.string.hint_idle_hold, R.string.hint_idle_face)

private fun hintFor(p: Pose, night: Boolean) = when (p) {
    Pose.WALK -> R.string.hint_walk
    Pose.PET, Pose.BUMP -> R.string.hint_pet
    Pose.KNEAD -> R.string.hint_knead
    Pose.SNEEZE -> R.string.hint_sneeze
    Pose.SLOWBLINK -> R.string.hint_slowblink
    Pose.DIZZY -> R.string.hint_dizzy
    Pose.EAT -> R.string.hint_eat
    Pose.PLAY -> R.string.hint_play
    Pose.SLEEP -> if (night) R.string.hint_sleep else R.string.hint_nap
    Pose.SURPRISE -> R.string.hint_surprise
    Pose.GROOM -> R.string.hint_groom
    Pose.POUNCE -> R.string.hint_pounce
    Pose.TALK -> R.string.hint_talk
    Pose.YAWN -> R.string.hint_yawn
    Pose.ASK -> R.string.hint_ask
    else -> R.string.hint_idle
}

/** In the app it says something encouraging 5 s after it opens, then every 5 minutes. In ticks. */
private const val CHEER_FIRST = 40
private const val CHEER_EVERY = 2400

/** The [n]th encouraging line for this time of the day. */
fun cheerLine(ctx: Context, n: Int, hour: Int = LocalTime.now().hour): String {
    val lines = ctx.resources.getStringArray(
        when (hour) {
            in 5..10 -> R.array.cheers_morning
            in 11..17 -> R.array.cheers_day
            in 18..22 -> R.array.cheers_evening
            else -> R.array.cheers_night
        },
    )
    return lines[n % lines.size]
}

/** A white pixel speech bubble with a stepped tail on its lower left, or right, drawn on its own grid of [BUBBLE_PX] cells. */
@Composable
fun SpeechBubble(text: String, modifier: Modifier = Modifier, tailRight: Boolean = false) {
    Text(
        text, style = Type.bubble, maxLines = 1, softWrap = false,
        modifier = modifier
            .layout { measurable, limits ->
                // Grown to whole cells, so that every step is square.
                val u = BUBBLE_PX.roundToPx()
                val p = measurable.measure(limits.copy(minWidth = 0, minHeight = 0))
                val w = (p.width + u - 1) / u * u
                val h = (p.height + u - 1) / u * u
                layout(w, h) { p.place((w - p.width) / 2, (h - p.height) / 2) }
            }
            .drawBehind {
                val u = BUBBLE_PX.roundToPx().toFloat()
                val w = (size.width / u).roundToInt()
                val h = (size.height / u).roundToInt() - TAIL_ROWS
                fun cells(x: Int, y: Int, cw: Int, ch: Int, c: Color) =
                    drawRect(c, Offset((if (tailRight) w - x - cw else x) * u, y * u), Size(cw * u, ch * u))
                cells(2, 0, w - 4, h, Ink.ink); cells(1, 1, w - 2, h - 2, Ink.ink); cells(0, 2, w, h - 4, Ink.ink)
                cells(3, h, 4, 1, Ink.ink); cells(3, h + 1, 3, 1, Ink.ink); cells(3, h + 2, 2, 1, Ink.ink)
                cells(2, 1, w - 4, h - 2, Color.White); cells(1, 2, w - 2, h - 4, Color.White)
                cells(4, h - 1, 3, 1, Color.White); cells(4, h, 2, 1, Color.White); cells(4, h + 1, 1, 1, Color.White)
            }
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp + BUBBLE_PX * TAIL_ROWS),
    )
}

private val BUBBLE_PX = 4.dp
private const val TAIL_ROWS = 3
