package tr.radyo.player.ui

import androidx.compose.material3.AlertDialog
import tr.radyo.core.key
import tr.radyo.core.tx
import android.content.Intent
import android.os.PowerManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tr.radyo.player.MainViewModel
import tr.radyo.player.data.Alarm
import tr.radyo.player.data.LogoFinder
import tr.radyo.player.data.UpdateState

private enum class SettingsPage(val title: String) { Main(key("Ayarlar")), Playing(key("Çalma")), Lists(key("Liste ve logolar")), Genres(key("Ana sayfa türleri")), Data(key("Radyolarım ve yedek")), Hidden(""), About(key("Hakkında")) }

/** The settings: how the app looks and what it does first; the rest one tap away. */
@Composable
fun SettingsScreen(vm: MainViewModel) {
    var page by rememberSaveable { mutableStateOf(SettingsPage.Main) }
    BackHandler(page != SettingsPage.Main) { page = SettingsPage.Main }
    when (page) {
        SettingsPage.Hidden -> HiddenScreen(vm)
        SettingsPage.About -> AboutScreen(vm)
        else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (page != SettingsPage.Main) IconDot(Icons.AutoMirrored.Filled.ArrowBack, tx("Geri"), Modifier.padding(start = 8.dp, top = 10.dp)) { page = SettingsPage.Main }
                PageTitle(tx(page.title))
            }
            Column(Modifier.widthIn(max = 720.dp).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (page) {
                    SettingsPage.Playing -> PlayingPage(vm)
                    SettingsPage.Lists -> ListsPage(vm)
                    SettingsPage.Genres -> GenresPage(vm)
                    SettingsPage.Data -> DataPage(vm)
                    else -> MainPage(vm) { page = it }
                }
            }
        }
    }
}

@Composable
private fun LanguageCard() {
    val ctx = LocalContext.current
    var picking by remember { mutableStateOf(false) }
    Card { NavRow(languageTitle(), languageName(ctx)) { picking = true } }
    if (picking) AlertDialog(
        onDismissRequest = { picking = false }, title = { Text(languageTitle()) }, confirmButton = {},
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                languageChoices().forEach { (code, name) ->
                    Text(name, Modifier.fillMaxWidth().clickable { picking = false; pickLanguage(ctx, code) }.padding(vertical = 12.dp), fontSize = 17.sp)
                }
            }
        },
    )
}

@Composable
private fun ColumnScope.MainPage(vm: MainViewModel, open: (SettingsPage) -> Unit) {
    val theme by vm.theme.collectAsStateWithLifecycle()
    val full by vm.fullPlayer.collectAsStateWithLifecycle()
    val colors by vm.coverColors.collectAsStateWithLifecycle()
    val startFav by vm.startFavorites.collectAsStateWithLifecycle()
    val genres by vm.homeGenres.collectAsStateWithLifecycle()
    val state by vm.updater.state.collectAsStateWithLifecycle()
    val auto by vm.updater.auto.collectAsStateWithLifecycle()
    val hailed = greetingLine(vm)
    Card {
        Label(tx("Selamlama hitabı"))
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HailField(vm)
            Text(tx("Örnek: %1\$s", hailed), color = Quiet, fontSize = 14.sp)
        }
    }
    Card {
        Label(tx("Tema"))
        ThemeSwatches(theme, Modifier.padding(start = 12.dp, end = 12.dp, bottom = 14.dp), vm::setTheme)
    }
    LanguageCard()
    Card {
        SwitchRow(tx("Kapak renkleri"), tx("Oynatıcı, rengini çalan şarkının kapağından alır."), colors) { vm.setCoverColors(it) }
        SwitchRow(tx("Bölünmüş ekran"), tx("Oynatıcı tam ekran açılmaz, listenin yanında ya da altında durur."), !full) { vm.setFullPlayer(!it) }
        SwitchRow(tx("Favorilerle aç"), tx("Uygulama Favoriler sayfasıyla açılır (favori varsa). Radyo açıkken dönerseniz kaldığınız yerden sürer."), startFav) { vm.setStartFavorites(it) }
    }
    Card {
        NavRow(tx("Ana sayfa türleri"), genreNames(genres)) { open(SettingsPage.Genres) }
        NavRow(tx("Çalma"), tx("Kapaklar, sözler, alarm, ekolayzır, mobil veri")) { open(SettingsPage.Playing) }
        NavRow(tx("Liste ve logolar"), tx("Kompakt liste, logo arama, ülke sırası")) { open(SettingsPage.Lists) }
        NavRow(tx("Radyolarım ve yedek"), tx("Radyo ekleme, çalma listesi, dışa ve içe aktarma")) { open(SettingsPage.Data) }
        NavRow(tx("Gizlenenler"), tx("Elle gizlediğiniz ve kopya diye gizlenen radyolar")) { open(SettingsPage.Hidden) }
    }
    Card {
        Label(tx("Güncelleme"))
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(updateText(state, vm.updater.current), Modifier.weight(1f), color = Quiet, fontSize = 14.sp)
                if (updateBusy(state)) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            }
            Button({ if (state is UpdateState.Ready || state is UpdateState.Available) vm.installUpdate() else vm.checkForUpdate() }, enabled = !updateBusy(state)) { Text(updateAction(state)) }
        }
        SwitchRow(tx("Otomatik güncelleme"), tx("Uygulama açılınca yeni sürüm aranır, mobil veride değilken indirilir ve hazır olunca sorulur."), auto) { vm.updater.setAuto(it) }
    }
    Card { NavRow(tx("Hakkında"), tx("Sürüm %1\$s, teşekkürler, bağlantılar, tanılama", vm.updater.current)) { open(SettingsPage.About) } }
}

