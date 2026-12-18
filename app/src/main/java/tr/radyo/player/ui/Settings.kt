package tr.radyo.player.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tr.radyo.player.MainViewModel
import tr.radyo.player.data.UpdateState

private enum class SettingsPage { Main, Hidden, About }

/** The settings tab: switches and the update controls, with Hidden and About one tap away. */
@Composable
fun SettingsScreen(vm: MainViewModel) {
    var page by rememberSaveable { mutableStateOf(SettingsPage.Main) }
    BackHandler(page != SettingsPage.Main) { page = SettingsPage.Main }
    when (page) {
        SettingsPage.Hidden -> HiddenScreen(vm)
        SettingsPage.About -> AboutScreen(vm)
        SettingsPage.Main -> SettingsMain(vm, { page = SettingsPage.Hidden }, { page = SettingsPage.About })
    }
}

@Composable
private fun SettingsMain(vm: MainViewModel, openHidden: () -> Unit, openAbout: () -> Unit) {
    val state by vm.updater.state.collectAsStateWithLifecycle()
    val auto by vm.updater.auto.collectAsStateWithLifecycle()
    val covers by vm.covers.collectAsStateWithLifecycle()
    val fullPlayer by vm.fullPlayer.collectAsStateWithLifecycle()
    val startFav by vm.startFavorites.collectAsStateWithLifecycle()
    val warn by vm.warnMobile.collectAsStateWithLifecycle()
    val startPlay by vm.startPlay.collectAsStateWithLifecycle()
    val headset by vm.headsetResume.collectAsStateWithLifecycle()
    val theme by vm.theme.collectAsStateWithLifecycle()
    val round by vm.roundLogos.collectAsStateWithLifecycle()
    val compact by vm.compact.collectAsStateWithLifecycle()
    var addStation by androidx.compose.runtime.remember { mutableStateOf(false) }
    if (addStation) AddStationDialog(vm) { addStation = false }
    val lyricsOn by vm.lyricsOn.collectAsStateWithLifecycle()
    val logoSearch by vm.logoSearch.collectAsStateWithLifecycle()
    val logoLevel by vm.logoLevel.collectAsStateWithLifecycle()
    val byCount by vm.countriesByCount.collectAsStateWithLifecycle()
    val favs by vm.favorites.items.collectAsStateWithLifecycle()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var eqOpen by androidx.compose.runtime.remember { mutableStateOf(false) }
    if (eqOpen) EqualizerDialog { eqOpen = false }
    var alarmDialog by androidx.compose.runtime.remember { mutableStateOf(false) }
    var alarm by androidx.compose.runtime.remember { mutableStateOf(tr.radyo.player.data.Alarm.get(ctx)) }
    val export = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) runCatching { ctx.contentResolver.openOutputStream(uri)?.use { it.write(vm.exportText().toByteArray()) } }
            .onSuccess { android.widget.Toast.makeText(ctx, "Yedek kaydedildi", android.widget.Toast.LENGTH_SHORT).show() }
            .onFailure { android.widget.Toast.makeText(ctx, "Kaydedilemedi", android.widget.Toast.LENGTH_SHORT).show() }
    }
    val exportM3u = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("audio/x-mpegurl")) { uri ->
        if (uri != null) runCatching { ctx.contentResolver.openOutputStream(uri)?.use { it.write(vm.exportPlaylist().toByteArray()) } }
            .onSuccess { android.widget.Toast.makeText(ctx, "Çalma listesi kaydedildi", android.widget.Toast.LENGTH_SHORT).show() }
            .onFailure { android.widget.Toast.makeText(ctx, "Kaydedilemedi", android.widget.Toast.LENGTH_SHORT).show() }
    }
    val importM3u = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } }.getOrNull()
            val n = text?.let { vm.importPlaylist(it) }
            android.widget.Toast.makeText(ctx, if (n == null) "Dosya okunamadı" else "$n radyo favorilere eklendi", android.widget.Toast.LENGTH_LONG).show()
        }
    }
    val import = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } }.getOrNull()
            val r = text?.let { vm.importText(it) }
            android.widget.Toast.makeText(
                ctx, if (r == null) "Bu bir Dayı Radyo yedeği değil" else "Geri yüklendi: ${r.first} favori, ${r.second} gizli, ${r.third} geçmiş",
                android.widget.Toast.LENGTH_LONG,
            ).show()
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Ayarlar", style = MaterialTheme.typography.headlineSmall)
        Text("Oynatıcı", style = MaterialTheme.typography.titleMedium, color = Red)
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

        Text("Görünüm", style = MaterialTheme.typography.titleMedium, color = Red)
        Row(Modifier.fillMaxWidth().clickable { vm.setTheme((theme + 1) % 2) }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Tema")
                Text(listOf("Koyu mavi", "Siyah (AMOLED)")[theme], style = MaterialTheme.typography.bodySmall, color = Red)
            }
            Text("›", style = MaterialTheme.typography.titleLarge, color = Color(0xFFAAAAAA))
        }
        SwitchRow("Şarkı sözleri", "Çalan şarkının sözleri oynatıcıda ayrı bir sayfada gösterilir. Yalnızca \"Sanatçı - Şarkı\" metni LRCLIB'e gönderilir.", lyricsOn) { vm.setLyrics(it) }
        Row(Modifier.fillMaxWidth().clickable { vm.setCountriesByCount(!byCount) }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Ülke sırası")
                Text(if (byCount) "İstasyon sayısına göre (Türkiye hep başta)" else "A-Z (Türkiye hep başta)", style = MaterialTheme.typography.bodySmall, color = Red)
            }
            Text("›", style = MaterialTheme.typography.titleLarge, color = Color(0xFFAAAAAA))
        }
        SwitchRow("Kompakt liste", "İstasyon satırları daha sıkı durur, ekrana daha çok radyo sığar.", compact) { vm.setCompact(it) }
        SwitchRow("Eksik logoları internetten ara", "Logosu olmayan radyolar için dizinde, web sitesinde ve Vikipedi'de logo aranır; bulunamazsa baş harfli simge görünür. Yalnızca radyonun adı ve sitesi kullanılır.", logoSearch) { vm.setLogoSearch(it) }
        if (logoSearch) Row(Modifier.fillMaxWidth().clickable { vm.setLogoLevel((logoLevel + 1) % 3) }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Logo arama düzeyi")
                Text(
                    listOf("Sıkı: yalnızca kesin eşleşmeler", "Dengeli: aynı akış adresi ve sitedeki daha çok simge", "Agresif: adı gevşek eşleştirir, siteyi akış adresinden tahmin eder")[logoLevel],
                    style = MaterialTheme.typography.bodySmall, color = Red,
                )
            }
            Text("›", style = MaterialTheme.typography.titleLarge, color = Color(0xFFAAAAAA))
        }
        if (logoSearch) Row(Modifier.fillMaxWidth().clickable { tr.radyo.player.data.LogoFinder.reset(ctx); android.widget.Toast.makeText(ctx, "Logolar yeniden aranacak", android.widget.Toast.LENGTH_SHORT).show() }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Logoları yeniden ara")
                Text("Bulunan ve bulunamayan tüm sonuçlar silinir, kendi seçtiğiniz logolar kalır.", style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA))
            }
        }
        SwitchRow("Yuvarlak logolar", "İstasyon logoları daire olarak gösterilir.", round) { vm.setRoundLogos(it) }
        Text("Ses ve alarm", style = MaterialTheme.typography.titleMedium, color = Red)
        Row(Modifier.fillMaxWidth().clickable { alarmDialog = true }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Çalar saat radyo")
                Text(
                    if (alarm.enabled && alarm.station != null) "%02d:%02d · %s · %s".format(alarm.hour, alarm.minute, alarm.station!!.name, daysText(alarm.days)) else "Kapalı",
                    style = MaterialTheme.typography.bodySmall, color = Red,
                )
            }
            Text("›", style = MaterialTheme.typography.titleLarge, color = Color(0xFFAAAAAA))
        }
        Row(Modifier.fillMaxWidth().clickable { eqOpen = true }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Ekolayzır")
                Text("Ses bantlarını ayarlayın (bir radyo çalarken).", style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA))
            }
            Text("›", style = MaterialTheme.typography.titleLarge, color = Color(0xFFAAAAAA))
        }
        Text("Başlangıç ve bağlantı", style = MaterialTheme.typography.titleMedium, color = Red)
        SwitchRow("Mobil veri uyarısı", "Mobil veride çalmadan önce sorar.", warn) { vm.setWarnMobile(it) }
        SwitchRow("Kulaklık takılınca devam et", "Kablolu veya Bluetooth kulaklık bağlanınca duraklatılmış radyo yeniden çalar.", headset) { vm.setHeadsetResume(it) }
        val power = ctx.getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
        val unrestricted = power.isIgnoringBatteryOptimizations(ctx.packageName)
        Row(
            Modifier.fillMaxWidth().clickable {
                runCatching { ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    .onFailure { android.widget.Toast.makeText(ctx, "Ayar açılamadı", android.widget.Toast.LENGTH_SHORT).show() }
            },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Pil tasarrufu")
                Text(
                    if (unrestricted) "Uygulama kısıtlanmıyor: arka planda kesintisiz çalar." else "Bazı telefonlar arka planda çalan radyoyu keser. Listeden Dayı Radyo'yu \"Optimize etme\" yapın.",
                    style = MaterialTheme.typography.bodySmall, color = if (unrestricted) Color(0xFFAAAAAA) else Red,
                )
            }
            Text("›", style = MaterialTheme.typography.titleLarge, color = Color(0xFFAAAAAA))
        }
        Row(Modifier.fillMaxWidth().clickable { vm.setStartPlay((startPlay + 1) % 3) }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Açılışta çal")
                Text(listOf("Hiçbir şey", "Son dinlenen radyo", "İlk favori")[startPlay], style = MaterialTheme.typography.bodySmall, color = Red)
            }
            Text("›", style = MaterialTheme.typography.titleLarge, color = Color(0xFFAAAAAA))
        }
        Text("Radyolarım", style = MaterialTheme.typography.titleMedium, color = Red)
        Text("Dizinde olmayan bir radyoyu yayın adresiyle ekleyebilir, M3U/PLS çalma listelerini içe ve dışa aktarabilirsiniz.", style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button({ addStation = true }) { Text("Radyo ekle") }
            Button({ importM3u.launch(arrayOf("*/*")) }) { Text("Liste al") }
            Button({ exportM3u.launch("dayi-radyo-favoriler.m3u") }) { Text("Liste ver") }
        }
        Text("Yedek", style = MaterialTheme.typography.titleMedium, color = Red)
        Text("Favoriler, gizlenenler ve geçmiş bir dosyaya kaydedilir; başka bir cihaza geri yüklenebilir.", style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button({ export.launch("dayi-radyo-yedek.txt") }) { Text("Dışa aktar") }
            Button({ import.launch(arrayOf("*/*")) }) { Text("İçe aktar") }
        }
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
        if (alarmDialog) AlarmDialog(favs, alarm, { alarm = it; tr.radyo.player.data.Alarm.set(ctx, it); alarmDialog = false }) { alarmDialog = false }
        HorizontalDivider()
        NavRow("Gizlenenler", "Elle gizlediğiniz ve kopya diye gizlenen radyolar", openHidden)
        NavRow("Hakkında", "Sürüm, teşekkürler, bağlantılar, tanılama", openAbout)
    }
}

