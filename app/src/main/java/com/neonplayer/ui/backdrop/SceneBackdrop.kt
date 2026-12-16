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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
    Box(
        modifier
            .fillMaxSize()
            .drawWithCache {
                val synth = if (forest) null else SynthwaveShapes(size)
                val trees = if (forest) ForestShapes(size, 1.7f * unit(size)) else null
                onDrawBehind {
                    val a = first.value
                    val b = second.value
                    val p = phase.value
                    if (synth != null) drawSynthwave(synth, a, b, p, unit(size)) else if (trees != null) drawForest(trees, a, b, p)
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

private class Mushroom(
    val cx: Float,
    val baseY: Float,
    val capW: Float,
    val capH: Float,
    val capY: Float,
    val stemW: Float,
    val hue: Float,
    val dome: Path,
    val stem: Path,
    val spots: List<Triple<Float, Float, Float>>,
    val stemSpots: List<Triple<Float, Float, Float>>,
    val index: Int,
    val depth: Float,
)

private class ForestShapes(size: Size, val stroke: Float) {
    val w = size.width
    val h = size.height
    val waterY = h * 0.66f
    val moonCenter = Offset(w * 0.44f, h * 0.23f)
    val moonRadius = h * 0.085f
    val stars: List<Triple<Float, Float, Float>>
    val mushrooms: List<Mushroom>
    val treeline = Path()
    val rock = Path()
    val fallLeft = w * 0.755f
    val fallRight = w * 0.9f
    val fallTop = h * 0.31f
    val streaks: List<Triple<Float, Float, Float>>
    val ripples: List<Triple<Float, Float, Float>>
    val ferns: List<Triple<Float, Float, Float>>
    val fireflies: List<Triple<Float, Float, Float>>

    init {
        val rnd = Random(21)
        stars = List(110) { Triple(rnd.nextFloat() * w, rnd.nextFloat() * waterY * 0.85f, 0.4f + rnd.nextFloat()) }
        val specs = listOf(
            floatArrayOf(0.13f, 0.78f, 0.115f, 0.30f, -18f),
            floatArrayOf(0.30f, 0.74f, 0.055f, 0.15f, 26f),
            floatArrayOf(0.40f, 0.71f, 0.032f, 0.09f, 8f),
            floatArrayOf(0.55f, 0.72f, 0.038f, 0.10f, -30f),
            floatArrayOf(0.65f, 0.75f, 0.062f, 0.17f, 34f),
            floatArrayOf(0.87f, 0.80f, 0.10f, 0.26f, -8f),
            floatArrayOf(0.03f, 0.74f, 0.042f, 0.12f, 20f),
            floatArrayOf(0.97f, 0.72f, 0.036f, 0.10f, -24f),
        )
        mushrooms = specs.mapIndexed { i, sp ->
            mushroom(sp[0] * w, sp[1] * h, sp[2] * w, sp[3] * h, sp[4], i, rnd)
        }
        treeline.moveTo(0f, waterY)
        var tx = 0f
        while (tx < w) {
            val step = w * (0.035f + rnd.nextFloat() * 0.055f)
            val bump = h * (0.04f + rnd.nextFloat() * 0.11f)
            treeline.quadraticTo(tx + step * 0.5f, waterY - bump, tx + step, waterY)
            tx += step
        }
        treeline.lineTo(w, waterY)
        treeline.close()
        rock.moveTo(w * 0.70f, waterY)
        rock.quadraticTo(w * 0.72f, h * 0.5f, w * 0.755f, fallTop)
        rock.lineTo(w * 0.78f, fallTop - h * 0.02f)
        rock.quadraticTo(w * 0.9f, fallTop - h * 0.07f, w, fallTop - h * 0.03f)
        rock.lineTo(w, waterY)
        rock.close()
        streaks = List(46) {
            Triple(
                fallLeft + rnd.nextFloat() * (fallRight - fallLeft),
                0.7f + rnd.nextFloat() * 1.1f,
                rnd.nextFloat(),
            )
        }
        ripples = List(9) {
            Triple(
                w * (0.18f + rnd.nextFloat() * 0.64f),
                waterY + h * (0.05f + rnd.nextFloat() * 0.3f),
                w * (0.045f + rnd.nextFloat() * 0.075f),
            )
        }
        ferns = List(26) {
            Triple(
                w * (if (rnd.nextBoolean()) rnd.nextFloat() * 0.22f else 0.78f + rnd.nextFloat() * 0.22f),
                h * (0.72f + rnd.nextFloat() * 0.26f),
                0.5f + rnd.nextFloat() * 0.9f,
            )
        }
        fireflies = List(30) {
            Triple(rnd.nextFloat() * w, h * 0.3f + rnd.nextFloat() * h * 0.62f, rnd.nextFloat())
        }
    }

    private fun mushroom(cx: Float, baseY: Float, capW: Float, stemH: Float, hue: Float, index: Int, rnd: Random): Mushroom {
        val capH = capW * 0.58f
        val capY = baseY - stemH
        val dome = Path().apply {
            moveTo(cx - capW, capY)
            arcTo(Rect(cx - capW, capY - capH, cx + capW, capY + capH), 180f, 180f, false)
            quadraticTo(cx, capY + capH * 0.26f, cx - capW, capY)
            close()
        }
        val sw = capW * 0.16f
        val stem = Path().apply {
            moveTo(cx - sw, capY + capH * 0.12f)
            quadraticTo(cx - sw * 0.75f, baseY - stemH * 0.32f, cx - sw * 1.9f, baseY)
            lineTo(cx + sw * 1.9f, baseY)
            quadraticTo(cx + sw * 0.75f, baseY - stemH * 0.32f, cx + sw, capY + capH * 0.12f)
            close()
        }
        val spots = List((capW / (w * 0.0035f)).toInt().coerceIn(10, 70)) {
            val a = (rnd.nextFloat() * 0.9f + 0.05f) * PI.toFloat()
            val r = 0.22f + rnd.nextFloat() * 0.72f
            Triple(
                cx - cos(a) * capW * r * 0.94f,
                capY - sin(a) * capH * r * 0.94f,
                capW * (0.008f + rnd.nextFloat() * 0.016f),
            )
        }
        val stemSpots = List((stemH / (h * 0.011f)).toInt().coerceIn(8, 46)) {
            val t = rnd.nextFloat()
            Triple(
                cx + (rnd.nextFloat() - 0.5f) * sw * (1.3f + t * 1.7f),
                capY + capH * 0.22f + t * (stemH - capH * 0.22f),
                capW * (0.006f + rnd.nextFloat() * 0.009f),
            )
        }
        return Mushroom(cx, baseY, capW, capH, capY, sw, hue, dome, stem, spots, stemSpots, index, capW / (w * 0.12f))
    }
}

private fun DrawScope.glowPath(path: Path, color: Color, width: Float, alpha: Float = 1f, dash: PathEffect? = null) {
    drawPath(path, color.copy(alpha = 0.09f * alpha), style = Stroke(width * 5f, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dash))
    drawPath(path, color.copy(alpha = 0.22f * alpha), style = Stroke(width * 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dash))
    drawPath(path, color.copy(alpha = alpha), style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dash))
}

private fun DrawScope.drawMushroom(m: Mushroom, a: Color, b: Color, phase: Float, mul: Float) {
    val cap = a.shiftHue(m.hue)
    val rim = b.shiftHue(m.hue * 0.6f)
    val pulse = 0.78f + 0.22f * sin(TWO_PI * (phase * 1.5f + m.index * 0.21f))
    val capCenter = Offset(m.cx, m.capY)
    drawCircle(
        Brush.radialGradient(listOf(cap.copy(alpha = 0.15f * pulse * mul), Color.Transparent), capCenter, m.capW * 2.3f),
        m.capW * 2.3f,
        capCenter,
    )
    drawPath(
        m.stem,
        Brush.verticalGradient(listOf(cap.copy(alpha = 0.42f * mul), Color.Black.copy(alpha = 0.92f)), m.capY, m.baseY),
    )
    m.stemSpots.forEach { (x, y, r) -> drawCircle(cap.copy(alpha = 0.7f * pulse * mul), r, Offset(x, y)) }
    drawPath(
        m.dome,
        Brush.radialGradient(
            listOf(cap.copy(alpha = 0.55f * mul), cap.copy(alpha = 0.18f * mul), Color.Black),
            Offset(m.cx, m.capY + m.capH * 0.12f),
            m.capW * 1.15f,
        ),
    )
    drawOval(
        Brush.radialGradient(
            listOf(rim.copy(alpha = 0.55f * pulse * mul), Color.Transparent),
            Offset(m.cx, m.capY + m.capH * 0.16f),
            m.capW,
        ),
        Offset(m.cx - m.capW, m.capY - m.capH * 0.12f),
        Size(m.capW * 2f, m.capH * 0.8f),
    )
    glowPath(m.dome, rim, m.capW * 0.035f, 0.85f * pulse * mul)
    m.spots.forEach { (x, y, r) ->
        drawCircle(cap.copy(alpha = 0.16f * mul), r * 3.4f, Offset(x, y))
        drawCircle(cap.copy(alpha = 0.9f * pulse * mul), r, Offset(x, y))
    }
}

private fun DrawScope.drawFern(x: Float, y: Float, scale: Float, color: Color, st: Float) {
    val len = st * 22f * scale
    val steps = 9
    for (k in 0..steps) {
        val t = k / steps.toFloat()
        val px = x + len * t * 0.5f
        val py = y - len * t
        val lf = len * 0.24f * (1f - t * 0.62f)
        val alpha = 0.5f * (1f - t * 0.35f)
        drawOval(color.copy(alpha = alpha), Offset(px - lf, py - lf * 0.32f), Size(lf * 1.7f, lf * 0.62f))
        drawOval(color.copy(alpha = alpha * 0.8f), Offset(px - lf * 0.15f, py - lf * 0.3f), Size(lf * 1.3f, lf * 0.5f))
    }
}

private fun DrawScope.drawForest(f: ForestShapes, a: Color, b: Color, phase: Float) {
    val w = f.w
    val h = f.h
    val st = f.stroke
    drawRect(Brush.verticalGradient(listOf(Color.Black, a.copy(alpha = 0.10f), Color.Black), 0f, h))
    f.stars.forEachIndexed { i, (x, y, s) ->
        val tw = 0.25f + 0.75f * abs(sin(TWO_PI * (phase * (0.5f + (i % 3) * 0.25f) + i * 0.137f)))
        drawCircle(b.copy(alpha = tw * 0.7f), st * 0.45f * s, Offset(x, y))
    }
    drawCircle(
        Brush.radialGradient(
            listOf(a.copy(alpha = 0.20f), a.copy(alpha = 0.06f), Color.Transparent),
            f.moonCenter,
            f.moonRadius * 4.4f,
        ),
        f.moonRadius * 4.4f,
        f.moonCenter,
    )
    drawCircle(
        Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.9f), a.copy(alpha = 0.8f), a.copy(alpha = 0.3f)),
            f.moonCenter + Offset(-f.moonRadius * 0.3f, -f.moonRadius * 0.3f),
            f.moonRadius * 1.7f,
        ),
        f.moonRadius,
        f.moonCenter,
    )
    listOf(
        floatArrayOf(-0.28f, -0.18f, 0.2f),
        floatArrayOf(0.3f, 0.12f, 0.14f),
        floatArrayOf(-0.08f, 0.42f, 0.22f),
        floatArrayOf(0.42f, -0.36f, 0.1f),
    ).forEach { c ->
        drawCircle(
            a.copy(alpha = 0.16f),
            f.moonRadius * c[2],
            f.moonCenter + Offset(f.moonRadius * c[0], f.moonRadius * c[1]),
        )
    }
    drawPath(f.treeline, Brush.verticalGradient(listOf(a.copy(alpha = 0.22f), Color.Black), f.waterY - h * 0.16f, f.waterY))
    glowPath(f.treeline, a, st * 0.5f, 0.28f)
    drawPath(f.rock, Color.Black)
    glowPath(f.rock, a, st * 0.6f, 0.4f)
    val curtainW = f.fallRight - f.fallLeft
    val curtain = Path().apply {
        moveTo(f.fallLeft, f.fallTop + h * 0.02f)
        quadraticTo((f.fallLeft + f.fallRight) / 2f, f.fallTop - h * 0.015f, f.fallRight, f.fallTop + h * 0.02f)
        lineTo(f.fallRight, f.waterY)
        lineTo(f.fallLeft, f.waterY)
        close()
    }
    clipPath(curtain) {
        drawRect(
            Brush.horizontalGradient(
                listOf(Color.Transparent, b.copy(alpha = 0.5f), Color.White.copy(alpha = 0.4f), b.copy(alpha = 0.5f), Color.Transparent),
                f.fallLeft,
                f.fallRight,
            ),
            Offset(f.fallLeft, f.fallTop - h * 0.02f),
            Size(curtainW, f.waterY - f.fallTop + h * 0.02f),
        )
        drawRect(
            Brush.verticalGradient(
                listOf(Color.Black.copy(alpha = 0.9f), Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.75f)),
                f.fallTop - h * 0.02f,
                f.waterY,
            ),
            Offset(f.fallLeft, f.fallTop - h * 0.02f),
            Size(curtainW, f.waterY - f.fallTop + h * 0.02f),
        )
        f.streaks.forEach { (x, speed, offset) ->
            val t = ((phase * speed + offset) % 1f)
            val y = f.fallTop + t * (f.waterY - f.fallTop)
            val tail = h * 0.055f
            drawLine(
                Color.White.copy(alpha = 0.45f * (1f - t * 0.5f)),
                Offset(x, y),
                Offset(x, y - tail),
                st * 0.7f,
                StrokeCap.Round,
            )
        }
    }
    val mist = Offset((f.fallLeft + f.fallRight) / 2f, f.waterY)
    drawCircle(
        Brush.radialGradient(
            listOf(b.copy(alpha = 0.3f + 0.08f * sin(TWO_PI * phase * 2f)), Color.Transparent),
            mist,
            w * 0.14f,
        ),
        w * 0.14f,
        mist,
    )
    drawRect(
        Brush.verticalGradient(listOf(a.copy(alpha = 0.12f), Color.Black), f.waterY, h),
        Offset(0f, f.waterY),
        Size(w, h - f.waterY),
    )
    drawLine(a.copy(alpha = 0.55f), Offset(0f, f.waterY), Offset(w, f.waterY), st * 0.7f)
    for (k in 0..13) {
        val y = f.waterY + (k + 1) * h * 0.026f
        val half = f.moonRadius * (0.3f + 0.9f * abs(sin(TWO_PI * (phase * 2f + k * 0.19f))))
        drawLine(
            a.copy(alpha = 0.4f - k * 0.025f),
            Offset(f.moonCenter.x - half, y),
            Offset(f.moonCenter.x + half, y),
            st * 0.7f,
            StrokeCap.Round,
        )
    }
    f.ripples.forEachIndexed { i, (cx, cy, r) ->
        for (k in 0..2) {
            val t = (phase * 2.4f + k / 3f + i * 0.17f) % 1f
            val rr = r * (0.15f + t)
            drawOval(
                (if ((i + k) % 2 == 0) a else b).copy(alpha = (1f - t) * 0.75f),
                Offset(cx - rr, cy - rr * 0.18f),
                Size(rr * 2f, rr * 0.36f),
                style = Stroke(st * 0.7f),
            )
        }
    }
    f.mushrooms.filter { it.depth < 0.6f }.forEach { m ->
        withTransform({ scale(1f, -0.5f, Offset(0f, m.baseY)) }) {
            drawMushroom(m, a, b, phase, 0.3f)
        }
    }
    drawRect(
        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)), f.waterY + h * 0.18f, h),
        Offset(0f, f.waterY + h * 0.18f),
        Size(w, h),
    )
    f.ferns.forEach { (x, y, sc) -> drawFern(x, y, sc, a.copy(alpha = 0.55f), st) }
    f.mushrooms.filter { it.depth >= 0.6f }.forEach { m -> drawMushroom(m, a, b, phase, 1f) }
    f.fireflies.forEachIndexed { i, (x, y, off) ->
        val ang = TWO_PI * (phase * (0.8f + (i % 2) * 0.4f) + off)
        val pos = Offset(x + sin(ang) * w * 0.011f, y + cos(ang * 1.3f) * h * 0.018f)
        val glow = 0.25f + 0.75f * abs(sin(TWO_PI * (phase * 1.6f + off)))
        drawCircle(b.copy(alpha = glow * 0.22f), st * 4f, pos)
        drawCircle(b.copy(alpha = glow), st * 0.7f, pos)
    }
    drawRect(
        Brush.radialGradient(
            listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)),
            Offset(w / 2f, h / 2f),
            (if (w > h) w else h) * 0.72f,
        ),
        Offset.Zero,
        Size(w, h),
    )
}
