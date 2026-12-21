package com.c2yz.gato.ui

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
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun HomeScreen(settings: Settings, onSettings: () -> Unit, start: Home = Home()) {
    var home by remember { mutableStateOf(start) }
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
        // How far she walks from the centre: her tail (2 cells in from the sprite's edge) stays on screen.
        val reach = ((maxWidth - catW) / 2 + px * 2).value.toInt().coerceAtLeast(0) / 10 * 10

        LaunchedEffect(lifecycle, reach, still, settings.nature, settings.genes.move) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                val random = Random.Default
                while (true) {
                    delay(TICK_MS)
                    home = home.step(random, reach, wander = !still, nature = settings.nature, signature = settings.genes.move)
                }
            }
        }
        val petting = home.pose == Pose.PET && settings.purr
        LaunchedEffect(petting) {
            while (petting) { purr.beat(); delay(Purr.PERIOD_MS) }
        }

        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 22.dp, end = 18.dp, top = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    name.uppercase(), style = Type.title.copy(color = lerp(Ink.ink, Color.White, ((night - 0.8f) * 5f).coerceIn(0f, 1f))),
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
                onPoke = { home = home.poke() },
                onStroke = { home = home.stroke() },
                onDot = { home = home.moveDot(it) },
            )

            val buttons = listOf(
                Triple(Act.PET, Icons.pet, R.string.act_pet),
                Triple(Act.FEED, Icons.feed, R.string.act_feed),
                Triple(Act.PLAY, Icons.play, R.string.act_play),
            )
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for ((act, icon, label) in buttons) {
                    ActionButton(
                        icon, stringResource(label), actColor(act), on = home.act == act && !home.night,
                        modifier = Modifier.weight(1f),
                    ) { home = home.press(act, settings.nature.petTicks) }
                }
                ActionButton(
                    if (home.night) Icons.sun else Icons.moon,
                    stringResource(if (home.night) R.string.act_wake else R.string.act_nap),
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
private fun ActionButton(icon: ImageVector, label: String, color: Color, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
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
            // Long Polish labels shrink a little on narrow phones instead of being cut.
            BasicText(
                label, style = Type.button, maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = Type.button.fontSize),
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

/** The middle of the screen: the cat, her speech bubble, the hint and, in PLAY, the red dot. */
@Composable
private fun CatStage(
    home: Home, night: Float, settings: Settings, name: String,
    px: Dp, catW: Dp, catH: Dp,
    modifier: Modifier, onPoke: () -> Unit, onStroke: () -> Unit, onDot: (Int) -> Unit,
) {
    val pose = home.pose
    val density = LocalDensity.current
    val poke by rememberUpdatedState(onPoke)
    val stroke by rememberUpdatedState(onStroke)
    val pokeLabel = stringResource(R.string.poke, name)

    BoxWithConstraints(modifier) {
        val catTop = ((maxHeight - catH) * 0.55f).coerceAtLeast(56.dp)
        val catLeft = (maxWidth - catW) / 2 + home.x.dp

        Box(
            Modifier
                .offset(catLeft, catTop)
                .semantics {
                    contentDescription = pokeLabel
                    onClick { poke(); true }
                }
                .pointerInput(Unit) { detectTapGestures { poke() } }
                .pointerInput(Unit) { detectDragGestures { change, _ -> change.consume(); stroke() } },
        ) {
            PixelCat(pose, home.frame, settings.genes, px, left = home.walking && home.left, toyDot = false)
        }

        // Walking she says nothing; asleep the sprite draws its own Zs. Drawn over the cat.
        // The bubble pops out from its tail, and pops again when she says something new.
        val say = sayFor(pose)
        AnimatedContent(
            say,
            transitionSpec = {
                val tail = TransformOrigin(0.1f, 1f)
                (scaleIn(pop(), initialScale = 0.2f, transformOrigin = tail) + fadeIn(tween(90))) togetherWith
                    (scaleOut(tween(110), targetScale = 0.5f, transformOrigin = tail) + fadeOut(tween(110))) using
                    SizeTransform(clip = false)
            },
            modifier = Modifier.offset(
                x = (catLeft + catW * 0.53f).coerceAtMost(maxWidth - 150.dp),
                // The sprite's top rows are empty headroom: the tail lands by her ear.
                // Playing she jumps up to 6 rows, so the bubble goes up with her.
                y = catTop + px * (if (pose == Pose.PLAY || pose == Pose.POUNCE) 3 else 9) - 66.dp,
            ),
            label = "bubble",
        ) { res -> if (res != null) SpeechBubble(stringResource(res)) }

        // A new hint bounces up in as the old one drops away.
        AnimatedContent(
            hintFor(pose, home.night),
            transitionSpec = {
                (slideInVertically(pop()) { it / 2 } + fadeIn(tween(150))) togetherWith
                    (slideOutVertically(tween(120)) { -it / 3 } + fadeOut(tween(120)))
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp).offset(y = catTop + catH + 14.dp),
            label = "hint",
        ) { res ->
            Text(
                stringResource(res),
                style = Type.body.copy(color = lerp(Ink.ink, Ink.nightText, ((night - 0.4f) * 5f).coerceIn(0f, 1f)), textAlign = TextAlign.Center),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (home.act == Act.PLAY) {
            // The dot starts in front of her nose; she chases it wherever it is dragged.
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
            val dotLabel = stringResource(R.string.red_dot)
            // It pops into view, and its glow keeps pulsing while she plays.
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
                    // Near the screen edge a drag would otherwise be taken as the back gesture.
                    .systemGestureExclusion()
                    .graphicsLayer { scaleX = appear.value; scaleY = appear.value }
                    .semantics { contentDescription = dotLabel }
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            dotX = (dotX + drag.x).coerceIn(edge, stageW - edge)
                            dotY = (dotY + drag.y).coerceIn(edge, stageH - edge)
                            onDot(with(density) { (dotX - centre - nose).toDp().value.roundToInt() })
                        }
                    },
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

// Walking she says nothing; chatting draws its notes, begging its hearts.
private fun sayFor(p: Pose) = when (p) {
    Pose.IDLE, Pose.DRAG -> R.string.say_idle
    Pose.PET -> R.string.say_pet
    Pose.EAT -> R.string.say_eat
    Pose.PLAY, Pose.POUNCE -> R.string.say_play
    Pose.SURPRISE -> R.string.say_surprise
    Pose.SLEEP -> R.string.say_sleep
    Pose.YAWN -> R.string.say_yawn
    Pose.WALK, Pose.GROOM, Pose.TALK, Pose.ASK -> null
}

private fun hintFor(p: Pose, night: Boolean) = when (p) {
    Pose.WALK -> R.string.hint_walk
    Pose.PET -> R.string.hint_pet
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

/** A white speech bubble with a tail on its lower left. */
@Composable
fun SpeechBubble(text: String, modifier: Modifier = Modifier) {
    Box(modifier) {
        Sticker(radius = 18.dp) {
            Text(text, style = Type.bubble, maxLines = 1, softWrap = false, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 4.dp))
        }
        Spacer(
            Modifier
                .offset(16.dp, 40.dp)
                .size(28.dp, 24.dp)
                .drawBehind {
                    val p = Path().apply {
                        moveTo(2.dp.toPx(), 0f); lineTo(24.dp.toPx(), 0f); lineTo(6.dp.toPx(), 22.dp.toPx()); close()
                    }
                    drawPath(p, Color.White)
                    val edge = Path().apply {
                        moveTo(24.dp.toPx(), 1.5f.dp.toPx()); lineTo(6.dp.toPx(), 22.dp.toPx()); lineTo(2.dp.toPx(), 1.5f.dp.toPx())
                    }
                    drawPath(edge, Ink.ink, style = Stroke(3.dp.toPx()))
                },
        )
    }
}
