package com.neonplayer.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import com.neonplayer.ui.theme.NeonShapes
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.neonplayer.BuildConfig
import com.neonplayer.R
import com.neonplayer.domain.model.AccentMode
import com.neonplayer.ui.theme.LocalThemeExpansions
import com.neonplayer.domain.model.AppSettings
import com.neonplayer.domain.model.OrientationLock
import com.neonplayer.domain.model.ReplayGainMode
import com.neonplayer.domain.model.ScanState
import com.neonplayer.domain.model.StageLayout
import com.neonplayer.domain.model.VisualizerStyle
import com.neonplayer.ui.backdrop.BackdropCatalog
import com.neonplayer.ui.backdrop.BackdropKind
import com.neonplayer.ui.components.FlatIconButton
import com.neonplayer.ui.components.GlassButton
import com.neonplayer.ui.components.NeonCard
import com.neonplayer.ui.components.NeonChip
import com.neonplayer.ui.components.NeonIconButton
import com.neonplayer.ui.components.NeonSlider
import com.neonplayer.ui.components.NeonSwitch
import com.neonplayer.ui.components.NeonTextButton
import com.neonplayer.ui.components.SectionLabel
import com.neonplayer.ui.components.SettingRow
import com.neonplayer.ui.components.gridTexture
import com.neonplayer.ui.components.label
import com.neonplayer.ui.library.ScanStatusText
import com.neonplayer.ui.main.MainViewModel
import com.neonplayer.ui.main.Overlay
import com.neonplayer.ui.theme.Neon
import com.neonplayer.ui.theme.NeonType

@Composable
fun SettingsScreen(
    vm: MainViewModel,
    onClose: () -> Unit,
    huePreview: Boolean = false,
    onHueDrag: (Boolean) -> Unit = {},
) {
    val palette = Neon.palette
    val settings by vm.settings.collectAsStateWithLifecycle()
    val scanState by vm.scanState.collectAsStateWithLifecycle()
    val folderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri -> if (uri != null) vm.importFolder(uri) }
    val panelAlpha by animateFloatAsState(
        targetValue = if (huePreview) 0.10f else 1f,
        animationSpec = tween(220),
        label = "huePreview",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(panelAlpha)
            .background(palette.base0.copy(alpha = 0.92f))
            .gridTexture(palette.primary.copy(alpha = 0.035f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NeonIconButton(
                        icon = Icons.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.settings_close),
                        onClick = onClose,
                        size = 34.dp,
                    )
                    SectionLabel(text = stringResource(R.string.label_settings), color = palette.primary)
                }
                Spacer(Modifier.height(8.dp))
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val landscape = maxWidth > maxHeight
                    val leftScroll = rememberScrollState()
                    val rightScroll = rememberScrollState()
                    val scope = rememberCoroutineScope()
                    if (landscape) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(leftScroll),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                AppearanceSection(vm, settings)
                                BackdropSection(vm, settings, onHueDrag = onHueDrag)
                                VisualizerSection(vm, settings)
                                DisplaySection(vm, settings)
                            }
                            ScrollGrabStrip(
                                onDrag = { delta ->
                                    scope.launch {
                                        leftScroll.scrollBy(-delta)
                                        rightScroll.scrollBy(-delta)
                                    }
                                },
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .verticalScroll(rightScroll),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                StageSection(vm, settings)
                                PlaybackSection(vm, settings)
                                LibrarySection(
                                    vm = vm,
                                    scanState = scanState,
                                    onAddFolder = { folderLauncher.launch(null) },
                                )
                                LanguageSection(vm, settings)
                                AboutSection()
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AppearanceSection(vm, settings)
                            BackdropSection(vm, settings, onHueDrag = onHueDrag)
                            VisualizerSection(vm, settings)
                            StageSection(vm, settings)
                            PlaybackSection(vm, settings)
                            DisplaySection(vm, settings)
                            LibrarySection(
                                vm = vm,
                                scanState = scanState,
                                onAddFolder = { folderLauncher.launch(null) },
                            )
                            LanguageSection(vm, settings)
                            AboutSection()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    NeonCard(modifier = Modifier.fillMaxWidth(), glow = false) {
        SectionLabel(text = title)
        Spacer(Modifier.height(6.dp))
        content()
    }
}

