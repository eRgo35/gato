package com.c2yz.gato.ui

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

    BoxWithConstraints(Modifier.fillMaxSize().paper(home.night)) {
        // One grid cell: 10 dp on a normal phone, smaller on narrow ones.
        val px = minOf(10.dp, (maxWidth - 48.dp) / GRID_W)
        val catW = px * GRID_W
        val catH = px * GRID_H
        val reach = (((maxWidth - catW) / 2).value.toInt() + 40) / 10 * 10

        LaunchedEffect(lifecycle, reach, still) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                val random = Random.Default
                while (true) {
                    delay(TICK_MS)
                    home = home.step(random, reach, wander = !still)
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
                    name.uppercase(), style = Type.title.copy(color = if (home.night) Color.White else Ink.ink),
                    maxLines = 1, modifier = Modifier.weight(1f),
                )
                Sticker(
                    Modifier.size(52.dp), radius = 16.dp, depth = 3.dp,
                    onClick = onSettings, label = stringResource(R.string.settings),
                    contentAlignment = Alignment.Center,
                ) { LineIcon(Icons.menu, 22.dp) }
            }

            CatStage(
                home = home, settings = settings, name = name, px = px, catW = catW, catH = catH,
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
                    ) { home = home.press(act) }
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
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LineIcon(icon, 28.dp)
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
    home: Home, settings: Settings, name: String,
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

        // Walking she says nothing; asleep the sprite draws its own Zs.
        if (pose != Pose.WALK && pose != Pose.SLEEP) {
            SpeechBubble(
                text = stringResource(sayFor(pose)),
                modifier = Modifier.offset(
                    x = (catLeft + catW * 0.53f).coerceAtMost(maxWidth - 150.dp),
                    // The sprite's top rows are empty headroom: the tail lands by her ear.
                    y = catTop + px * 9 - 66.dp,
                ),
            )
        }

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
            PixelCat(pose, home.frame, settings.coat, px, left = home.walking && home.left, toyDot = false)
        }

        Text(
            stringResource(hintFor(pose)),
            style = Type.body.copy(color = if (home.night) Ink.nightText else Ink.ink, textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp).offset(y = catTop + catH + 14.dp),
        )

        if (home.act == Act.PLAY) {
            // The dot starts in front of her nose; she chases it wherever it is dragged.
            var dotX by remember { mutableFloatStateOf(Float.NaN) }
            var dotY by remember { mutableFloatStateOf(Float.NaN) }
            val centre = with(density) { (maxWidth / 2).toPx() }
            if (dotX.isNaN()) {
                with(density) {
                    dotX = (catLeft + catW + 12.dp).toPx().coerceAtMost((maxWidth - 24.dp).toPx())
                    dotY = (catTop + px * 24).toPx()
                }
            }
            val nose = with(density) { (catW * 0.3f).toPx() }
            val stageW = with(density) { maxWidth.toPx() }
            val stageH = with(density) { maxHeight.toPx() }
            val dotLabel = stringResource(R.string.red_dot)
            Box(
                Modifier
                    .offset { IntOffset(dotX.roundToInt() - 22.dp.roundToPx(), dotY.roundToInt() - 22.dp.roundToPx()) }
                    .size(44.dp)
                    .semantics { contentDescription = dotLabel }
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            dotX = (dotX + drag.x).coerceIn(0f, stageW)
                            dotY = (dotY + drag.y).coerceIn(0f, stageH)
                            onDot(with(density) { (dotX - centre - nose).toDp().value.roundToInt() })
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(30.dp).background(Ink.laser.copy(alpha = 0.3f), CircleShape))
                Box(Modifier.size(16.dp).background(Ink.laser, CircleShape).border(2.dp, Ink.ink, CircleShape))
            }
        }
    }
}

private fun sayFor(p: Pose) = when (p) {
    Pose.PET -> R.string.say_pet
    Pose.EAT -> R.string.say_eat
    Pose.PLAY -> R.string.say_play
    Pose.SLEEP -> R.string.say_sleep
    Pose.SURPRISE -> R.string.say_surprise
    else -> R.string.say_idle
}

private fun hintFor(p: Pose) = when (p) {
    Pose.WALK -> R.string.hint_walk
    Pose.PET -> R.string.hint_pet
    Pose.EAT -> R.string.hint_eat
    Pose.PLAY -> R.string.hint_play
    Pose.SLEEP -> R.string.hint_sleep
    Pose.SURPRISE -> R.string.hint_surprise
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
