package com.neonplayer.ui.backdrop

import android.graphics.Color as AndroidColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.neonplayer.R
import com.neonplayer.domain.model.BACKDROP_SCENE_FOREST
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private const val CYCLE_MS = 24000
private const val TWO_PI = (2.0 * PI).toFloat()

private val SynthwaveMain = Color(0xFFFF2BD6)
private val SynthwaveGrid = Color(0xFF00E5FF)
private val ForestInk = Color(0xFFF4F4F4)

fun defaultSceneColors(sceneId: String): Pair<Color, Color> =
    if (sceneId == BACKDROP_SCENE_FOREST) ForestInk to ForestInk else SynthwaveMain to SynthwaveGrid

fun hueSceneColors(hue: Int): Pair<Color, Color> =
    Color.hsv(hue.toFloat().coerceIn(0f, 360f) % 360f, 0.85f, 1f) to
        Color.hsv((hue.toFloat().coerceIn(0f, 360f) + 150f) % 360f, 0.85f, 1f)

@Composable
fun SceneBackdrop(
    sceneId: String,
    colors: Pair<Color, Color>,
    animate: Boolean,
    modifier: Modifier = Modifier,
) {
    val first = animateColorAsState(colors.first, tween(700), label = "sceneA")
    val second = animateColorAsState(colors.second, tween(700), label = "sceneB")
    val phase: State<Float> = if (animate) {
        rememberInfiniteTransition(label = "scene").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(CYCLE_MS, easing = LinearEasing), RepeatMode.Restart),
            label = "scenePhase",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    val forest = sceneId == BACKDROP_SCENE_FOREST
    val mask = if (forest) ImageBitmap.imageResource(R.drawable.forest_mask) else null
    Box(
        modifier
            .fillMaxSize()
            .drawWithCache {
                val synth = if (forest) null else SynthwaveShapes(size)
                onDrawBehind {
                    val a = first.value
                    val b = second.value
                    val p = phase.value
                    if (synth != null) {
                        drawSynthwave(synth, a, b, p, unit(size))
                    } else if (mask != null) {
                        drawForestMask(mask, a, b, p, animate)
                    }
                }
            },
    )
}

private fun unit(size: Size): Float = size.height / 1080f * 2.75f

private fun Color.shiftHue(degrees: Float): Color {
    val hsv = FloatArray(3)
    AndroidColor.colorToHSV(toArgb(), hsv)
    hsv[0] = (hsv[0] + degrees + 360f) % 360f
    return Color(AndroidColor.HSVToColor(hsv))
}

private class SynthwaveShapes(size: Size) {
    val horizon = size.height * 0.6f
    val stars: List<Triple<Float, Float, Float>> = Random(5).let { rnd ->
        List(46) { Triple(rnd.nextFloat() * size.width, rnd.nextFloat() * horizon * 0.8f, 0.6f + rnd.nextFloat() * 1.4f) }
    }
    val mountains = Path().apply {
        val w = size.width
        val h = size.height
        val hy = horizon
        moveTo(0f, hy)
        listOf(
            0f to 0.14f, 0.05f to 0.1f, 0.1f to 0.05f, 0.17f to 0.19f, 0.24f to 0.08f, 0.3f to 0.14f, 0.36f to 0f,
        ).forEach { (x, y) -> lineTo(x * w, hy - y * h) }
        lineTo(0.64f * w, hy)
        listOf(
            0.64f to 0f, 0.7f to 0.1f, 0.76f to 0.2f, 0.83f to 0.07f, 0.9f to 0.15f, 0.96f to 0.06f, 1f to 0.09f,
        ).forEach { (x, y) -> lineTo(x * w, hy - y * h) }
        lineTo(w, hy)
        close()
    }
}

