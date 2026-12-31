package tr.radyo.player.ui

import tr.radyo.core.tx
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import tr.radyo.player.MainViewModel

/** Adds a radio the listener knows the stream link of; it goes to the favourites. */
@Composable
internal fun AddStationDialog(vm: MainViewModel, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(tx("Kendi radyonu ekle")) },
        text = {
            Column {
                OutlinedTextField(name, { name = it }, singleLine = true, label = { Text(tx("Radyo adı")) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(url, { url = it }, singleLine = true, label = { Text(tx("Yayın adresi (http://… veya https://…)")) }, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton({
                if (vm.addCustom(name, url)) { Toast.makeText(ctx, tx("Favorilere eklendi"), Toast.LENGTH_SHORT).show(); onClose() }
                else Toast.makeText(ctx, tx("Geçerli bir yayın adresi yazın"), Toast.LENGTH_SHORT).show()
            }) { Text(tx("Ekle"), color = Red) }
        },
        dismissButton = { TextButton(onClose) { Text(tx("Vazgeç")) } },
    )
}
