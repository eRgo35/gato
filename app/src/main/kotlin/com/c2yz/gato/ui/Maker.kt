package com.c2yz.gato.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.c2yz.gato.R
import com.c2yz.gato.Settings
import com.c2yz.gato.cat.EYES
import com.c2yz.gato.cat.FURS
import com.c2yz.gato.cat.Genes
import com.c2yz.gato.cat.Nature
import com.c2yz.gato.cat.PRESETS
import com.c2yz.gato.cat.Pose
import com.c2yz.gato.cat.TICK_MS
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

private val Stage = Color(0xFFFFF7DC)
private val Floor = Color(0xFFFFE7A3)
private const val CAT_PX = 4 // the stage cat is drawn 128 x 112 dp

/** What the stage cat is doing: the same rhythm as at home, but only in place and short walks. */
private class Sim {
    var tick by mutableIntStateOf(0)
    var pose by mutableStateOf(Pose.IDLE)
    var since by mutableIntStateOf(0)
    var until = 8
    var x by mutableIntStateOf(4)
    var dir by mutableIntStateOf(1)

    fun play(p: Pose, ticks: Int) { pose = p; since = tick; until = ticks }

    fun step(r: Random, nature: Nature, signature: String, maxX: Int) {
        tick++
        if (pose == Pose.WALK) {
            x += 3 * dir
            if (x <= 4 || x >= maxX) { x = x.coerceIn(4, maxX); dir = -dir }
        }
        if (--until > 0) return
        if (pose != Pose.IDLE) { play(Pose.IDLE, nature.restTicks(r)); return }
        val p = nature.pickMove(r, signature)
        if (p == Pose.WALK) {
            dir = if (x <= 4) 1 else if (x >= maxX) -1 else if (r.nextBoolean()) 1 else -1
            play(p, 24 + r.nextInt(40))
        } else play(p, nature.moveTicks(p))
    }
}

private fun captionOf(p: Pose) = when (p) {
    Pose.WALK -> R.string.cap_walk
    Pose.YAWN -> R.string.cap_yawn
    Pose.SLEEP -> R.string.cap_sleep
    Pose.POUNCE -> R.string.cap_pounce
    Pose.TALK -> R.string.cap_talk
    Pose.ASK -> R.string.cap_ask
    Pose.GROOM -> R.string.cap_groom
    Pose.SURPRISE -> R.string.cap_new
    else -> R.string.cap_idle
}

private val MOVE_POSES = mapOf("pounce" to Pose.POUNCE, "groom" to Pose.GROOM, "talk" to Pose.TALK, "yawn" to Pose.YAWN, "ask" to Pose.ASK)

/** Labels for one gene, in [Genes.OPTIONS] order. */
@Composable
private fun labels(key: String): List<String> = stringArrayResource(
    when (key) {
        "fur" -> R.array.gene_fur
        "pattern" -> R.array.gene_pattern
        "body" -> R.array.gene_body
        "coat" -> R.array.gene_coat
        "ears" -> R.array.gene_ears
        "tail" -> R.array.gene_tail
        "eyes" -> R.array.gene_eyes
        else -> R.array.gene_move
    },
).toList()

@Composable
private fun label(key: String, genes: Genes) = labels(key)[Genes.OPTIONS.getValue(key).indexOf(genes[key]).coerceAtLeast(0)]

