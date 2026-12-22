package com.c2yz.gato.ui

import com.c2yz.gato.cat.Px
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.c2yz.gato.R
import com.c2yz.gato.cat.Genes
import com.c2yz.gato.cat.GRID_H
import com.c2yz.gato.cat.GRID_W
import com.c2yz.gato.cat.Pose
import com.c2yz.gato.cat.build
import com.c2yz.gato.cat.resolve
import kotlin.math.floor
import kotlin.math.hypot

// The sticker look: yellow dotted paper, thick ink outlines, hard offset shadows.
object Ink {
    val ink = Color(0xFF1B1B1B)
    val paper = Color(0xFFFFCF3F)
    val paperDots = Color(0x33F0A920)
    val night = Color(0xFF3B3A7A)
    val nightDots = Color(0x33FFFFFF)
    val nightText = Color(0xFFE9E4FF)
    val pet = Color(0xFFFF9FC0)
    val feed = Color(0xFF5BC0EB)
    val play = Color(0xFFB5E36B)
    val nap = Color(0xFFC9B6FF)
    val cta = Color(0xFFFF5C8A)
    val off = Color(0xFFE4E4E4)
    val field = Color(0xFFFFF6D8)
    val laser = Color(0xFFFF2D2D)
}

val Pixel = FontFamily(
    Font(R.font.pixelify_sans, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(700))),
)
val Baloo = FontFamily(
    Font(R.font.baloo_2, FontWeight.SemiBold, variationSettings = FontVariation.Settings(FontVariation.weight(600))),
    Font(R.font.baloo_2, FontWeight.ExtraBold, variationSettings = FontVariation.Settings(FontVariation.weight(800))),
)

object Type {
    val title = TextStyle(fontFamily = Pixel, fontWeight = FontWeight.Bold, fontSize = 40.sp, letterSpacing = 0.04.em, color = Ink.ink)
    val bubble = TextStyle(fontFamily = Pixel, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Ink.ink)
    val body = TextStyle(fontFamily = Baloo, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp, color = Ink.ink)
    val label = TextStyle(fontFamily = Baloo, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, letterSpacing = 0.04.em, color = Ink.ink)
    val strong = TextStyle(fontFamily = Baloo, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = Ink.ink)
    val button = TextStyle(fontFamily = Baloo, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Ink.ink)
}

/**
 * [style], shrunk just enough that the longest of [labels] fits [width] on one line. A row of
 * buttons takes its style from here, so its labels all share one size.
 */
@Composable
fun fitted(labels: List<String>, style: TextStyle, width: Dp): TextStyle {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(labels, style, width, density) {
        with(density) {
            val widest = labels.maxOf { measurer.measure(it, style, softWrap = false).size.width }
            val room = width.toPx()
            if (widest <= room) style else style.copy(fontSize = (style.fontSize.toPx() * room / widest * 0.98f).toSp())
        }
    }
}

/**
 * The one motion of the app: a quick spring that overshoots, like a sticker slapped down.
 * With animations off in the phone's settings, Compose finishes it at once.
 */
fun <T> pop() = spring<T>(dampingRatio = 0.45f, stiffness = 550f)

/** True when the phone asks for no animations: the cat then holds still. */
@Composable
fun reducedMotion(): Boolean {
    val cr = LocalContext.current.contentResolver
    return remember { Settings.Global.getFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
}

/** The pixel cat. [px] is the size of one grid cell. */
@Composable
fun PixelCat(
    pose: Pose,
    frame: Int,
    genes: Genes,
    px: Dp,
    modifier: Modifier = Modifier,
    left: Boolean = false,
    toyDot: Boolean = true,
) {
    val still = reducedMotion()
    val look = remember(genes) { resolve(genes) }
    // Many ticks make the same picture. Handing back the same list then saves drawing it again.
    val drawn = remember { arrayOf<List<Px>>(emptyList()) }
    val rects = remember(pose, frame, look, toyDot, still) {
        val now = build(pose, if (still) 0 else frame, look, toyDot)
        if (now != drawn[0]) drawn[0] = now
        drawn[0]
    }
    Canvas(modifier.size(px * GRID_W, px * GRID_H)) {
        val u = size.width / GRID_W
        // Whole device pixels, so neighbouring cells meet without seams.
        fun e(v: Int) = floor(v * u)
        scale(if (left) -1f else 1f, 1f) {
            for (r in rects) {
                val x0 = e(r.x); val y0 = e(r.y)
                drawRect(Color(r.color), Offset(x0, y0), Size(e(r.x + r.w) - x0, e(r.y + r.h) - y0))
            }
        }
    }
}

/**
 * Yellow paper with a dot grid. [night] from 0 to 1 floods it with the night paper in a circle that
 * grows from the bottom right corner, where the nap button is.
 */
fun Modifier.paper(night: Float = 0f): Modifier = drawBehind {
    if (night < 1f) dottedPaper(Ink.paper, Ink.paperDots)
    if (night >= 1f) dottedPaper(Ink.night, Ink.nightDots)
    else if (night > 0f) {
        val flood = Path().apply { addOval(Rect(Offset(size.width, size.height), night * hypot(size.width, size.height))) }
        clipPath(flood) { dottedPaper(Ink.night, Ink.nightDots) }
    }
}

private fun DrawScope.dottedPaper(color: Color, dots: Color) {
    drawRect(color)
    val step = 26.dp.toPx()
    val r = 2.dp.toPx()
    var y = step / 2
    while (y < size.height) {
        var x = step / 2
        while (x < size.width) { drawCircle(dots, r, Offset(x, y)); x += step }
        y += step
    }
}

private fun Modifier.hardShadow(radius: Dp, depth: Dp) = drawBehind {
    val d = depth.toPx()
    if (d > 0f) drawRoundRect(Ink.ink, Offset(d, d), size, CornerRadius(radius.toPx()))
}

/**
 * A sticker: white (or [color]) card with an ink outline and hard shadow. When [onClick] is set it
 * presses down into its shadow and springs back up; [selected] keeps it pressed and fills it with
 * [selectedColor].
 * [label] is the spoken name of an icon-only sticker.
 */
@Composable
fun Sticker(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    radius: Dp = 22.dp,
    depth: Dp = 4.dp,
    selected: Boolean = false,
    selectedColor: Color = color,
    onClick: (() -> Unit)? = null,
    role: Role = Role.Button,
    label: String? = null,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val down = selected || (onClick != null && pressed)
    val shape = RoundedCornerShape(radius)
    val fill by animateColorAsState(
        when {
            selected -> selectedColor
            pressed && onClick != null && selectedColor != color -> selectedColor
            else -> color
        },
        tween(120), label = "fill",
    )
    // Down fast, back up with a bounce past the rest position.
    val push by animateDpAsState(
        if (down) depth else 0.dp,
        if (down) spring(stiffness = Spring.StiffnessHigh) else pop(), label = "push",
    )
    // propagateMinConstraints: a sticker given a size by its caller fills it.
    Box(modifier.padding(end = depth, bottom = depth), propagateMinConstraints = true) {
        Box(
            Modifier
                .offset { IntOffset(push.roundToPx(), push.roundToPx()) }
                .hardShadow(radius, depth - push)
                // The fill stops under the middle of the border: at its outer edge it would shine through as a hairline.
                .drawBehind {
                    val e = 1.5.dp.toPx()
                    drawRoundRect(fill, Offset(e, e), Size(size.width - 2 * e, size.height - 2 * e), CornerRadius(radius.toPx() - e))
                }
                .border(3.dp, Ink.ink, shape)
                .then(
                    if (onClick != null) Modifier.clickable(source, null, role = role, onClick = onClick)
                    else Modifier,
                )
                .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier),
            contentAlignment = contentAlignment,
            content = content,
        )
    }
}

