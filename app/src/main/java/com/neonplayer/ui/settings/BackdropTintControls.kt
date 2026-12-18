package com.neonplayer.ui.settings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.neonplayer.R
import com.neonplayer.domain.model.AppSettings
import com.neonplayer.domain.model.BackdropTint
import com.neonplayer.ui.components.NeonChip
import com.neonplayer.ui.components.NeonSlider
import com.neonplayer.ui.main.MainViewModel
import com.neonplayer.ui.theme.Neon
import com.neonplayer.ui.theme.NeonType
import kotlin.math.roundToInt

@Composable
fun BackdropTintControls(
    vm: MainViewModel,
    settings: AppSettings,
    onHueDrag: (Boolean) -> Unit = {},
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.backdrop_tint_title),
            style = NeonType.BodySmall,
            color = Neon.palette.textSecondary,
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BackdropTint.entries.forEach { tint ->
                NeonChip(
                    text = stringResource(
                        when (tint) {
                            BackdropTint.OFF -> R.string.backdrop_tint_off
                            BackdropTint.ALBUM_ART -> R.string.backdrop_tint_art
                            BackdropTint.HUE -> R.string.backdrop_tint_hue
                        },
                    ),
                    selected = settings.backdropTint == tint,
                    onClick = { vm.updateSettings { it.copy(backdropTint = tint) } },
                )
            }
        }
        if (settings.backdropTint == BackdropTint.HUE) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.backdrop_hue_value, settings.backdropHue),
                style = NeonType.BodySmall,
                color = Neon.palette.textSecondary,
            )
            NeonSlider(
                value = settings.backdropHue.toFloat(),
                onValueChange = { value -> vm.updateSettings { it.copy(backdropHue = value.roundToInt().coerceIn(0, 360)) } },
                onValueChangeStart = { onHueDrag(true) },
                onValueChangeFinished = { onHueDrag(false) },
                valueRange = 0f..360f,
                color = Color.hsv(settings.backdropHue.toFloat() % 360f, 0.85f, 1f),
                deadZone = 72.dp,
            )
        }
    }
}