@Composable
private fun ColumnScope.PlayingPage(vm: MainViewModel) {
    val covers by vm.covers.collectAsStateWithLifecycle()
    val lyricsOn by vm.lyricsOn.collectAsStateWithLifecycle()
    val warn by vm.warnMobile.collectAsStateWithLifecycle()
    val headset by vm.headsetResume.collectAsStateWithLifecycle()
    val startPlay by vm.startPlay.collectAsStateWithLifecycle()
    val favs by vm.favorites.items.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    var eqOpen by remember { mutableStateOf(false) }
    var alarmOpen by remember { mutableStateOf(false) }
    var alarm by remember { mutableStateOf(Alarm.get(ctx)) }
    if (eqOpen) EqualizerDialog { eqOpen = false }
    if (alarmOpen) AlarmDialog(favs, alarm, { alarm = it; Alarm.set(ctx, it); alarmOpen = false }) { alarmOpen = false }
    Card {
        SwitchRow(tx("Albüm kapakları"), tx("Radyo şarkı adını gönderirse kapağı iTunes'tan bulunur. Yalnızca \"Sanatçı - Şarkı\" metni gönderilir."), covers) { vm.setCovers(it) }
        SwitchRow(tx("Şarkı sözleri"), tx("Sözler oynatıcıda ayrı bir sekmede gösterilir. Yalnızca \"Sanatçı - Şarkı\" metni LRCLIB'e gönderilir."), lyricsOn) { vm.setLyrics(it) }
    }
    Card {
        NavRow(
            tx("Çalar saat radyo"),
            if (alarm.enabled && alarm.station != null) "%02d:%02d · %s · %s".format(alarm.hour, alarm.minute, alarm.station!!.name, daysText(alarm.days)) else tx("Kapalı"),
        ) { alarmOpen = true }
        NavRow(tx("Ekolayzır"), tx("Ses bantlarını ayarlayın (bir radyo çalarken).")) { eqOpen = true }
    }
    Card {
        Label(tx("Açılışta çal"))
        Segmented(listOf(tx("Hiçbiri"), tx("Son radyo"), tx("İlk favori")), startPlay, Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp)) { vm.setStartPlay(it) }
        SwitchRow(tx("Kulaklık takılınca devam et"), tx("Kablolu veya Bluetooth kulaklık bağlanınca duraklatılmış radyo yeniden çalar."), headset) { vm.setHeadsetResume(it) }
        SwitchRow(tx("Mobil veri uyarısı"), tx("Mobil veride çalmadan önce sorar."), warn) { vm.setWarnMobile(it) }
        val power = ctx.getSystemService(android.content.Context.POWER_SERVICE) as PowerManager
        val free = power.isIgnoringBatteryOptimizations(ctx.packageName)
        NavRow(
            tx("Pil tasarrufu"),
            if (free) tx("Uygulama kısıtlanmıyor: arka planda kesintisiz çalar.") else tx("Bazı telefonlar arka planda çalan radyoyu keser. Listeden Dayı Radyo'yu \"Optimize etme\" yapın."),
            if (free) Quiet else Red,
        ) {
            runCatching { ctx.startActivity(Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                .onFailure { Toast.makeText(ctx, tx("Ayar açılamadı"), Toast.LENGTH_SHORT).show() }
        }
    }
}

@Composable
private fun ColumnScope.ListsPage(vm: MainViewModel) {
    val compact by vm.compact.collectAsStateWithLifecycle()
    val round by vm.roundLogos.collectAsStateWithLifecycle()
    val byCount by vm.countriesByCount.collectAsStateWithLifecycle()
    val logoSearch by vm.logoSearch.collectAsStateWithLifecycle()
    val logoLevel by vm.logoLevel.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    Card {
        SwitchRow(tx("Kompakt liste"), tx("İstasyon satırları daha sıkı durur, ekrana daha çok radyo sığar."), compact) { vm.setCompact(it) }
        SwitchRow(tx("Yuvarlak logolar"), tx("İstasyon logoları daire olarak gösterilir."), round) { vm.setRoundLogos(it) }
        Label(tx("Ülke sırası"))
        Segmented(listOf("A-Z", tx("İstasyon sayısı")), if (byCount) 1 else 0, Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp)) { vm.setCountriesByCount(it == 1) }
    }
    Card {
        SwitchRow(tx("Eksik logoları internetten ara"), tx("Logosu olmayan radyolar için dizinde, web sitesinde ve Vikipedi'de logo aranır; bulunamazsa baş harfli simge görünür. Yalnızca radyonun adı ve sitesi kullanılır."), logoSearch) { vm.setLogoSearch(it) }
        if (logoSearch) {
            Label(tx("Logo arama düzeyi"))
            Segmented(listOf(tx("Sıkı"), tx("Dengeli"), tx("Agresif")), logoLevel, Modifier.padding(horizontal = 8.dp)) { vm.setLogoLevel(it) }
            Text(
                listOf(tx("Yalnızca kesin eşleşmeler."), tx("Aynı akış adresi ve sitedeki daha çok simge."), tx("Adı gevşek eşleştirir, siteyi akış adresinden tahmin eder."))[logoLevel],
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontSize = 13.sp, color = Quiet,
            )
            NavRow(tx("Logoları yeniden ara"), tx("Bulunan ve bulunamayan tüm sonuçlar silinir, kendi seçtiğiniz logolar kalır.")) {
                LogoFinder.reset(ctx); Toast.makeText(ctx, tx("Logolar yeniden aranacak"), Toast.LENGTH_SHORT).show()
            }
        }
    }
}

