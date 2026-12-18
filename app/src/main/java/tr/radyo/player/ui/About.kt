package tr.radyo.player.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tr.radyo.player.MainViewModel
import tr.radyo.player.R
import tr.radyo.player.data.StreamDiag
import tr.radyo.player.data.UpdateState

internal const val TELEGRAM_URL = "https://t.me/firetvturk"
internal const val GITHUB_URL = "https://github.com/ozdek/radyo-turk"

internal const val ABOUT_SUMMARY =
    "Türkiye'nin ve dünyanın radyolarını tek yerde dinleten, ekran kapalıyken bile çalmaya devam eden ücretsiz, " +
        "reklamsız ve açık kaynaklı bir radyo çalar. Ülke ve türe göre gezin, isimle arayın, favorilerinizi sıralayın; " +
        "şarkı adı ve albüm kapağı gösterilir. Telefon, tablet, Android TV / Fire TV ve Android Auto'da çalışır. " +
        "İstasyon listesi radio-browser.info topluluk veritabanından gelir."

internal const val ABOUT_SUMMARY_EN =
    "A free, ad-free, open-source radio player for stations from Turkey and the whole world. It keeps playing with the " +
        "screen off. Browse by country and genre, search by name, arrange your favourites; the song title and album cover " +
        "are shown. Works on phones, tablets, Android TV / Fire TV and Android Auto. The station list comes from the " +
        "community database radio-browser.info."

internal const val THANKS = "Fikir ve test için Aykut Çakır'a teşekkürler."

/** What the stream says about the song: to find out why a station shows no song title. */
@Composable
internal fun StreamDiagnostics(fontSize: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified) {
    val header by StreamDiag.header.collectAsStateWithLifecycle()
    val icy by StreamDiag.icy.collectAsStateWithLifecycle()
    val title by StreamDiag.title.collectAsStateWithLifecycle()
    Text(
        "Yayın başlığı: $header\nRadyodan gelen şarkı: $icy\nÇalardaki başlık: $title",
        fontSize = fontSize, color = Color(0xFFAAAAAA),
    )
}

/** What the update line says. */
internal fun updateText(s: UpdateState, current: String): String = when (s) {
    UpdateState.Idle -> "Henüz denetlenmedi."
    UpdateState.Checking -> "Denetleniyor…"
    UpdateState.UpToDate -> "Güncelsiniz (sürüm $current)."
    is UpdateState.Available -> "Yeni sürüm var: ${s.release.version}"
    is UpdateState.Downloading -> "Sürüm ${s.release.version} indiriliyor… %${s.percent}"
    is UpdateState.Ready -> "Sürüm ${s.release.version} yüklemeye hazır."
    is UpdateState.Failed -> s.message
}

/** The button's label for each state. */
internal fun updateAction(s: UpdateState): String = when (s) {
    is UpdateState.Available -> "Güncelle (${s.release.version})"
    is UpdateState.Ready -> "Yükle (${s.release.version})"
    is UpdateState.Downloading -> "İndiriliyor…"
    UpdateState.Checking -> "Denetleniyor…"
    else -> "Güncellemeleri denetle"
}

internal fun updateBusy(s: UpdateState) = s is UpdateState.Downloading || s == UpdateState.Checking

/** A strip above the player when a newer version is there to get or install. */
@Composable
internal fun UpdateBanner(vm: MainViewModel) {
    val state by vm.updater.state.collectAsStateWithLifecycle()
    val show = state is UpdateState.Available || state is UpdateState.Ready || state is UpdateState.Downloading
    if (!show) return
    Surface(color = Red, contentColor = Color.White, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(updateText(state, vm.updater.current), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            if (state is UpdateState.Downloading) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            else TextButton({ vm.installUpdate() }) { Text(updateAction(state), color = Color.White) }
        }
    }
}

@Composable
internal fun AboutHeader(version: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
            painterResource(R.mipmap.ic_launcher_foreground), null,
            Modifier.size(96.dp).clip(RoundedCornerShape(20.dp)),
        )
        Spacer(Modifier.width(16.dp))
        Column {
            Text("Dayı Radyo", style = MaterialTheme.typography.headlineSmall)
            Text("Sürüm $version", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFB0BEC5))
        }
    }
}

@Composable
fun AboutScreen(vm: MainViewModel) {
    val state by vm.updater.state.collectAsStateWithLifecycle()
    val auto by vm.updater.auto.collectAsStateWithLifecycle()
    val covers by vm.covers.collectAsStateWithLifecycle()
    val fullPlayer by vm.fullPlayer.collectAsStateWithLifecycle()
    val startFav by vm.startFavorites.collectAsStateWithLifecycle()
    val uri = LocalUriHandler.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AboutHeader(vm.updater.current)
        Text(ABOUT_SUMMARY)
        Text(ABOUT_SUMMARY_EN, style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA))
        Text("Teşekkürler", style = MaterialTheme.typography.titleMedium, color = Red)
        Text(THANKS)
        LinkRow("Telegram kanalı", "t.me/firetvturk") { runCatching { uri.openUri(TELEGRAM_URL) } }
        LinkRow("Kaynak kodu (GPL-3.0)", "github.com/ozdek/radyo-turk") { runCatching { uri.openUri(GITHUB_URL) } }

        Row(Modifier.fillMaxWidth().clickable { vm.setStartFavorites(!startFav) }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Açılışta favorilerden başla")
                Text(
                    "Uygulama açılınca Favoriler sayfası gelir (favori varsa).",
                    style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA),
                )
            }
            Switch(startFav, { vm.setStartFavorites(it) })
        }
        Row(Modifier.fillMaxWidth().clickable { vm.setFullPlayer(!fullPlayer) }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Tam ekran oynatıcı")
                Text(
                    "Bir radyo seçince büyük kapaklı tam ekran oynatıcı açılır; listelerde altta küçük bir çubuk kalır. Kapalıyken ekran ikiye bölünür: solda liste, sağda kapak.",
                    style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA),
                )
            }
            Switch(fullPlayer, { vm.setFullPlayer(it) })
        }
        Row(Modifier.fillMaxWidth().clickable { vm.setCovers(!covers) }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Albüm kapakları")
                Text(
                    "Radyo şarkı adını gönderirse kapağı iTunes'tan bulunur. Yalnızca \"Sanatçı - Şarkı\" metni gönderilir.",
                    style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA),
                )
            }
            Switch(covers, { vm.setCovers(it) })
        }

        Text("Tanılama (çalan radyo)", style = MaterialTheme.typography.titleMedium, color = Red)
        StreamDiagnostics()

        Text("Güncelleme", style = MaterialTheme.typography.titleMedium, color = Red)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(updateText(state, vm.updater.current), Modifier.weight(1f))
            if (updateBusy(state)) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
        }
        Button({ if (state is UpdateState.Ready || state is UpdateState.Available) vm.installUpdate() else vm.checkForUpdate() }, enabled = !updateBusy(state)) {
            Text(updateAction(state))
        }
        Row(Modifier.fillMaxWidth().clickable { vm.updater.setAuto(!auto) }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Otomatik güncelleme")
                Text(
                    "Açılışta yeni sürüm aranır ve mobil veride değilken indirilir. Android, yüklemeyi her zaman sizin onayınızla yapar.",
                    style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA),
                )
            }
            Switch(auto, { vm.updater.setAuto(it) })
        }
    }
}

@Composable
private fun LinkRow(label: String, link: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA))
        Text(link, color = Red)
    }
}
