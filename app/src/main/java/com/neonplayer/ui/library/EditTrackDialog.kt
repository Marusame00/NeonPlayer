package com.neonplayer.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.neonplayer.R
import com.neonplayer.domain.model.Track
import com.neonplayer.ui.components.NeonIconButton
import com.neonplayer.ui.components.NeonTextButton
import com.neonplayer.ui.theme.Neon
import com.neonplayer.ui.theme.NeonType

@Composable
fun EditTrackDialog(
    tracks: List<Track>,
    startIndex: Int,
    onSave: (id: Long, title: String, artist: String, album: String, albumArtist: String, trackNumber: Int, discNumber: Int, year: Int) -> Unit,
    onSaveToFile: (id: Long, title: String, artist: String, album: String, albumArtist: String, trackNumber: Int, discNumber: Int, year: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = Neon.palette
    val rows = remember { tracks.toMutableStateList() }
    var index by remember { mutableIntStateOf(startIndex.coerceIn(0, tracks.lastIndex)) }
    val current = rows[index]
    var title by remember(index) { mutableStateOf(current.title) }
    var artist by remember(index) { mutableStateOf(current.artist) }
    var album by remember(index) { mutableStateOf(current.album) }
    var albumArtist by remember(index) { mutableStateOf(current.albumArtist) }
    var trackNo by remember(index) { mutableStateOf(current.trackNumber.takeIf { it > 0 }?.toString().orEmpty()) }
    var discNo by remember(index) { mutableStateOf(current.discNumber.takeIf { it > 0 }?.toString().orEmpty()) }
    var year by remember(index) { mutableStateOf(current.year.takeIf { it > 0 }?.toString().orEmpty()) }

    fun commit() {
        val updated = current.copy(
            title = title.trim().ifBlank { current.title },
            artist = artist.trim(),
            album = album.trim(),
            albumArtist = albumArtist.trim(),
            trackNumber = trackNo.toIntOrNull() ?: 0,
            discNumber = discNo.toIntOrNull() ?: 0,
            year = year.toIntOrNull() ?: 0,
        )
        if (updated != current) {
            rows[index] = updated
            onSave(
                updated.id, updated.title, updated.artist, updated.album, updated.albumArtist,
                updated.trackNumber, updated.discNumber, updated.year,
            )
        }
    }

    fun advance() {
        commit()
        if (index < rows.lastIndex) index += 1
    }

    NeonDialog(
        title = stringResource(R.string.track_edit),
        onDismiss = onDismiss,
        confirmLabel = stringResource(R.string.action_save),
        titleActions = {
            NeonIconButton(
                icon = Icons.Rounded.KeyboardArrowUp,
                contentDescription = stringResource(R.string.edit_previous),
                onClick = {
                    commit()
                    index -= 1
                },
                enabled = index > 0,
                active = true,
            )
            NeonIconButton(
                icon = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(R.string.edit_next),
                onClick = {
                    commit()
                    index += 1
                },
                enabled = index < rows.lastIndex,
                active = true,
            )
            Text(
                text = stringResource(R.string.edit_position, index + 1, rows.size),
                style = NeonType.Label,
                color = palette.textMuted,
            )
        },
        onConfirm = {
            commit()
            onDismiss()
        },
        secondaryAction = {
            NeonTextButton(
                text = stringResource(R.string.action_save_to_file),
                onClick = {
                    commit()
                    val saved = rows[index]
                    onSaveToFile(
                        saved.id, saved.title, saved.artist, saved.album, saved.albumArtist,
                        saved.trackNumber, saved.discNumber, saved.year,
                    )
                    onDismiss()
                },
            )
        },
    ) {
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) { EditField(R.string.track_info_title, title, onDone = ::advance) { title = it } }
            Column(Modifier.weight(1f)) { EditField(R.string.track_info_artist, artist, onDone = ::advance) { artist = it } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) { EditField(R.string.track_info_album, album, onDone = ::advance) { album = it } }
            Column(Modifier.weight(1f)) { EditField(R.string.track_info_album_artist, albumArtist, onDone = ::advance) { albumArtist = it } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                EditField(R.string.track_info_track_no, trackNo, numeric = true, onDone = ::advance) { trackNo = it.filter(Char::isDigit).take(4) }
            }
            Column(Modifier.weight(1f)) {
                EditField(R.string.track_info_disc_no, discNo, numeric = true, onDone = ::advance) { discNo = it.filter(Char::isDigit).take(3) }
            }
            Column(Modifier.weight(1f)) {
                EditField(R.string.track_info_year, year, numeric = true, onDone = ::advance) { year = it.filter(Char::isDigit).take(4) }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.edit_hint),
            style = NeonType.BodySmall,
            color = palette.textMuted,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.edit_save_modes),
            style = NeonType.BodySmall,
            color = palette.textMuted,
        )
    }
}

@Composable
private fun EditField(
    labelRes: Int,
    value: String,
    numeric: Boolean = false,
    onDone: () -> Unit,
    onChange: (String) -> Unit,
) {
    val palette = Neon.palette
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(text = stringResource(labelRes).uppercase(), style = NeonType.Label, color = palette.textMuted)
        Spacer(Modifier.height(2.dp))
        NeonTextField(value = value, onValueChange = onChange, numeric = numeric, onDone = onDone)
    }
}
