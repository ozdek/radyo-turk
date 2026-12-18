package tr.radyo.player.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.NumberFormat
import java.util.Locale
import tr.radyo.core.Countries
import tr.radyo.core.NameCount
import tr.radyo.player.MainViewModel

/** "Türkiye · 1.234" with the flag: what the countries list shows for a country. */
internal fun countryLine(c: NameCount): Triple<String, String, String> =
    Triple(Countries.flag(c.name).ifEmpty { "🌍" }, Countries.name(c.name), NumberFormat.getIntegerInstance(Locale.forLanguageTag("tr")).format(c.count))

/** The countries tab: every country of the directory with its flag and number of stations; tapping one lists its radios. */
@Composable
internal fun CountriesScreen(vm: MainViewModel, onPicked: () -> Unit) {
    val counts by vm.countryCounts.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { vm.loadCountries() }
    val byCount by vm.countriesByCount.collectAsStateWithLifecycle()
    val all = remember(counts, byCount) { Countries.page(counts, byCount) }
    val shown = if (query.isBlank()) all else all.filter { Countries.name(it.name).contains(query.trim(), ignoreCase = true) }
    Column(Modifier.fillMaxSize()) {
        Text("Ülkeler", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp))
        OutlinedTextField(
            query, { query = it }, singleLine = true, placeholder = { Text("Ülke ara") }, leadingIcon = { Icon(Icons.Filled.Search, null) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            androidx.compose.material3.FilterChip(!byCount, { vm.setCountriesByCount(false) }, label = { Text("A-Z") })
            androidx.compose.material3.FilterChip(byCount, { vm.setCountriesByCount(true) }, label = { Text("İstasyon sayısı") })
        }
        if (counts.isEmpty()) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.padding(24.dp))
                CircularProgressIndicator()
                Text("Ülkeler yükleniyor… (bağlantı yoksa liste boş kalır)", Modifier.padding(16.dp), color = Color(0xFFAAAAAA))
            }
        } else LazyColumn(Modifier.fillMaxSize()) {
            items(shown, key = { it.name }) { c ->
                val (flag, name, n) = countryLine(c)
                Row(
                    Modifier.fillMaxWidth().clickable { vm.setCountry(c.name); onPicked() }.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(flag, fontSize = 26.sp)
                    Spacer(Modifier.width(14.dp))
                    Text(name, Modifier.weight(1f))
                    Text("$n istasyon", style = MaterialTheme.typography.bodySmall, color = Color(0xFFAAAAAA))
                }
            }
        }
    }
}