/** The chunky on/off switch. */
@Composable
fun StickerSwitch(checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val on by animateFloatAsState(if (checked) 1f else 0f, pop(), label = "switch")
    Box(
        modifier
            .size(62.dp, 38.dp)
            .background(lerp(Ink.off, Ink.play, on.coerceIn(0f, 1f)), CircleShape)
            .border(3.dp, Ink.ink, CircleShape)
            .toggleable(checked, role = Role.Switch, onValueChange = onChange),
    ) {
        Box(
            Modifier
                .align(Alignment.CenterStart)
                // The knob travels the 62 dp track less its 26 dp size and two 4 dp margins.
                .offset { IntOffset((4.dp + 28.dp * on).roundToPx(), 0) }
                .size(26.dp)
                .background(Color.White, CircleShape)
                .border(3.dp, Ink.ink, CircleShape),
        )
    }
}

/** Line icons from SVG path data (24 x 24, round caps), as in the design. */
fun lineIcon(d: String, width: Float = 2.4f): ImageVector = ImageVector.Builder(
    defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
).addPath(
    pathData = addPathNodes(d),
    stroke = SolidColor(Color.Black),
    strokeLineWidth = width,
    strokeLineCap = StrokeCap.Round,
    strokeLineJoin = StrokeJoin.Round,
).build()

object Icons {
    val pet = lineIcon("M18 11V6a2 2 0 0 0-4 0v5M14 10V4a2 2 0 0 0-4 0v6M10 10.5V6a2 2 0 0 0-4 0v8M18 8a2 2 0 1 1 4 0v6a8 8 0 0 1-8 8h-2c-2.8 0-4.5-.9-6-2.4l-3.6-3.6a2 2 0 0 1 2.8-2.8L7 15")
    val feed = lineIcon("M6.5 12c.94-3.46 4.94-6 8.5-6s6.06 2.54 7 6c-.94 3.47-3.44 6-7 6s-7.56-2.53-8.5-6ZM18 12v.5M7 10.67C7 8 5.58 5.97 2.73 5.5c-1 1.5-1 5 .23 6.5-1.24 1.5-1.24 5-.23 6.5C5.58 18.03 7 16 7 13.33")
    val play = lineIcon("M4 15c0-5 4-8 9-8s7 3 7 8ZM7 7.5a2.5 2.5 0 1 1 0-.1M20 15q2 0 2 3")
    val moon = lineIcon("M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z")
    val sun = lineIcon("M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8ZM12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M6.3 17.7l-1.4 1.4M19.1 4.9l-1.4 1.4")
    val hide = lineIcon("M5 12h14M12 5l-7 7 7 7")
    val menu = lineIcon("M4 7h16M4 12h16M4 17h16", 2.5f)
    val back = lineIcon("M15 18l-6-6 6-6", 3f)
    val close = lineIcon("M6 6l12 12M18 6L6 18", 3f)
    val dice = lineIcon("M6 3h12a3 3 0 0 1 3 3v12a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3V6a3 3 0 0 1 3-3ZM8.5 8.5h.01M15.5 8.5h.01M12 12h.01M8.5 15.5h.01M15.5 15.5h.01", 2.6f)
}

@Composable
fun LineIcon(icon: ImageVector, size: Dp = 26.dp, tint: Color = Ink.ink) =
    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(size))
