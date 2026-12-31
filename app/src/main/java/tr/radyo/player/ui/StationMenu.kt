package tr.radyo.player.ui

import tr.radyo.core.tx
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import tr.radyo.core.Countries
import tr.radyo.core.NameCount
import tr.radyo.core.RadioStation
import tr.radyo.core.StationOrder
import tr.radyo.player.MainViewModel

/** The line under a station's name: flag, format, first genre and a trend arrow. */
internal fun stationSubtitle(s: RadioStation): String {
    val parts = listOf(
        Countries.flag(s.country).takeIf { it.isNotEmpty() },
        s.codec.takeIf { it.isNotBlank() },
        s.bitrate.takeIf { it > 0 }?.let { tx("%1\$s kbps", it) },
        s.tags.split(',').firstOrNull()?.trim()?.takeIf { it.isNotBlank() },
        when { s.trend > 0 -> "▲"; s.trend < 0 -> "▼"; else -> null },
    )
    return parts.filterNotNull().joinToString(" · ")
}

internal fun orderLabel(o: StationOrder) = when (o) {
    StationOrder.Popular -> tx("Popüler")
    StationOrder.Name -> "A-Z"
    StationOrder.Trending -> tx("Trend")
    StationOrder.New -> tx("Yeni")
    StationOrder.Votes -> tx("Oy")
}

internal fun toast(c: Context, text: String) = Toast.makeText(c, text, Toast.LENGTH_SHORT).show()

private fun copy(c: Context, text: String) {
    (c.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager)?.setPrimaryClip(ClipData.newPlainText("Dayı Radyo", text))
    toast(c, tx("Kopyalandı"))
}

private fun open(c: Context, intent: Intent) {
    runCatching { c.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { toast(c, tx("Açılamadı")) }
}

/** The ⋮ menu of a station: details, share, website, copy the stream link, vote, hide, favourite. */
@Composable
internal fun StationMenu(vm: MainViewModel, s: RadioStation, canHide: Boolean, expanded: Boolean, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val favs by vm.favorites.items.collectAsStateWithLifecycle()
    val isFav = favs.any { it.uuid == s.uuid }
    if (isTvDevice(ctx)) { TvStationMenu(vm, s, isFav, canHide, expanded, onDismiss); return }
    var details by remember { mutableStateOf(false) }
    var alarm by remember { mutableStateOf(false) }
    var logoDialog by remember { mutableStateOf(false) }
    DropdownMenu(expanded, onDismiss) {
        DropdownMenuItem({ Text(tx("Ayrıntılar")) }, { onDismiss(); details = true })
        DropdownMenuItem({ Text(if (isFav) tx("Favoriden çıkar") else tx("Favoriye ekle")) }, { onDismiss(); vm.favorites.toggle(s) })
        DropdownMenuItem({ Text(tx("Paylaş")) }, {
            onDismiss()
            val text = s.name + " — " + s.homepage.ifBlank { s.url }
            open(ctx, Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), s.name))
        })
        if (s.homepage.isNotBlank()) DropdownMenuItem({ Text(tx("Web sitesi")) }, { onDismiss(); openWithChooser(ctx, s.homepage) })
        DropdownMenuItem({ Text(tx("Akış adresini kopyala")) }, { onDismiss(); copy(ctx, s.url) })
        DropdownMenuItem({ Text(tx("Logoyu değiştir")) }, { onDismiss(); logoDialog = true })
        DropdownMenuItem({ Text(tx("Alarm kur")) }, { onDismiss(); alarm = true })
        if (canHide) DropdownMenuItem({ Text(tx("Gizle")) }, { onDismiss(); vm.hidden.hide(s) })
    }
    if (details) StationDetails(vm, s) { details = false }
    if (logoDialog) LogoDialog(s) { logoDialog = false }
    if (alarm) AlarmDialog(
        listOf(s), tr.radyo.player.data.Alarm.get(ctx).copy(station = s),
        { tr.radyo.player.data.Alarm.set(ctx, it); Toast.makeText(ctx, tx("Alarm kuruldu"), Toast.LENGTH_SHORT).show(); alarm = false },
    ) { alarm = false }
}