@Composable
private fun HueRow(
    label: String,
    hue: Int,
    color: Color,
    onChange: (Int) -> Unit,
) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = NeonType.BodySmall,
                color = Neon.palette.textSecondary,
                modifier = Modifier.weight(1f),
            )
            HueField(value = hue, onChange = onChange)
        }
        NeonSlider(
            value = hue.toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(0, 360)) },
            valueRange = 0f..360f,
            color = color,
            thumbRadius = 11.dp,
            trackHeight = 8.dp,
        )
    }
}

@Composable
private fun HueField(value: Int, onChange: (Int) -> Unit) {
    var text by remember { mutableStateOf(value.toString()) }
    LaunchedEffect(value) {
        if (text.toIntOrNull() != value) text = value.toString()
    }
    BasicTextField(
        value = text,
        onValueChange = { raw ->
            val digits = raw.filter { it.isDigit() }.take(3)
            text = digits
            digits.toIntOrNull()?.let { onChange(it.coerceIn(0, 360)) }
        },
        singleLine = true,
        textStyle = NeonType.MonoBody.copy(
            color = Neon.palette.textPrimary,
            textAlign = TextAlign.Center,
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.width(64.dp),
        decorationBox = { inner ->
            Box(
                modifier = Modifier
                    .background(Neon.palette.surfaceHigh, RoundedCornerShape(NeonShapes.SmallRadius))
                    .border(1.dp, Neon.palette.border, RoundedCornerShape(NeonShapes.SmallRadius))
                    .padding(vertical = 6.dp, horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) { inner() }
        },
    )
}

@Composable
private fun ChipRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
private fun AppearanceSection(vm: MainViewModel, settings: AppSettings) {
    val context = LocalContext.current
    SettingsSection(title = stringResource(R.string.label_appearance)) {
        SettingRow(
            title = stringResource(R.string.settings_glass_icons),
            trailing = {
                NeonSwitch(
                    checked = settings.glassIcons,
                    onCheckedChange = { value ->
                        vm.updateSettings { it.copy(glassIcons = value) }
                    },
                )
            },
        )
        Row(
            modifier = Modifier.padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassButton(
                icon = Icons.Rounded.GraphicEq,
                contentDescription = stringResource(R.string.settings_glass_preview),
                onClick = { vm.updateSettings { it.copy(glassIcons = true) } },
                size = 40.dp,
                active = settings.glassIcons,
            )
            FlatIconButton(
                icon = Icons.Rounded.GraphicEq,
                contentDescription = stringResource(R.string.settings_flat_preview),
                onClick = { vm.updateSettings { it.copy(glassIcons = false) } },
                size = 40.dp,
                active = !settings.glassIcons,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.settings_theme_accent),
            style = NeonType.BodySmall,
            color = Neon.palette.textSecondary,
        )
        Spacer(Modifier.height(4.dp))
        ChipRow {
            AccentMode.entries.forEach { mode ->
                NeonChip(
                    text = mode.label(context),
                    selected = settings.accent == mode.name,
                    onClick = { vm.updateSettings { it.copy(accent = mode.name) } },
                )
            }
            LocalThemeExpansions.current.forEach { expansion ->
                NeonChip(
                    text = expansion.label,
                    selected = settings.accent == expansion.accentId,
                    onClick = { vm.updateSettings { it.copy(accent = expansion.accentId) } },
                )
            }
        }
        if (settings.accent == AccentMode.CUSTOM.name) {
            Spacer(Modifier.height(6.dp))
            HueRow(
                label = stringResource(R.string.settings_custom_primary),
                hue = settings.customHuePrimary,
                color = Neon.palette.primary,
                onChange = { value -> vm.updateSettings { it.copy(customHuePrimary = value) } },
            )
            HueRow(
                label = stringResource(R.string.settings_custom_secondary),
                hue = settings.customHueSecondary,
                color = Neon.palette.secondary,
                onChange = { value -> vm.updateSettings { it.copy(customHueSecondary = value) } },
            )
            SettingRow(
                title = stringResource(R.string.settings_theme_art_colors),
                subtitle = stringResource(R.string.settings_theme_art_colors_sub),
                trailing = {
                    NeonSwitch(
                        checked = settings.themeArtColors,
                        onCheckedChange = { value ->
                            vm.updateSettings { it.copy(themeArtColors = value) }
                        },
                    )
                },
            )
            Text(
                text = stringResource(R.string.settings_custom_hint),
                style = NeonType.BodySmall,
                color = Neon.palette.textMuted,
            )
        }
        SettingRow(
            title = stringResource(R.string.settings_reduce_motion),
            subtitle = stringResource(R.string.settings_reduce_motion_sub),
            trailing = {
                NeonSwitch(
                    checked = settings.reduceMotion,
                    onCheckedChange = { value ->
                        vm.updateSettings { it.copy(reduceMotion = value) }
                    },
                )
            },
        )
    }
}

@Composable
private fun ScrollGrabStrip(onDrag: (Float) -> Unit) {
    val palette = Neon.palette
    var active by remember { mutableStateOf(false) }
    val glow by animateFloatAsState(if (active) 1f else 0.6f, tween(160), label = "grabGlow")
    Canvas(
        modifier = Modifier
            .fillMaxHeight()
            .width(16.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    active = true
                    down.consume()
                    var last = down.position.y
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val dy = change.position.y - last
                        last = change.position.y
                        if (dy != 0f) onDrag(dy)
                        change.consume()
                    }
                    active = false
                }
            },
    ) {
        val barW = 5.dp.toPx()
        val pad = 6.dp.toPx()
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(
                    palette.primary.copy(alpha = 0.70f * glow),
                    palette.secondary.copy(alpha = 0.70f * glow),
                ),
            ),
            topLeft = Offset((size.width - barW) / 2f, pad),
            size = Size(barW, (size.height - pad * 2f).coerceAtLeast(1f)),
            cornerRadius = CornerRadius(barW / 2f, barW / 2f),
        )
        val gripR = 1.3.dp.toPx()
        val gap = 4.dp.toPx()
        for (k in -1..1) {
            drawCircle(
                color = palette.base0.copy(alpha = 0.9f),
                radius = gripR,
                center = Offset(size.width / 2f, size.height / 2f + k * gap),
            )
        }
    }
}