/** Which genres the home page shows. */
@Composable
private fun ColumnScope.GenresPage(vm: MainViewModel) {
    val chosen by vm.homeGenres.collectAsStateWithLifecycle()
    Text(tx("Açık olan türler ana sayfada görünür. Hepsini kapatırsanız Türler bölümü gizlenir. Keşfet'teki türler değişmez."), Modifier.padding(horizontal = 4.dp), fontSize = 14.sp, color = Quiet)
    Card { GENRES.forEach { (tag, name) -> SwitchRow(name, "", tag in chosen) { vm.toggleHomeGenre(tag) } } }
}

@Composable
private fun ColumnScope.DataPage(vm: MainViewModel) {
    val ctx = LocalContext.current
    var addStation by remember { mutableStateOf(false) }
    if (addStation) AddStationDialog(vm) { addStation = false }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) runCatching { ctx.contentResolver.openOutputStream(uri)?.use { it.write(vm.exportText().toByteArray()) } }
            .onSuccess { Toast.makeText(ctx, tx("Yedek kaydedildi"), Toast.LENGTH_SHORT).show() }
            .onFailure { Toast.makeText(ctx, tx("Kaydedilemedi"), Toast.LENGTH_SHORT).show() }
    }
    val exportM3u = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/x-mpegurl")) { uri ->
        if (uri != null) runCatching { ctx.contentResolver.openOutputStream(uri)?.use { it.write(vm.exportPlaylist().toByteArray()) } }
            .onSuccess { Toast.makeText(ctx, tx("Çalma listesi kaydedildi"), Toast.LENGTH_SHORT).show() }
            .onFailure { Toast.makeText(ctx, tx("Kaydedilemedi"), Toast.LENGTH_SHORT).show() }
    }
    val importM3u = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } }.getOrNull()
            val n = text?.let { vm.importPlaylist(it) }
            Toast.makeText(ctx, if (n == null) tx("Dosya okunamadı") else tx("%1\$s radyo favorilere eklendi", n), Toast.LENGTH_LONG).show()
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } }.getOrNull()
            val r = text?.let { vm.importText(it) }
            Toast.makeText(
                ctx, if (r == null) tx("Bu bir Dayı Radyo yedeği değil") else tx("Geri yüklendi: %1\$s favori, %2\$s gizli, %3\$s geçmiş", r.first, r.second, r.third),
                Toast.LENGTH_LONG,
            ).show()
        }
    }
    Card {
        NavRow(tx("Radyo ekle"), tx("Dizinde olmayan bir radyoyu yayın adresiyle ekleyin.")) { addStation = true }
        NavRow(tx("Çalma listesi al"), tx("M3U ya da PLS dosyasındaki radyolar favorilere eklenir.")) { importM3u.launch(arrayOf("*/*")) }
        NavRow(tx("Çalma listesi ver"), tx("Favoriler M3U dosyası olarak kaydedilir.")) { exportM3u.launch("dayi-radyo-favoriler.m3u") }
    }
    Card {
        NavRow(tx("Yedekle"), tx("Favoriler, gizlenenler ve geçmiş bir dosyaya kaydedilir.")) { export.launch("dayi-radyo-yedek.txt") }
        NavRow(tx("Yedeği geri yükle"), tx("Bu ya da başka bir cihazda alınan yedeği açın.")) { import.launch(arrayOf("*/*")) }
    }
}

