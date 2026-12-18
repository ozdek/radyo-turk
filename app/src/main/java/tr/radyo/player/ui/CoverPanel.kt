package tr.radyo.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import tr.radyo.player.MainViewModel
import tr.radyo.player.PlayState

/** The line under the song: the station, or what is going on with it. */
internal fun statusLine(play: PlayState, sleepLeft: Int): String =
    when {
        play.buffering -> "Bağlanıyor…"
        play.song != null -> play.station?.name.orEmpty()
        play.playing -> "Canlı yayın · radyo şarkı bilgisi göndermiyor"
        else -> "Duraklatıldı"
    } + if (sleepLeft > 0) " · $sleepLeft dk sonra kapanır" else ""

/**
 * The half of the screen that shows what is playing: the big cover (the station's logo when the song has none) over a blurred
 * copy of itself, the song, the station and the [controls]. Nothing shows while nothing plays.
 */
@Composable
internal fun CoverPanel(vm: MainViewModel, modifier: Modifier, sleepLeft: Int, titleSize: TextUnit = 20.sp, controls: @Composable () -> Unit) {
    val play by vm.play.collectAsStateWithLifecycle()
    val station = play.station ?: return
    val art = play.cover ?: rememberLogoUrl(station)
    Box(modifier.background(MaterialTheme.colorScheme.surface).clip(RoundedCornerShape(16.dp))) {
        // Blurred backdrop (Android 12+ blurs; older versions show it darkened and sharp).
        if (art != null) AsyncImage(art, null, Modifier.fillMaxSize().blur(48.dp).alpha(0.7f), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Color(0x99000000)))
        Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val side = min(maxWidth, maxHeight)
                Box(Modifier.size(side).clip(RoundedCornerShape(12.dp)).background(Color(0x33FFFFFF)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Radio, null, tint = Color(0xFF999999), modifier = Modifier.size(side / 3))
                    if (art != null) AsyncImage(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                play.song ?: station.name, fontSize = titleSize, textAlign = TextAlign.Center,
                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth(),
            )
            Text(
                statusLine(play, sleepLeft), fontSize = (titleSize.value * 0.72f).sp, color = Color(0xFFCCCCCC),
                textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            controls()
        }
    }
}
