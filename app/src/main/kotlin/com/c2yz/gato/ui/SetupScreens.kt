package com.c2yz.gato.ui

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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.c2yz.gato.R
import com.c2yz.gato.Settings
import com.c2yz.gato.cat.Coat
import com.c2yz.gato.cat.Pose
import com.c2yz.gato.cat.TICK_MS
import kotlinx.coroutines.delay

/** A tick counter for small decorative cats. */
@Composable
private fun ticker(): Int {
    var t by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(TICK_MS); t++ } }
    return t
}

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
    val t = ticker()
    Column(
        Modifier.fillMaxSize().paper().safeDrawingPadding().imePadding().padding(horizontal = 20.dp),
    ) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(40.dp))
            PixelCat(Pose.IDLE, t, settings.coat, 5.dp)
            Spacer(Modifier.height(18.dp))
            Text(stringResource(R.string.meet), style = Type.title.copy(fontSize = 32.sp, lineHeight = 38.sp, textAlign = TextAlign.Center))
            Text(stringResource(R.string.meet_sub), style = Type.body.copy(textAlign = TextAlign.Center), modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(22.dp))
            Text(stringResource(R.string.name_label), style = Type.label, modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp))
            NameField(settings.name, { onChange(settings.copy(name = it)) }, stringResource(R.string.default_name))
            Spacer(Modifier.height(14.dp))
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

        Sticker(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.coat_label), style = Type.label, modifier = Modifier.padding(bottom = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for ((coat, label) in listOf(Coat.GINGER to R.string.coat_ginger, Coat.SNOW to R.string.coat_snow, Coat.COAL to R.string.coat_coal)) {
                        val on = settings.coat == coat
                        Sticker(
                            Modifier.weight(1f).height(100.dp)
                                .selectable(on, role = Role.RadioButton) { onChange(settings.copy(coat = coat)) },
                            radius = 18.dp, selected = on, selectedColor = Ink.pet, contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                PixelCat(Pose.IDLE, 0, coat, 1.5.dp)
                                Text(stringResource(label), style = Type.button.copy(fontSize = 14.sp), modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                }
            }
        }

        Sticker(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                SwitchRow(stringResource(R.string.roam), stringResource(R.string.roam_settings, name), settings.roam, onRoam)
                Canvas(Modifier.fillMaxWidth().padding(vertical = 14.dp).height(2.dp)) {
                    drawLine(
                        Ink.ink.copy(alpha = 0.3f), Offset(0f, 0f), Offset(size.width, 0f), 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())),
                    )
                }
                SwitchRow(stringResource(R.string.purr), stringResource(R.string.purr_sub), settings.purr) {
                    onChange(settings.copy(purr = it))
                }
            }
        }

        Sticker(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(stringResource(R.string.language), style = Type.strong)
                Text(stringResource(R.string.language_sub), style = Type.body.copy(fontSize = 14.sp))
            }
        }

        Text(
            stringResource(R.string.footer), style = Type.body.copy(fontSize = 13.sp, textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 20.dp),
        )
    }
}