@Composable
private fun StationDetails(vm: MainViewModel, saved: RadioStation, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var s by remember { mutableStateOf(saved) }
    LaunchedEffect(saved.uuid) { s = vm.details(saved) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(s.name) },
        text = {
            Column {
                fun line(label: String, value: String) = if (value.isBlank()) null else label to value
                listOfNotNull(
                    line(tx("Ülke"), Countries.name(s.country).takeIf { s.country.isNotBlank() }.orEmpty()),
                    line(tx("Dil"), s.language),
                    line(tx("Biçim"), listOf(s.codec, if (s.bitrate > 0) "${s.bitrate} kbps" else "").filter { it.isNotBlank() }.joinToString(" · ")),
                    line(tx("Türler"), s.tags.split(',').map { it.trim() }.filter { it.isNotEmpty() }.joinToString(", ")),
                    line(tx("Web sitesi"), s.homepage),
                    line(tx("Oy"), if (s.votes > 0) s.votes.toString() else ""),
                    line(tx("Dinlenme"), if (s.clicks > 0) s.clicks.toString() else ""),
                    line(tx("Akış adresi"), s.url),
                ).forEach { (k, v) ->
                    Text(k, style = MaterialTheme.typography.bodySmall, color = Quiet)
                    Text(v, Modifier.padding(bottom = 8.dp))
                }
            }
        },
        confirmButton = {
            TextButton({
                scope.launch { toast(ctx, if (vm.vote(s)) tx("Oyunuz alındı") else tx("Oy verilemedi (günde bir kez verilebilir)")) }
            }) { Text(tx("Oy ver"), color = Red) }
        },
        dismissButton = { TextButton(onClose) { Text(tx("Kapat")) } },
    )
}

/** A dialog listing genres or languages (with how many stations carry each) to pick one from. */
@Composable
internal fun OptionPicker(title: String, options: List<NameCount>, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            if (options.isEmpty()) Text(tx("Yükleniyor… (bağlantı yoksa liste boş kalır)"))
            else LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(options, key = { it.name }) { o ->
                    Text("${o.name}  (${o.count})", Modifier.fillMaxWidth().clickable { onPick(o.name); onDismiss() }.padding(vertical = 10.dp))
                }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text(tx("Kapat")) } },
    )
}

/** Lets the listener give a station its own logo: a web link, a picture from the gallery, or back to the automatic one. */
@Composable
private fun LogoDialog(s: RadioStation, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val tv = isTvDevice(ctx)
    var link by remember { mutableStateOf(tr.radyo.player.data.CustomLogos.get(ctx, s.uuid)?.takeIf { it.startsWith("http") }.orEmpty()) }
    val pick = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val ok = tr.radyo.player.data.CustomLogos.setPicture(ctx, s.uuid, uri)
            toast(ctx, if (ok) tx("Logo kaydedildi") else tx("Resim okunamadı"))
            if (ok) onClose()
        }
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(tx("Logo: ") + s.name) },
        text = {
            Column {
                androidx.compose.material3.OutlinedTextField(
                    link, { link = it }, singleLine = true, label = { Text(tx("Resim adresi (https://…)")) },
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!tv) TextButton({ pick.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                    Text(tx("Galeriden seç"))
                }
                TextButton({ tr.radyo.player.data.CustomLogos.clear(ctx, s.uuid); toast(ctx, tx("Otomatik logoya dönüldü")); onClose() }) { Text(tx("Otomatiğe dön")) }
            }
        },
        confirmButton = {
            TextButton({
                if (link.startsWith("http")) { tr.radyo.player.data.CustomLogos.setUrl(ctx, s.uuid, link); toast(ctx, tx("Logo kaydedildi")); onClose() }
                else toast(ctx, tx("Geçerli bir adres yazın"))
            }) { Text(tx("Kaydet"), color = Red) }
        },
        dismissButton = { TextButton(onClose) { Text(tx("Vazgeç")) } },
    )
}

/** The heading of the home page's trending row. */
internal fun trendingTitle(): String = if (Countries.home() == Countries.DEFAULT) tx("Türkiye'de trend") else tx("Trend")