/** The cat maker: a live stage with Roll, then the Look and Personality tabs. */
@Composable
fun CatMaker(settings: Settings, setup: Boolean, onChange: (Settings) -> Unit) {
    val genes = settings.genes
    val nature = settings.nature
    val name = settings.displayName(stringResource(R.string.default_name))
    val names = stringArrayResource(R.array.cat_names)
    val presetLabels = stringArrayResource(R.array.presets)
    val still = reducedMotion()
    val scope = rememberCoroutineScope()
    val sim = remember { Sim() }
    val scale = remember { Animatable(1f) }
    val tilt = remember { Animatable(0f) }
    val dice = remember { Animatable(0f) }
    var rolls by remember { mutableIntStateOf(0) }
    var natureTab by remember { mutableStateOf(false) }
    var maxX by remember { mutableIntStateOf(4) }
    val natureNow by rememberUpdatedState(nature)
    val moveNow by rememberUpdatedState(genes.move)

    LaunchedEffect(still) {
        if (still) return@LaunchedEffect
        val r = Random(System.nanoTime())
        while (true) { delay(TICK_MS); sim.step(r, natureNow, moveNow, maxX) }
    }

    fun roll() {
        val r = Random(System.nanoTime())
        onChange(settings.copy(genes = Genes.random(r), nature = Nature.random(r), name = names.random(r)))
        sim.play(Pose.SURPRISE, 8)
        if (still) return
        val side = if (rolls++ % 2 == 0) 1f else -1f
        scope.launch {
            scale.snapTo(0.2f)
            scale.animateTo(1f, keyframes { durationMillis = 450; 1.15f at 270 })
        }
        scope.launch {
            tilt.snapTo(20f * side)
            tilt.animateTo(0f, keyframes { durationMillis = 450; -8f * side at 270 })
        }
        scope.launch { dice.snapTo(0f); dice.animateTo(360f, tween(450)) }
    }

    fun pickLook(g: Genes) { onChange(settings.copy(genes = g)); sim.play(Pose.IDLE, 8) }

    val match = PRESETS.indexOfFirst { genes.lookOf(it.genes) == genes }
    val dna = stringResource(R.string.dna, label("fur", genes), label("pattern", genes).lowercase())

    Sticker(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row {
                Text(stringResource(if (setup) R.string.maker_new else R.string.maker_yours), style = Type.label.copy(fontSize = 14.sp), modifier = Modifier.alignByBaseline())
                Text(
                    if (match >= 0) stringResource(R.string.dna_like, dna, presetLabels[match]) else dna,
                    style = Type.label.copy(fontSize = 13.sp, letterSpacing = 0.sp, textAlign = TextAlign.End),
                    modifier = Modifier.weight(1f).alignByBaseline().padding(start = 12.dp),
                )
            }

            // The stage.
            val stageShape = RoundedCornerShape(16.dp)
            BoxWithConstraints(
                Modifier.fillMaxWidth().height(172.dp).clip(stageShape).background(Stage).border(3.dp, Ink.ink, stageShape),
            ) {
                maxX = (maxWidth.value - 32 * CAT_PX - 10).toInt().coerceAtLeast(4)
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(26.dp).padding(horizontal = 3.dp).padding(bottom = 3.dp).background(Floor))
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(bottom = 26.dp).height(3.dp).background(Ink.ink))
                PixelCat(
                    sim.pose, sim.tick - sim.since, genes, CAT_PX.dp,
                    Modifier.offset { IntOffset(sim.x.coerceAtMost(maxX).dp.roundToPx(), 40.dp.roundToPx()) }.graphicsLayer {
                        scaleX = scale.value; scaleY = scale.value; rotationZ = tilt.value
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    },
                    left = sim.pose == Pose.WALK && sim.dir < 0,
                    toyDot = false,
                )
                val rollText = stringResource(R.string.roll)
                val rollStyle = fitted(listOf(rollText), Type.button, 64.dp)
                // A long name wraps instead of running under Roll.
                Text(
                    stringResource(captionOf(sim.pose), name),
                    style = Type.label.copy(fontSize = 13.sp, letterSpacing = 0.sp, lineHeight = 18.sp),
                    modifier = Modifier.padding(8.dp).widthIn(max = maxWidth - 134.dp).background(Color.White, RoundedCornerShape(10.dp))
                        .border(2.dp, Ink.ink, RoundedCornerShape(10.dp)).padding(horizontal = 8.dp),
                )
                val rollLabel = stringResource(R.string.roll_label)
                Sticker(
                    Modifier.align(Alignment.TopEnd).padding(top = 5.dp, end = 5.dp).height(47.dp),
                    color = Ink.pet, radius = 14.dp, depth = 3.dp, onClick = ::roll, label = rollLabel,
                    contentAlignment = Alignment.Center,
                ) {
                    Row(Modifier.padding(start = 8.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.graphicsLayer { rotationZ = dice.value }) { LineIcon(Icons.dice, 22.dp) }
                        Text(rollText, style = rollStyle, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }

            // Tabs.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((i, res) in listOf(R.string.tab_look, R.string.tab_nature).withIndex()) {
                    val on = natureTab == (i == 1)
                    Sticker(
                        Modifier.weight(1f).height(47.dp).selectable(on, role = Role.Tab) { natureTab = i == 1 },
                        radius = 14.dp, depth = 3.dp, selected = on, selectedColor = Ink.paper, contentAlignment = Alignment.Center,
                    ) { Text(stringResource(res), style = Type.button.copy(fontSize = 16.sp)) }
                }
            }

            if (!natureTab) LookTab(genes, match, presetLabels.toList(), ::pickLook)
            else NatureTab(nature, genes.move, onNature = { onChange(settings.copy(nature = it)) }) { move ->
                onChange(settings.copy(genes = genes.copy(move = move)))
                val p = MOVE_POSES.getValue(move)
                sim.play(p, nature.moveTicks(p))
            }
        }
    }
}