/** The four themes as small pictures of themselves; the picked one has a ring. */
@Composable
internal fun ThemeSwatches(theme: Int, modifier: Modifier = Modifier, onPick: (Int) -> Unit) = Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
    listOf(0 to tx("Koyu"), 2 to tx("Açık|tema"), 1 to tx("Siyah"), 3 to tx("Sistem")).forEach { (value, name) ->
        val on = theme == value
        val left = when (value) { 1 -> BlackTones; 2 -> LightTones; else -> DarkTones }
        val right = if (value == 3) LightTones else left
        Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).selectable(on, role = Role.RadioButton) { onPick(value) }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(14.dp))
                    .border(if (on) 3.dp else 1.dp, if (on) Red else Quiet.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
            ) {
                listOf(left, right).forEach { t ->
                    Box(Modifier.weight(1f).height(58.dp).background(t.bg), contentAlignment = Alignment.Center) { Box(Modifier.size(16.dp, 8.dp).clip(RoundedCornerShape(4.dp)).background(t.accent)) }
                }
            }
            Text(name, Modifier.padding(top = 6.dp), fontSize = 13.sp, maxLines = 1, fontWeight = if (on) FontWeight.ExtraBold else FontWeight.SemiBold, color = if (on) MaterialTheme.colorScheme.onSurface else Quiet)
        }
    }
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) =
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surface).padding(vertical = 6.dp), content = content)

@Composable
private fun Label(text: String) = Text(text, Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp), fontSize = 16.sp, fontWeight = FontWeight.Bold)

@Composable
private fun NavRow(title: String, sub: String, subColor: androidx.compose.ui.graphics.Color = Quiet, onClick: () -> Unit) =
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(sub, fontSize = 13.sp, lineHeight = 17.sp, color = subColor)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Quiet)
    }

@Composable
private fun SwitchRow(title: String, sub: String, value: Boolean, set: (Boolean) -> Unit) =
    Row(
        Modifier.fillMaxWidth().toggleable(value, role = Role.Switch, onValueChange = set).heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            if (sub.isNotEmpty()) Text(sub, fontSize = 13.sp, lineHeight = 17.sp, color = Quiet)
        }
        Spacer(Modifier.width(12.dp))
        Switch(value, null)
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
        title = { Text(tx("Çalar saat radyo")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (favs.isEmpty()) Text(tx("Önce favorilere bir radyo ekleyin; alarm favorilerinizden birini çalar."))
                else {
                    androidx.compose.material3.TimePicker(time)
                    Text(tx("Günler"), style = MaterialTheme.typography.bodySmall, color = Quiet)
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(DAY_NAMES) { i, d ->
                            androidx.compose.material3.FilterChip(days and (1 shl i) != 0, { days = days xor (1 shl i) }, label = { Text(d) })
                        }
                    }
                    Text(tx("Kendiliğinden kapanma"), style = MaterialTheme.typography.bodySmall, color = Quiet)
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(0, 15, 30, 60, 90)) { m ->
                            androidx.compose.material3.FilterChip(stopAfter == m, { stopAfter = m }, label = { Text(if (m == 0) tx("Hiç") else tx("%1\$s dk", m)) })
                        }
                    }
                    Text(tx("Çalacak radyo"), style = MaterialTheme.typography.bodySmall, color = Quiet)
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
            }) { Text(tx("Kur"), color = Red) }
        },
        dismissButton = {
            Row {
                if (current.enabled) androidx.compose.material3.TextButton({ onSave(current.copy(enabled = false)) }) { Text(tx("Kapat")) }
                androidx.compose.material3.TextButton(onDismiss) { Text(tx("Vazgeç")) }
            }
        },
    )
}

private val DAY_NAMES get() = listOf(tx("Pzt"), tx("Sal"), tx("Çar"), tx("Per"), tx("Cum"), tx("Cmt"), tx("Paz"))

private fun daysText(days: Int): String = when (days and 127) {
    127 -> tx("her gün")
    31 -> tx("hafta içi")
    96 -> tx("hafta sonu")
    else -> DAY_NAMES.filterIndexed { i, _ -> days and (1 shl i) != 0 }.joinToString(" ")
}