@Composable
private fun BackdropSection(
    vm: MainViewModel,
    settings: AppSettings,
    onHueDrag: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val current = BackdropCatalog.resolve(context, settings.backdropId, settings.customBackdrops)
    SettingsSection(title = stringResource(R.string.label_backdrops)) {
        SettingRow(
            title = current.label,
            subtitle = stringResource(R.string.settings_backdrop_current),
            trailing = {
                NeonTextButton(
                    text = stringResource(R.string.action_choose),
                    onClick = { vm.openOverlay(Overlay.BACKDROPS) },
                )
            },
        )
        Spacer(Modifier.height(4.dp))
        if (current.kind == BackdropKind.SCENE) {
            BackdropTintControls(vm, settings, onHueDrag)
            Spacer(Modifier.height(8.dp))
        }
        Text(
            text = stringResource(
                R.string.settings_dim_percent,
                (settings.backdropDim * 100f).toInt(),
            ),
            style = NeonType.BodySmall,
            color = Neon.palette.textSecondary,
        )
        NeonSlider(
            value = settings.backdropDim,
            onValueChange = { value -> vm.updateSettings { it.copy(backdropDim = value) } },
            valueRange = 0f..0.8f,
        )
        SettingRow(
            title = stringResource(R.string.settings_vignette),
            trailing = {
                NeonSwitch(
                    checked = settings.backdropVignette,
                    onCheckedChange = { value ->
                        vm.updateSettings { it.copy(backdropVignette = value) }
                    },
                )
            },
        )
        SettingRow(
            title = stringResource(R.string.settings_battery_saver),
            subtitle = stringResource(R.string.settings_battery_saver_sub),
            trailing = {
                NeonSwitch(
                    checked = settings.batterySaver,
                    onCheckedChange = { value ->
                        vm.updateSettings { it.copy(batterySaver = value) }
                    },
                )
            },
        )
    }
}

