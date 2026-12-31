package tr.radyo.player.ui

import tr.radyo.core.tx
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import tr.radyo.core.L10n
import tr.radyo.core.Updates
import tr.radyo.player.MainViewModel
import tr.radyo.player.data.UpdateState
import tr.radyo.player.data.Updater

/** The windows about versions: the newer one there is to install, and once after that what it brought. */
@Composable
internal fun UpdateWindows(vm: MainViewModel, tv: Boolean) {
    val ask by vm.updateAsk.collectAsStateWithLifecycle()
    val news by vm.whatsNew.collectAsStateWithLifecycle()
    val open by vm.playerOpen.collectAsStateWithLifecycle()
    val release = ask
    val lines = news
    if (release != null) UpdateDialog(vm, release, tv)
    else if (lines != null && !open) {
        val focus = remember { FocusRequester() }
        AlertDialog(
            onDismissRequest = { vm.whatsNew.value = null },
            title = { Text("Dayı Radyo ${vm.updater.current}") },
            text = {
                Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    lines.forEach { Text(it, fontSize = 15.sp, lineHeight = 21.sp) }
                }
            },
            confirmButton = { Button({ vm.whatsNew.value = null }, Modifier.focusRequester(focus)) { Text(tx("Tamam")) } },
        )
        if (tv) FocusFirst(focus)
    }
}

@Composable
private fun FocusFirst(focus: FocusRequester) = LaunchedEffect(Unit) { delay(200); runCatching { focus.requestFocus() } }

/** "There is a newer version": over everything when the app opens, until it is installed or put off. */
@Composable
private fun UpdateDialog(vm: MainViewModel, release: Updates.Release, tv: Boolean) {
    val state by vm.updater.state.collectAsStateWithLifecycle()
    var permission by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val notes = remember(release, L10n.code) { Updates.plainNotes(Updates.notesFor(release.notes, L10n.code)) }
    val loading = state as? UpdateState.Downloading
    AlertDialog(
        onDismissRequest = vm::updateLater,
        title = { Text(if (state is UpdateState.Ready) tx("Sürüm %1\$s hazır", release.version) else tx("Yeni sürüm: %1\$s", release.version)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when {
                    permission -> Text(
                        if (tv) tx("Yükleme izni gerekiyor. Açılan sayfada Dayı Radyo'ya izin verin, geri gelip yeniden Yükle'ye basın. Sayfa açılmadıysa Fire TV'de: ") +
                            tx("Ayarlar → My Fire TV → Geliştirici seçenekleri → Bilinmeyen uygulamaları yükle → Dayı Radyo.")
                        else tx("Yükleme izni gerekiyor. Açılan sayfada Dayı Radyo'ya izin verin, geri gelip yeniden Yükle'ye basın."),
                    )
                    failed -> Text(tx("Yükleme ekranı açılamadı. Biraz sonra yeniden deneyin."))
                    (state as? UpdateState.Failed) != null -> Text((state as UpdateState.Failed).message)
                    notes.isNotBlank() -> Text(notes, fontSize = 14.sp, lineHeight = 20.sp, maxLines = 9, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
                if (loading != null) {
                    Text(tx("İndiriliyor… %%%1\$s", loading.percent), fontWeight = FontWeight.Bold)
                    LinearProgressIndicator({ loading.percent / 100f }, Modifier.fillMaxWidth())
                } else if (!permission) Text(tx("Ayarların ve favorilerin aynen kalır."), fontSize = 13.sp, color = Quiet)
            }
        },
        confirmButton = {
            // The window opens with "Yükle" focused for the remote, not with the first button in the row.
            Row(Modifier.focusProperties { onEnter = { focus.requestFocus() } }.focusGroup().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(vm::updateLater) { Text(tx("Sonra")) }
                Button(
                    {
                        if (loading == null) {
                            permission = false; failed = false
                            vm.installRelease(release) { r -> permission = r == Updater.InstallResult.NEEDS_PERMISSION; failed = r == Updater.InstallResult.FAILED }
                        }
                    },
                    Modifier.focusRequester(focus),
                ) { Text(tx("Yükle")) }
            }
        },
    )
    if (tv) FocusFirst(focus)
}
