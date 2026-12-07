package com.neonplayer.ui.visualizer

import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.neonplayer.data.art.ArtModel
import com.neonplayer.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

private const val LEVELS = 8
private const val MIN_DISTANCE = 90f
private const val MIN_VALUE = 0.4f
private const val SAMPLE_SIZE = 48

@Composable
fun rememberArtAccents(track: Track?, enabled: Boolean): Pair<Color, Color>? {
    val context = LocalContext.current
    var accents by remember(track?.uri, enabled) { mutableStateOf<Pair<Color, Color>?>(null) }
    LaunchedEffect(track?.uri, enabled) {
        val uri = track?.uri
        if (!enabled || uri == null) {
            accents = null
            return@LaunchedEffect
        }
        accents = withContext(Dispatchers.Default) { computeAccents(context, uri) }
    }
    return accents
}

private suspend fun computeAccents(context: Context, trackUri: String): Pair<Color, Color>? {
    val request = ImageRequest.Builder(context)
        .data(ArtModel(trackUri))
        .size(SAMPLE_SIZE)
        .allowHardware(false)
        .build()
    val result = runCatching { SingletonImageLoader.get(context).execute(request) }.getOrNull() as? SuccessResult
        ?: return null
    val bitmap = runCatching { result.image.toBitmap() }.getOrNull() ?: return null
    if (bitmap.width <= 0 || bitmap.height <= 0) return null
    val count = IntArray(LEVELS * LEVELS * LEVELS)
    val rSum = LongArray(count.size)
    val gSum = LongArray(count.size)
    val bSum = LongArray(count.size)
    val hsv = FloatArray(3)
    val saturation = FloatArray(count.size)
    for (y in 0 until bitmap.height) {
        for (x in 0 until bitmap.width) {
            val pixel = bitmap.getPixel(x, y)
            if (AndroidColor.alpha(pixel) < 32) continue
            val r = AndroidColor.red(pixel)
            val g = AndroidColor.green(pixel)
            val b = AndroidColor.blue(pixel)
            val index = ((r * LEVELS / 256) * LEVELS + (g * LEVELS / 256)) * LEVELS + (b * LEVELS / 256)
            AndroidColor.colorToHSV(pixel, hsv)
            count[index]++
            rSum[index] += r.toLong()
            gSum[index] += g.toLong()
            bSum[index] += b.toLong()
            saturation[index] += hsv[1]
        }
    }
    fun weightOf(i: Int) = count[i] * (1f + saturation[i] / count[i].coerceAtLeast(1))
    fun colorOf(i: Int) = intArrayOf(
        (rSum[i] / count[i]).toInt(),
        (gSum[i] / count[i]).toInt(),
        (bSum[i] / count[i]).toInt(),
    )
    val used = count.indices.filter { count[it] > 0 }.sortedByDescending { weightOf(it) }
    val first = used.firstOrNull() ?: return null
    val firstRgb = colorOf(first)
    val second = used.firstOrNull { distance(colorOf(it), firstRgb) >= MIN_DISTANCE }
    val secondRgb = second?.let { colorOf(it) } ?: firstRgb
    return legible(firstRgb) to legible(secondRgb)
}

private fun distance(a: IntArray, b: IntArray): Float {
    val dr = a[0] - b[0]
    val dg = a[1] - b[1]
    val db = a[2] - b[2]
    return sqrt((dr * dr + dg * dg + db * db).toFloat())
}

private fun legible(rgb: IntArray): Color {
    val hsv = FloatArray(3)
    AndroidColor.RGBToHSV(rgb[0], rgb[1], rgb[2], hsv)
    if (hsv[2] < MIN_VALUE) hsv[2] = MIN_VALUE
    return Color(AndroidColor.HSVToColor(hsv))
}