@Composable
private fun VisualizerSection(vm: MainViewModel, settings: AppSettings) {
    val context = LocalContext.current
    SettingsSection(title = stringResource(R.string.label_visualizer)) {
        ChipRow {
            VisualizerStyle.entries.forEach { style ->
                NeonChip(
                    text = style.label(context),
                    selected = settings.visualizer == style,
                    onClick = { vm.updateSettings { it.copy(visualizer = style) } },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(
                R.string.settings_sensitivity,
                "%.1f".format(settings.visualizerSensitivity),
            ),
            style = NeonType.BodySmall,
            color = Neon.palette.textSecondary,
        )
        NeonSlider(
            value = settings.visualizerSensitivity,
            onValueChange = { value -> vm.updateSettings { it.copy(visualizerSensitivity = value) } },
            valueRange = 0.5f..2f,
        )
        SettingRow(
            title = stringResource(R.string.settings_art_colors),
            trailing = {
                NeonSwitch(
                    checked = settings.visualizerArtColors,
                    onCheckedChange = { value ->
                        vm.updateSettings { it.copy(visualizerArtColors = value) }
                    },
                )
            },
        )
    }
}

@Composable
private fun StageSection(vm: MainViewModel, settings: AppSettings) {
    val context = LocalContext.current
    SettingsSection(title = stringResource(R.string.label_stage_mode)) {
        ChipRow {
            StageLayout.entries.forEach { layout ->
                NeonChip(
                    text = layout.label(context),
                    selected = settings.stageLayout == layout,
                    onClick = { vm.updateSettings { it.copy(stageLayout = layout) } },
                )
            }
        }
        SettingRow(
            title = stringResource(R.string.settings_show_album),
            trailing = {
                NeonSwitch(
                    checked = settings.stageShowAlbum,
                    onCheckedChange = { value ->
                        vm.updateSettings { it.copy(stageShowAlbum = value) }
                    },
                )
            },
        )
        SettingRow(
            title = stringResource(R.string.settings_glow_sweep),
            trailing = {
                NeonSwitch(
                    checked = settings.stageGlowSweep,
                    onCheckedChange = { value ->
                        vm.updateSettings { it.copy(stageGlowSweep = value) }
                    },
                )
            },
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.settings_auto_stage),
            style = NeonType.BodySmall,
            color = Neon.palette.textSecondary,
        )
        Spacer(Modifier.height(4.dp))
        ChipRow {
            AUTO_STAGE_OPTIONS.forEach { seconds ->
                NeonChip(
                    text = autoStageLabel(seconds),
                    selected = settings.autoStageSeconds == seconds,
                    onClick = { vm.updateSettings { it.copy(autoStageSeconds = seconds) } },
                )
            }
        }
        SettingRow(
            title = stringResource(R.string.settings_keep_screen_on),
            subtitle = stringResource(R.string.settings_keep_screen_on_sub),
            trailing = {
                NeonSwitch(
                    checked = settings.keepScreenOnWhilePlaying,
                    onCheckedChange = { value ->
                        vm.updateSettings { it.copy(keepScreenOnWhilePlaying = value) }
                    },
                )
            },
        )
        SettingRow(
            title = stringResource(R.string.settings_burn_in),
            subtitle = stringResource(R.string.settings_burn_in_sub),
            trailing = {
                NeonSwitch(
                    checked = settings.burnInProtection,
                    onCheckedChange = { value ->
                        vm.updateSettings { it.copy(burnInProtection = value) }
                    },
                )
            },
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.settings_dim_after),
            style = NeonType.BodySmall,
            color = Neon.palette.textSecondary,
        )
        Spacer(Modifier.height(4.dp))
        ChipRow {
            DIM_AFTER_OPTIONS.forEach { minutes ->
                NeonChip(
                    text = if (minutes == 0) {
                        stringResource(R.string.action_off)
                    } else {
                        stringResource(R.string.settings_minutes_short, minutes)
                    },
                    selected = settings.dimAfterMinutes == minutes,
                    onClick = { vm.updateSettings { it.copy(dimAfterMinutes = minutes) } },
                )
            }
        }
    }
}