@Composable
private fun Section(title: String, value: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row {
            Text(title, style = Type.label.copy(fontSize = 14.sp), modifier = Modifier.alignByBaseline())
            Text(
                value, style = Type.label.copy(fontSize = 13.sp, letterSpacing = 0.sp, textAlign = TextAlign.End),
                modifier = Modifier.weight(1f).alignByBaseline().padding(start = 12.dp),
            )
        }
        content()
    }
}

private class Tile(val label: String, val genes: Genes, val on: Boolean)

@Composable
private fun Thumbs(tiles: List<Tile>, onPick: (Genes) -> Unit) {
    BoxWithConstraints {
        val style = fitted(tiles.map { it.label }, Type.label.copy(fontSize = 12.sp, letterSpacing = 0.sp), (maxWidth - 12.dp) / 4 - 13.dp)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { for (row in tiles.chunked(4)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (t in row) {
                    Sticker(
                        Modifier.weight(1f).height(85.dp).selectable(t.on, role = Role.RadioButton) { onPick(t.genes) },
                        radius = 14.dp, depth = 3.dp, selected = t.on, selectedColor = Ink.pet,
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Column(Modifier.padding(top = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            PixelCat(Pose.IDLE, 0, t.genes, 1.8.dp, toyDot = false)
                            Text(t.label, style = style, maxLines = 1, softWrap = false)
                        }
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Swatches(key: String, genes: Genes, color: (String) -> Long, onPick: (Genes) -> Unit) {
    val names = labels(key)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for ((i, v) in Genes.OPTIONS.getValue(key).withIndex()) {
            val on = genes[key] == v
            Box(
                Modifier.size(48.dp).border(3.dp, if (on) Ink.cta else Color.Transparent, CircleShape)
                    .selectable(on, role = Role.RadioButton) { onPick(genes.with(key, v)) }
                    .semantics { contentDescription = names[i] },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(38.dp).background(Color(color(v)), CircleShape).border(3.dp, Ink.ink, CircleShape))
            }
        }
    }
}

@Composable
private fun LookTab(genes: Genes, match: Int, presetLabels: List<String>, onPick: (Genes) -> Unit) {
    fun tiles(key: String, names: List<String>) =
        Genes.OPTIONS.getValue(key).mapIndexed { i, v -> Tile(names[i], genes.with(key, v), genes[key] == v) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Section(stringResource(R.string.sec_start), if (match >= 0) presetLabels[match] else stringResource(R.string.own_mix)) {
            Thumbs(PRESETS.mapIndexed { i, p -> Tile(presetLabels[i], genes.lookOf(p.genes), i == match) }, onPick)
        }
        Section(stringResource(R.string.sec_fur), label("fur", genes)) {
            Swatches("fur", genes, { FURS.getValue(it).fur }, onPick)
        }
        Section(stringResource(R.string.sec_pattern), label("pattern", genes)) { Thumbs(tiles("pattern", labels("pattern")), onPick) }
        Section(stringResource(R.string.sec_body), stringResource(R.string.body_coat, label("body", genes), label("coat", genes).lowercase())) {
            Thumbs(tiles("body", labels("body")) + tiles("coat", labels("coat")), onPick)
        }
        Section(stringResource(R.string.sec_ears), label("ears", genes)) { Thumbs(tiles("ears", labels("ears")), onPick) }
        Section(stringResource(R.string.sec_tail), label("tail", genes)) { Thumbs(tiles("tail", labels("tail")), onPick) }
        Section(stringResource(R.string.sec_eyes), label("eyes", genes)) {
            Swatches("eyes", genes, { EYES.getValue(it) }, onPick)
        }
    }
}

private val TRAIT_COLORS = listOf(Color(0xFFFF9F43), Color(0xFFFF5C8A), Color(0xFF5BC0EB), Color(0xFFB5E36B))
private val TRAIT_WORDS = listOf(R.array.words_energy, R.array.words_play, R.array.words_chat, R.array.words_cuddle)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun NatureTab(nature: Nature, move: String, onNature: (Nature) -> Unit, onMove: (String) -> Unit) {
    val traits = stringArrayResource(R.array.trait_names)
    val lo = stringArrayResource(R.array.trait_lo)
    val hi = stringArrayResource(R.array.trait_hi)
    val effect = stringArrayResource(R.array.trait_effect)
    val allWords = TRAIT_WORDS.map { stringArrayResource(it) }
    val words = allWords.mapIndexed { i, w ->
        val v = nature[i]
        w[if (v < 34) 0 else if (v < 67) 1 else 2]
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // As tall as the longest summary there is, so that the sliders below stay put while one is dragged.
        BoxWithConstraints {
            val style = Type.body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, lineHeight = 20.sp)
            val summary = stringResource(R.string.summary)
            val measurer = rememberTextMeasurer()
            val density = LocalDensity.current
            val tallest = remember(summary, constraints.maxWidth, density) {
                val (energy, play, chat, cuddle) = allWords
                energy.maxOf { a -> play.maxOf { b -> chat.maxOf { c -> cuddle.maxOf { d ->
                    measurer.measure(summary.format(a, b, c, d, "8.8"), style, constraints = Constraints(maxWidth = constraints.maxWidth)).size.height
                } } } }
            }
            Text(
                summary.format(words[0], words[1], words[2], words[3], "%.1f".format(nature.petTicks / 8f)),
                style = style,
                modifier = Modifier.heightIn(min = with(density) { tallest.toDp() }),
            )
        }
        for (i in 0..3) {
            Column {
                Row {
                    Text(traits[i], style = Type.strong, modifier = Modifier.alignByBaseline())
                    Text(
                        effect[i], style = Type.label.copy(fontSize = 13.sp, letterSpacing = 0.sp, textAlign = TextAlign.End),
                        modifier = Modifier.weight(1f).alignByBaseline().padding(start = 12.dp),
                    )
                }
                InkSlider(nature[i], 0..100, 19, TRAIT_COLORS[i], traits[i]) { onNature(nature.with(i, (it / 5f).roundToInt() * 5)) }
                Row {
                    Text(lo[i], style = Type.label.copy(fontSize = 13.sp, letterSpacing = 0.sp))
                    Spacer(Modifier.weight(1f))
                    Text(hi[i], style = Type.label.copy(fontSize = 13.sp, letterSpacing = 0.sp))
                }
            }
        }
        Section(stringResource(R.string.fav_move), stringResource(R.string.fav_move_sub)) {
            val names = labels("move")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for ((i, m) in Genes.OPTIONS.getValue("move").withIndex()) {
                    val on = move == m
                    Sticker(
                        Modifier.height(45.dp).selectable(on, role = Role.RadioButton) { onMove(m) },
                        radius = 21.dp, depth = 3.dp, selected = on, selectedColor = Ink.feed, contentAlignment = Alignment.Center,
                    ) { Text(names[i], style = Type.button, modifier = Modifier.padding(horizontal = 14.dp)) }
                }
            }
        }
    }
}

/** A slider in the sticker style: a [color] bar with an ink outline and a white knob. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InkSlider(
    value: Int, range: IntRange, steps: Int, color: Color, label: String,
    source: MutableInteractionSource = remember { MutableInteractionSource() }, onChange: (Float) -> Unit,
) {
    val state = remember { SliderState(value.toFloat(), steps, range.first.toFloat()..range.last.toFloat()) }
    // Roll changes it from outside the slider.
    LaunchedEffect(value) { state.value = value.toFloat() }
    Slider(
        state,
        onValueChange = { v: Float -> state.value = v; onChange(v) },
        modifier = Modifier.fillMaxWidth().height(34.dp).semantics { contentDescription = label },
        interactionSource = source,
        thumb = { _ ->
            Box(Modifier.size(26.dp).background(Color.White, CircleShape).border(3.dp, Ink.ink, CircleShape))
        },
        track = { _ ->
            val shape = RoundedCornerShape(50)
            Box(Modifier.fillMaxWidth().height(16.dp).background(Stage, shape).border(3.dp, Ink.ink, shape).padding(3.dp)) {
                Box(Modifier.fillMaxWidth((value - range.first).toFloat() / (range.last - range.first)).fillMaxHeight().background(color, shape))
            }
        },
    )
}
