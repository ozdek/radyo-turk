package tr.radyo.player.ui

import tr.radyo.core.tx
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import tr.radyo.core.Played
import tr.radyo.core.SongLinks
import tr.radyo.player.MainViewModel
import tr.radyo.player.SongEntry

/**
 * A song heard: when, what and where. Tapping it offers to copy it or look it up on YouTube, Spotify or for its lyrics,
 * unless [open] is off (the TV player, where the arrows scroll the page). [now]: it is playing at the moment.
 */
@Composable
internal fun SongRow(song: SongEntry, now: Boolean = false, open: Boolean = true, big: Boolean = false) {
    var menu by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    Row(
        Modifier.fillMaxWidth().then(if (open) Modifier.clip(RoundedCornerShape(14.dp)).clickable { menu = true } else Modifier)
            .heightIn(min = if (big) 64.dp else 58.dp).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (now) tx("Şimdi") else remember(song.at) { SimpleDateFormat("HH.mm", Locale.ROOT).format(Date(song.at)) },
            Modifier.width(if (big) 62.dp else 50.dp), fontSize = if (big) 17.sp else 13.sp, fontWeight = FontWeight.Bold, color = if (now) Red else Quiet, maxLines = 1,
        )
        Column(Modifier.weight(1f)) {
            Text(song.title, maxLines = 2, overflow = TextOverflow.Ellipsis, fontSize = if (big) 19.sp else 15.sp, fontWeight = FontWeight.Bold)
            Text(song.station, fontSize = if (big) 16.sp else 13.sp, color = Quiet, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (open) Icon(Icons.Filled.Search, null, Modifier.padding(start = 8.dp).size(20.dp), tint = Quiet)
    }
    if (menu) AlertDialog(
        onDismissRequest = { menu = false },
        title = { Text(song.title, maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
        text = {
            Column {
                @Composable fun action(label: String, run: () -> Unit) =
                    Text(label, Modifier.fillMaxWidth().clickable { menu = false; run() }.padding(vertical = 12.dp))
                action(tx("Kopyala")) {
                    (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)?.setPrimaryClip(ClipData.newPlainText(tx("Şarkı"), song.title))
                    Toast.makeText(ctx, tx("Kopyalandı"), Toast.LENGTH_SHORT).show()
                }
                action(tx("YouTube'da ara")) { view(ctx, SongLinks.youtube(song.title)) }
                action(tx("Spotify'da ara")) { view(ctx, SongLinks.spotify(song.title)) }
                action(tx("Şarkı sözlerini ara")) { view(ctx, SongLinks.lyrics(song.title)) }
            }
        },
        confirmButton = { TextButton({ menu = false }) { Text(tx("Kapat")) } },
    )
}

private fun view(ctx: Context, url: String) = openWithChooser(ctx, url)

/** The history page: the radios played and the songs heard, by day. */
@Composable
internal fun HistoryScreen(vm: MainViewModel) {
    val stations by vm.history.stations.collectAsStateWithLifecycle()
    val times by vm.history.playedAt.collectAsStateWithLifecycle()
    val songs by vm.history.songs.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableIntStateOf(0) }
    var ask by remember { mutableStateOf(false) }
    val now = remember(stations, songs) { System.currentTimeMillis() }
    val byDay = remember(stations, times) { stations.groupBy { s -> times[s.uuid]?.let { Played.group(it, now) } ?: Played.Group.Older } }
    val songsByDay = remember(songs) { songs.groupBy { Played.group(it.at, now) } }
    Column(Modifier.fillMaxSize()) {
        PageTitle(tx("Geçmiş")) {
            if (stations.isNotEmpty() || songs.isNotEmpty()) Pill(tx("Temizle"), false, Modifier.padding(end = 8.dp)) { ask = true }
        }
        Segmented(listOf(tx("Radyolar"), tx("Şarkılar")), page, Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) { page = it }
        when {
            page == 0 && stations.isEmpty() -> Text(tx("Henüz radyo dinlenmedi."), Modifier.padding(16.dp), color = Quiet)
            page == 1 && songs.isEmpty() -> Text(tx("Henüz şarkı bilgisi yok. Şarkı adı gönderen radyolar dinlenince burada listelenir."), Modifier.padding(16.dp), color = Quiet)
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                Played.Group.entries.forEach { g ->
                    if (page == 0) byDay[g]?.let { list ->
                        item(key = g.name) { SectionHead(tx(g.label)) }
                        items(list, key = { it.uuid }) { s -> StationRow(vm, s, queue = stations) }
                    } else songsByDay[g]?.let { list ->
                        item(key = g.name) { SectionHead(tx(g.label)) }
                        items(list) { s -> Box(Modifier.padding(horizontal = 8.dp)) { SongRow(s) } }
                    }
                }
            }
        }
    }
    if (ask) AlertDialog(
        onDismissRequest = { ask = false }, title = { Text(tx("Geçmiş silinsin mi?")) }, text = { Text(tx("Dinlenen radyolar ve şarkılar silinir. Favoriler kalır.")) },
        confirmButton = { TextButton({ ask = false; vm.history.clear() }) { Text(tx("Sil"), color = Red) } },
        dismissButton = { TextButton({ ask = false }) { Text(tx("Vazgeç")) } },
    )
}