@Composable
private fun PlaybackSection(vm: MainViewModel, settings: AppSettings) {
    val context = LocalContext.current
    SettingsSection(title = stringResource(R.string.label_playback)) {
        Text(
            text = stringResource(R.string.settings_crossfade),
            style = NeonType.BodySmall,
            color = Neon.palette.textSecondary,
        )
        Spacer(Modifier.height(4.dp))
        ChipRow {
            CROSSFADE_OPTIONS.forEach { ms ->
                NeonChip(
                    text = if (ms == 0) {
                        stringResource(R.string.action_off)
                    } else {
                        stringResource(R.string.settings_seconds_short, ms / 1000)
                    },
                    selected = settings.crossfadeMs == ms,
                    onClick = { vm.updateSettings { it.copy(crossfadeMs = ms) } },
                )
            }
        }
        Text(
            text = stringResource(R.string.settings_crossfade_sub),
            style = NeonType.BodySmall,
            color = Neon.palette.textMuted,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.settings_replay_gain),
            style = NeonType.BodySmall,
            color = Neon.palette.textSecondary,
        )
        Spacer(Modifier.height(4.dp))
        ChipRow {
            ReplayGainMode.entries.forEach { mode ->
                NeonChip(
                    text = mode.label(context),
                    selected = settings.replayGain == mode,
                    onClick = { vm.updateSettings { it.copy(replayGain = mode) } },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.settings_sleep_timer),
            style = NeonType.BodySmall,
            color = Neon.palette.textSecondary,
        )
        Spacer(Modifier.height(4.dp))
        ChipRow {
            NeonChip(
                text = stringResource(R.string.action_off),
                selected = false,
                onClick = { vm.cancelSleepTimer() },
            )
            SLEEP_OPTIONS.forEach { minutes ->
                NeonChip(
                    text = stringResource(R.string.settings_sleep_min, minutes),
                    selected = false,
                    onClick = { vm.startSleepTimer(minutes) },
                )
            }
            NeonChip(
                text = stringResource(R.string.settings_sleep_end_of_track),
                selected = false,
                onClick = { vm.startSleepTimerEndOfTrack() },
            )
        }
        Spacer(Modifier.height(6.dp))
        NeonTextButton(
            text = stringResource(R.string.label_equalizer),
            icon = Icons.Rounded.GraphicEq,
            onClick = { vm.openOverlay(Overlay.EQUALIZER) },
        )
    }
}

@Composable
private fun DisplaySection(vm: MainViewModel, settings: AppSettings) {
    val context = LocalContext.current
    SettingsSection(title = stringResource(R.string.label_display)) {
        ChipRow {
            OrientationLock.entries.forEach { lock ->
                NeonChip(
                    text = lock.label(context),
                    selected = settings.orientation == lock,
                    onClick = { vm.updateSettings { it.copy(orientation = lock) } },
                )
            }
        }
    }
}

