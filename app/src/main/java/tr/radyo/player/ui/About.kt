package tr.radyo.player.ui

import tr.radyo.core.L10n
import tr.radyo.core.tx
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

internal val ABOUT_SUMMARY get() = tx("Türkiye'nin ve dünyanın radyolarını tek yerde dinleten, ekran kapalıyken bile çalmaya devam eden ücretsiz, reklamsız ve açık kaynaklı bir radyo çalar. Ülke ve türe göre gezin, isimle arayın, favorilerinizi sıralayın, geçmişe bakın, alarm kurun; şarkı adı, albüm kapağı ve şarkı sözleri gösterilir. Telefon, tablet, Android TV / Fire TV ve Android Auto'da çalışır. İstasyon listesi radio-browser.info topluluk veritabanından gelir.")

internal const val ABOUT_SUMMARY_EN =
    "A free, ad-free, open-source radio player for stations from Turkey and the whole world. It keeps playing with the " +
        "screen off. Browse by country and genre, search by name, arrange your favourites, set an alarm; the song title, album cover " +
        "and lyrics are shown. Works on phones, tablets, Android TV / Fire TV and Android Auto. The station list comes from the " +
        "community database radio-browser.info."

internal val THANKS get() = tx("Fikir ve test için Aykut Çakır'a teşekkürler.")

/** What the stream says about the song: to find out why a station shows no song title. */
@Composable
internal fun StreamDiagnostics(fontSize: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified) {
    val header by StreamDiag.header.collectAsStateWithLifecycle()
    val icy by StreamDiag.icy.collectAsStateWithLifecycle()
    val title by StreamDiag.title.collectAsStateWithLifecycle()
    Text(
        tx("Yayın başlığı: %1\$s\nRadyodan gelen şarkı: %2\$s\nÇalardaki başlık: %3\$s", header, icy, title),
        fontSize = fontSize, color = Quiet,
    )
}

/** What the update line says. */
internal fun updateText(s: UpdateState, current: String): String = when (s) {
    UpdateState.Idle -> tx("Henüz denetlenmedi.")
    UpdateState.Checking -> tx("Denetleniyor…")
    UpdateState.UpToDate -> tx("Güncelsiniz (sürüm %1\$s).", current)
    is UpdateState.Available -> tx("Yeni sürüm var: %1\$s", s.release.version)
    is UpdateState.Downloading -> tx("Sürüm %1\$s indiriliyor… %%%2\$s", s.release.version, s.percent)
    is UpdateState.Ready -> tx("Sürüm %1\$s yüklemeye hazır.", s.release.version)
    is UpdateState.Failed -> s.message
}

/** The button's label for each state. */
internal fun updateAction(s: UpdateState): String = when (s) {
    is UpdateState.Available -> tx("Güncelle (%1\$s)", s.release.version)
    is UpdateState.Ready -> tx("Yükle (%1\$s)", s.release.version)
    is UpdateState.Downloading -> tx("İndiriliyor…")
    UpdateState.Checking -> tx("Denetleniyor…")
    else -> tx("Güncellemeleri denetle")
}

internal fun updateBusy(s: UpdateState) = s is UpdateState.Downloading || s == UpdateState.Checking

/** A strip above the player when a newer version is there to get or install. */
@Composable
internal fun UpdateBanner(vm: MainViewModel) {
    val state by vm.updater.state.collectAsStateWithLifecycle()
    val show = state is UpdateState.Available || state is UpdateState.Ready || state is UpdateState.Downloading
    if (!show) return
    Surface(color = Red, contentColor = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(updateText(state, vm.updater.current), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            if (state is UpdateState.Downloading) CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
            else TextButton({ vm.installUpdate() }) { Text(updateAction(state), color = MaterialTheme.colorScheme.onPrimary) }
        }
    }
}

@Composable
internal fun AboutHeader(version: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
            painterResource(R.drawable.logo_round), null,
            Modifier.size(96.dp).clip(androidx.compose.foundation.shape.CircleShape),
        )
        Spacer(Modifier.width(16.dp))
        Column {
            Text("Dayı Radyo", style = MaterialTheme.typography.headlineSmall)
            Text(tx("Sürüm %1\$s", version), style = MaterialTheme.typography.bodyMedium, color = Quiet)
        }
    }
}

@Composable
fun AboutScreen(vm: MainViewModel) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AboutHeader(vm.updater.current)
        Text(ABOUT_SUMMARY)
        if (L10n.code == "tr") Text(ABOUT_SUMMARY_EN, style = MaterialTheme.typography.bodySmall, color = Quiet)
        Text(tx("Teşekkürler"), style = MaterialTheme.typography.titleMedium, color = Red)
        Text(THANKS)
        LinkRow(tx("Telegram kanalı"), "t.me/firetvturk") { openWithChooser(ctx, TELEGRAM_URL) }
        LinkRow(tx("Kaynak kodu (GPL-3.0)"), "github.com/ozdek/radyo-turk") { openWithChooser(ctx, GITHUB_URL) }

        Text(tx("Tanılama (çalan radyo)"), style = MaterialTheme.typography.titleMedium, color = Red)
        StreamDiagnostics()

    }
}

@Composable
private fun LinkRow(label: String, link: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Quiet)
        Text(link, color = Red)
    }
}
