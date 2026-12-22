package com.c2yz.gato.ui

import kotlin.math.roundToInt
import com.c2yz.gato.cat.Pose
import com.c2yz.gato.cat.GRID_H
import androidx.compose.ui.window.Popup
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.c2yz.gato.R
import com.c2yz.gato.Settings

@Composable
private fun NameField(value: String, onChange: (String) -> Unit, placeholder: String) {
    val shape = RoundedCornerShape(16.dp)
    BasicTextField(
        value = value,
        onValueChange = { onChange(it.take(16)) },
        singleLine = true,
        textStyle = Type.strong.copy(fontSize = 20.sp),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth().background(Ink.field, shape).border(3.dp, Ink.ink, shape)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                if (value.isEmpty()) Text(placeholder, style = Type.strong.copy(fontSize = 20.sp, color = Ink.ink.copy(alpha = 0.45f)))
                inner()
            }
        },
    )
}

@Composable
private fun SwitchRow(title: String, body: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = Type.strong)
            Text(body, style = Type.body.copy(fontSize = 14.sp, lineHeight = 19.sp))
        }
        StickerSwitch(checked, onChange)
    }
}

@Composable
fun OnboardingScreen(settings: Settings, onChange: (Settings) -> Unit, onRoam: (Boolean) -> Unit, onDone: () -> Unit) {
    Column(
        Modifier.fillMaxSize().paper().safeDrawingPadding().imePadding().padding(horizontal = 20.dp),
    ) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(28.dp))
            Text(stringResource(R.string.meet), style = Type.title.copy(fontSize = 32.sp, lineHeight = 38.sp, textAlign = TextAlign.Center))
            Text(stringResource(R.string.meet_sub), style = Type.body.copy(textAlign = TextAlign.Center), modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(22.dp))
            Text(stringResource(R.string.name_label), style = Type.label, modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp))
            NameField(settings.name, { onChange(settings.copy(name = it)) }, stringResource(R.string.default_name))
            Spacer(Modifier.height(14.dp))
            CatMaker(settings, setup = true, onChange = onChange)
            Spacer(Modifier.height(12.dp))
            Sticker(Modifier.fillMaxWidth()) {
                Box(Modifier.padding(16.dp)) {
                    SwitchRow(stringResource(R.string.roam), stringResource(R.string.roam_onboarding), settings.roam, onRoam)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
        Sticker(
            Modifier.fillMaxWidth().height(68.dp).padding(bottom = 0.dp),
            color = Ink.cta, onClick = onDone, contentAlignment = Alignment.Center,
        ) { Text(stringResource(R.string.lets_go), style = Type.strong.copy(fontSize = 20.sp)) }
        Spacer(Modifier.height(16.dp))
    }
}

/** How big it is out there; while the knob is held, the cat stands above it in that size. */
@Composable
private fun RoamSize(settings: Settings, onSize: (Int) -> Unit) {
    val source = remember { MutableInteractionSource() }
    val dragged by source.collectIsDraggedAsState()
    val pressed by source.collectIsPressedAsState()
    val cell = settings.roamCell.dp
    val label = stringResource(R.string.roam_size)
    Row(Modifier.padding(top = 14.dp)) {
        Text(label, style = Type.strong, modifier = Modifier.weight(1f).alignByBaseline())
        Text("${settings.roamSize}", style = Type.strong, modifier = Modifier.alignByBaseline())
    }
    Box {
        if (dragged || pressed) Popup(
            Alignment.TopCenter,
            with(LocalDensity.current) { IntOffset(0, -(cell * GRID_H + 40.dp).roundToPx()) },
        ) {
            Sticker { PixelCat(Pose.IDLE, 0, settings.genes, cell, Modifier.padding(8.dp)) }
        }
        InkSlider(settings.roamSize, 1..10, 8, Ink.feed, label, source) { onSize(it.roundToInt()) }
    }
}

@Composable
fun SettingsScreen(settings: Settings, onChange: (Settings) -> Unit, onRoam: (Boolean) -> Unit, onBack: () -> Unit) {
    val name = settings.displayName(stringResource(R.string.default_name))
    Column(
        Modifier.fillMaxSize().paper().safeDrawingPadding().imePadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.padding(top = 16.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Sticker(
                Modifier.size(52.dp), radius = 16.dp, depth = 3.dp, onClick = onBack,
                label = stringResource(R.string.back), contentAlignment = Alignment.Center,
            ) { LineIcon(Icons.back, 22.dp) }
            Text(stringResource(R.string.settings_title), style = Type.title.copy(fontSize = 30.sp), modifier = Modifier.padding(start = 14.dp))
        }

        Sticker(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.name_label), style = Type.label, modifier = Modifier.padding(bottom = 6.dp))
                NameField(settings.name, { onChange(settings.copy(name = it)) }, stringResource(R.string.default_name))
            }
        }

        CatMaker(settings, setup = false, onChange = onChange)

        Sticker(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                SwitchRow(stringResource(R.string.roam), stringResource(R.string.roam_settings, name), settings.roam, onRoam)
                if (settings.roam) RoamSize(settings) { onChange(settings.copy(roamSize = it)) }
                DashedLine()
                SwitchRow(stringResource(R.string.cheer), stringResource(R.string.cheer_sub), settings.cheer) {
                    onChange(settings.copy(cheer = it))
                }
                DashedLine()
                SwitchRow(stringResource(R.string.purr), stringResource(R.string.purr_sub), settings.purr) {
                    onChange(settings.copy(purr = it))
                }
                DashedLine()
                SwitchRow(stringResource(R.string.purr_sound), stringResource(R.string.purr_sound_sub), settings.purrSound) {
                    onChange(settings.copy(purrSound = it))
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun DashedLine() {
    Canvas(Modifier.fillMaxWidth().padding(vertical = 14.dp).height(2.dp)) {
        drawLine(
            Ink.ink.copy(alpha = 0.3f), Offset(0f, 0f), Offset(size.width, 0f), 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())),
        )
    }
}
