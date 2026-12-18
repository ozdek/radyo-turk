package tr.radyo.player.ui

import android.content.Context
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.DateFormat
import java.util.Date
import tr.radyo.core.SongLinks
import tr.radyo.player.MainViewModel
import tr.radyo.player.SongEntry

/** A song heard; tapping it offers to copy it or look it up on YouTube, Spotify or for its lyrics. */
@Composable
internal fun SongRow(song: SongEntry, showTime: Boolean = false) {
    var open by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth().clickable { open = true }.padding(vertical = 6.dp)) {
        Text(song.title, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        val time = if (showTime) "  ·  " + DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(song.at)) else ""
        Text(song.station + time, style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
    }
    if (open) AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(song.title, maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
        text = {
            Column {
                @Composable fun action(label: String, run: () -> Unit) =
                    Text(label, Modifier.fillMaxWidth().clickable { open = false; run() }.padding(vertical = 12.dp))
                action("Kopyala") {
                    (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)?.setPrimaryClip(ClipData.newPlainText("Şarkı", song.title))
                    Toast.makeText(ctx, "Kopyalandı", Toast.LENGTH_SHORT).show()
                }
                action("YouTube'da ara") { view(ctx, SongLinks.youtube(song.title)) }
                action("Spotify'da ara") { view(ctx, SongLinks.spotify(song.title)) }
                action("Şarkı sözlerini ara") { view(ctx, SongLinks.lyrics(song.title)) }
            }
        },
        confirmButton = { TextButton({ open = false }) { Text("Kapat") } },
    )
}

private fun view(ctx: Context, url: String) {
    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { Toast.makeText(ctx, "Açılamadı", Toast.LENGTH_SHORT).show() }
}

/** The history tab: the radios played and the songs heard. */
@Composable
internal fun HistoryScreen(vm: MainViewModel) {
    val stations by vm.history.stations.collectAsStateWithLifecycle()
    val songs by vm.history.songs.collectAsStateWithLifecycle()
    var page by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Geçmiş", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            if (stations.isNotEmpty() || songs.isNotEmpty()) TextButton({ vm.history.clear() }) { Text("Temizle", color = Red) }
        }
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(page == 0, { page = 0 }, label = { Text("Radyolar") })
            FilterChip(page == 1, { page = 1 }, label = { Text("Şarkılar") })
        }
        if (page == 0) {
            if (stations.isEmpty()) Text("Henüz radyo dinlenmedi.", Modifier.padding(16.dp))
            else LazyColumn { items(stations, key = { it.uuid }) { s -> StationRow(vm, s, queue = stations) } }
        } else {
            if (songs.isEmpty()) Text("Henüz şarkı bilgisi yok. Şarkı adı gönderen radyolar dinlenince burada listelenir.", Modifier.padding(16.dp))
            else LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                items(songs) { s -> SongRow(s, showTime = true) }
            }
        }
    }
}