@Composable
private fun LibrarySection(
    vm: MainViewModel,
    scanState: ScanState,
    onAddFolder: () -> Unit,
) {
    SettingsSection(title = stringResource(R.string.label_library)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NeonTextButton(
                text = stringResource(R.string.settings_rescan_now),
                icon = Icons.Rounded.Refresh,
                primary = true,
                onClick = vm::rescan,
            )
            NeonTextButton(
                text = stringResource(R.string.settings_add_folder),
                icon = Icons.Rounded.CreateNewFolder,
                onClick = onAddFolder,
            )
        }
        Spacer(Modifier.height(6.dp))
        ScanStatusText(scanState = scanState)
        Spacer(Modifier.height(10.dp))
        val context = LocalContext.current
        var storageGranted by remember {
            mutableStateOf(
                Build.VERSION.SDK_INT < Build.VERSION_CODES.R ||
                    Environment.isExternalStorageManager(),
            )
        }
        SettingRow(
            title = stringResource(R.string.settings_storage_access),
            subtitle = stringResource(R.string.settings_storage_access_hint),
            trailing = {
                NeonSwitch(
                    checked = storageGranted,
                    onCheckedChange = {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                            Uri.parse("package:${context.packageName}"),
                        )
                        runCatching { context.startActivity(intent) }
                        storageGranted = Environment.isExternalStorageManager()
                    },
                )
            },
        )
    }
}

@Composable
private fun LanguageSection(vm: MainViewModel, settings: AppSettings) {
    val context = LocalContext.current
    SettingsSection(title = stringResource(R.string.label_language)) {
        SettingRow(
            title = stringResource(R.string.settings_language_sub),
            subtitle = stringResource(R.string.settings_language_note),
        )
        Spacer(Modifier.height(4.dp))
        ChipRow {
            LANGUAGE_OPTIONS.forEach { option ->
                NeonChip(
                    text = context.getString(option.labelRes),
                    selected = settings.language == option.tag,
                    onClick = { vm.updateSettings { it.copy(language = option.tag) } },
                )
            }
        }
    }
}

@Composable
private fun AboutSection() {
    val palette = Neon.palette
    SettingsSection(title = stringResource(R.string.label_about)) {
        Text(
            text = stringResource(
                R.string.settings_version,
                BuildConfig.VERSION_NAME,
                BuildConfig.VERSION_CODE,
            ),
            style = NeonType.Body,
            color = palette.textPrimary,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.settings_backdrop_path),
            style = NeonType.BodySmall,
            color = palette.textMuted,
        )
    }
}

@Composable
private fun autoStageLabel(seconds: Int): String = when {
    seconds <= 0 -> stringResource(R.string.action_off)
    seconds < 60 -> stringResource(R.string.settings_seconds_short, seconds)
    else -> stringResource(R.string.settings_minutes_short, seconds / 60)
}

private data class LanguageOption(val tag: String, @StringRes val labelRes: Int)

private val LANGUAGE_OPTIONS = listOf(
    LanguageOption("", R.string.lang_system),
    LanguageOption("en", R.string.lang_en),
    LanguageOption("es", R.string.lang_es),
    LanguageOption("pt-BR", R.string.lang_pt_br),
    LanguageOption("fr", R.string.lang_fr),
    LanguageOption("de", R.string.lang_de),
    LanguageOption("it", R.string.lang_it),
    LanguageOption("ru", R.string.lang_ru),
    LanguageOption("pl", R.string.lang_pl),
    LanguageOption("tr", R.string.lang_tr),
    LanguageOption("hi", R.string.lang_hi),
    LanguageOption("zh-TW", R.string.lang_zh_tw),
    LanguageOption("zh-CN", R.string.lang_zh_cn),
    LanguageOption("ja", R.string.lang_ja),
    LanguageOption("ko", R.string.lang_ko),
    LanguageOption("id", R.string.lang_id),
)

private val AUTO_STAGE_OPTIONS = listOf(0, 15, 30, 60, 120, 300)
private val SLEEP_OPTIONS = listOf(15, 30, 45, 60, 90)
private val DIM_AFTER_OPTIONS = listOf(0, 1, 5, 10, 30)
private val CROSSFADE_OPTIONS = listOf(0, 2000, 4000, 6000, 8000)