@Composable
private fun NavRow(title: String, sub: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA))
        }
        Text("›", style = MaterialTheme.typography.titleLarge, color = Color(0xFFAAAAAA))
    }
}

@Composable
private fun SwitchRow(title: String, sub: String, value: Boolean, set: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { set(!value) }, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA))
        }
        Switch(value, set)
    }
}

/** Picks the time and the radio (from the favourites) of the alarm. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun AlarmDialog(
    favs: List<tr.radyo.core.RadioStation>, current: tr.radyo.player.data.Alarm.Setting,
    onSave: (tr.radyo.player.data.Alarm.Setting) -> Unit, onDismiss: () -> Unit,
) {
    val time = androidx.compose.material3.rememberTimePickerState(current.hour, current.minute, is24Hour = true)
    var chosen by androidx.compose.runtime.remember { mutableStateOf(current.station?.uuid ?: favs.firstOrNull()?.uuid) }
    var days by androidx.compose.runtime.remember { mutableStateOf(current.days) }
    var stopAfter by androidx.compose.runtime.remember { mutableStateOf(current.stopAfter) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Çalar saat radyo") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (favs.isEmpty()) Text("Önce favorilere bir radyo ekleyin; alarm favorilerinizden birini çalar.")
                else {
                    androidx.compose.material3.TimePicker(time)
                    Text("Günler", style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA))
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(DAY_NAMES) { i, d ->
                            androidx.compose.material3.FilterChip(days and (1 shl i) != 0, { days = days xor (1 shl i) }, label = { Text(d) })
                        }
                    }
                    Text("Kendiliğinden kapanma", style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA))
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(0, 15, 30, 60, 90)) { m ->
                            androidx.compose.material3.FilterChip(stopAfter == m, { stopAfter = m }, label = { Text(if (m == 0) "Hiç" else "$m dk") })
                        }
                    }
                    Text("Çalacak radyo", style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA))
                    favs.forEach { f ->
                        Row(Modifier.fillMaxWidth().clickable { chosen = f.uuid }, verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.RadioButton(chosen == f.uuid, { chosen = f.uuid })
                            Text(f.name, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (favs.isNotEmpty()) androidx.compose.material3.TextButton({
                onSave(tr.radyo.player.data.Alarm.Setting(days != 0, time.hour, time.minute, favs.firstOrNull { it.uuid == chosen }, days, stopAfter))
            }) { Text("Kur", color = Red) }
        },
        dismissButton = {
            Row {
                if (current.enabled) androidx.compose.material3.TextButton({ onSave(current.copy(enabled = false)) }) { Text("Kapat") }
                androidx.compose.material3.TextButton(onDismiss) { Text("Vazgeç") }
            }
        },
    )
}

private val DAY_NAMES = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")

private fun daysText(days: Int): String = when (days and 127) {
    127 -> "her gün"
    31 -> "hafta içi"
    96 -> "hafta sonu"
    else -> DAY_NAMES.filterIndexed { i, _ -> days and (1 shl i) != 0 }.joinToString(" ")
}
