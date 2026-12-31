package tr.radyo.player.ui

import tr.radyo.core.tx
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import tr.radyo.player.PlaybackService
import tr.radyo.player.data.Settings

/** The equalizer of the radio that is playing: on/off, presets and a slider for every band. Saved for the next time. */
@Composable
internal fun EqualizerDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val eq = remember { PlaybackService.equalizer }
    if (eq == null) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(tx("Ekolayzır")) },
            text = { Text(tx("Ekolayzır, bir radyo çalarken ayarlanır. Önce bir radyo başlatın.")) },
            confirmButton = { TextButton(onDismiss) { Text(tx("Tamam")) } },
        )
        return
    }
    val bands = eq.numberOfBands.toInt()
    val range = eq.bandLevelRange
    val min = range[0].toFloat()
    val max = range[1].toFloat()
    var on by remember { mutableStateOf(eq.enabled) }
    val levels = remember { mutableStateListOf<Int>().apply { for (b in 0 until bands) add(eq.getBandLevel(b.toShort()).toInt()) } }
    fun save() = Settings.setEq(ctx, on, levels.toList())
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tx("Ekolayzır")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tx("Açık"), Modifier.weight(1f))
                    Switch(on, { on = it; eq.enabled = it; save() })
                }
                val presets = eq.numberOfPresets.toInt()
                if (presets > 0) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed((0 until presets).map { eq.getPresetName(it.toShort()) }) { i, name ->
                        FilterChip(false, {
                            runCatching { eq.usePreset(i.toShort()) }
                            for (b in 0 until bands) levels[b] = eq.getBandLevel(b.toShort()).toInt()
                            on = true; eq.enabled = true; save()
                        }, label = { Text(name) })
                    }
                }
                for (b in 0 until bands) {
                    val hz = eq.getCenterFreq(b.toShort()) / 1000
                    Text(if (hz >= 1000) "${hz / 1000} kHz" else "$hz Hz", style = MaterialTheme.typography.bodySmall, color = Quiet)
                    Slider(
                        levels[b].toFloat(), { levels[b] = it.toInt(); eq.setBandLevel(b.toShort(), it.toInt().toShort()) },
                        Modifier.fillMaxWidth(), valueRange = min..max, onValueChangeFinished = { save() },
                    )
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text(tx("Tamam")) } },
    )
}