private fun DrawScope.drawSynthwave(s: SynthwaveShapes, a: Color, b: Color, phase: Float, density: Float) {
    val w = size.width
    val h = size.height
    val hy = s.horizon
    val skyTop = lerp(Color.Black, a, 0.10f)
    val skyLow = lerp(Color.Black, a, 0.42f)
    drawRect(Brush.verticalGradient(listOf(skyTop, skyLow), 0f, hy), size = Size(w, hy))
    s.stars.forEachIndexed { i, (x, y, r) ->
        val tw = 0.35f + 0.65f * abs(sin(TWO_PI * (phase * (1 + i % 3) + i * 0.173f) / 2f))
        drawCircle(Color.White.copy(alpha = tw * 0.8f), r * density, Offset(x, y))
    }
    val r = h * 0.3f
    val c = Offset(w / 2f, hy - h * 0.12f)
    val pulse = 1f + 0.03f * sin(TWO_PI * phase)
    clipRect(0f, 0f, w, hy) {
        drawCircle(
            Brush.radialGradient(listOf(a.copy(alpha = 0.4f), Color.Transparent), c, r * 1.9f),
            r * 1.9f,
            c,
        )
        drawCircle(
            Brush.verticalGradient(
                listOf(a.shiftHue(70f).let { lerp(it, Color.White, 0.25f) }, a),
                c.y - r,
                c.y + r,
            ),
            r * pulse,
            c,
        )
        for (i in 0..5) {
            val y = c.y + r * (0.05f + i * 0.16f)
            val bar = r * (0.02f + i * 0.026f)
            drawRect(lerp(skyTop, skyLow, (y / hy).coerceIn(0f, 1f)), Offset(c.x - r * 1.1f, y), Size(r * 2.2f, bar))
        }
    }
    drawPath(s.mountains, lerp(Color.Black, a, 0.12f))
    drawPath(s.mountains, b.copy(alpha = 0.85f), style = Stroke(1.6f * density, join = StrokeJoin.Round))
    drawRect(
        Brush.verticalGradient(listOf(lerp(Color.Black, b, 0.14f), Color.Black), hy, h),
        Offset(0f, hy),
        Size(w, h - hy),
    )
    val cells = 9
    for (glow in 0..1) {
        val width = if (glow == 0) 5f * density else 1.4f * density
        val alphaScale = if (glow == 0) 0.16f else 1f
        for (k in 0 until cells) {
            val t = (((k + phase * 6f) / cells) % 1f)
            val y = hy + (h - hy) * t.pow(2.4f)
            drawLine(b.copy(alpha = (0.2f + 0.8f * t) * alphaScale), Offset(0f, y), Offset(w, y), width)
        }
        for (i in -14..14) {
            val x = w / 2f + i * w * 0.14f
            drawLine(b.copy(alpha = 0.7f * alphaScale), Offset(w / 2f + i * w * 0.004f, hy), Offset(x, h), width)
        }
    }
    drawLine(b.copy(alpha = 0.9f), Offset(0f, hy), Offset(w, hy), 2f * density)
}

private fun DrawScope.drawForestMask(
    mask: ImageBitmap,
    a: Color,
    b: Color,
    phase: Float,
    animate: Boolean,
) {
    val w = size.width
    val h = size.height
    val breathe = if (animate) 0.5f + 0.5f * sin(TWO_PI * phase) else 0.5f
    drawRect(
        Brush.verticalGradient(
            listOf(
                a,
                lerp(a, b, 0.55f),
                b.copy(alpha = 0.92f),
                a.copy(alpha = 0.75f),
            ),
            0f,
            h,
        ),
    )
    val scale = maxOf(w / mask.width, h / mask.height)
    val dw = (mask.width * scale).toInt().coerceAtLeast(1)
    val dh = (mask.height * scale).toInt().coerceAtLeast(1)
    drawImage(
        image = mask,
        dstOffset = IntOffset((w.toInt() - dw) / 2, (h.toInt() - dh) / 2),
        dstSize = IntSize(dw, dh),
        blendMode = BlendMode.DstIn,
    )
    drawRect(
        Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.10f + 0.07f * breathe), Color.Transparent),
            Offset(w * 0.40f, h * 0.235f),
            h * 0.55f,
        ),
        blendMode = BlendMode.Plus,
    )
    if (animate) {
        val rnd = Random(5)
        repeat(26) { i ->
            val x = rnd.nextFloat() * w
            val y = h * (0.32f + rnd.nextFloat() * 0.6f)
            val off = rnd.nextFloat()
            val ang = TWO_PI * (phase * (1f + (i % 2) * 1f) + off)
            val pos = Offset(x + sin(ang) * w * 0.010f, y + cos(TWO_PI * (phase * (1f + (i % 3)) + off * 1.7f)) * h * 0.016f)
            val glow = 0.2f + 0.8f * abs(sin(TWO_PI * (phase * 2f + off)))
            drawCircle(b.copy(alpha = glow * 0.20f), h * 0.010f, pos, blendMode = BlendMode.Plus)
            drawCircle(Color.White.copy(alpha = glow * 0.75f), h * 0.0022f, pos, blendMode = BlendMode.Plus)
        }
    }
}
