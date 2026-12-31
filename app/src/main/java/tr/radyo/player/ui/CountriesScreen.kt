package tr.radyo.player.ui

import tr.radyo.core.tx
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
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
    Triple(Countries.flag(c.name).ifEmpty { "🌍" }, Countries.name(c.name), NumberFormat.getIntegerInstance(tr.radyo.core.L10n.locale).format(c.count))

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
        SearchPill(query, { query = it }, tx("Ülke ara"), Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("A-Z", !byCount) { vm.setCountriesByCount(false) }
            Pill(tx("İstasyon sayısı"), byCount) { vm.setCountriesByCount(true) }
        }
        if (counts.isEmpty()) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.padding(24.dp))
                CircularProgressIndicator()
                Text(tx("Ülkeler yükleniyor… (bağlantı yoksa liste boş kalır)"), Modifier.padding(16.dp), color = Quiet)
            }
        } else LazyColumn(Modifier.fillMaxSize()) {
            items(shown, key = { it.name }) { c ->
                val (flag, name, n) = countryLine(c)
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp).clip(RoundedCornerShape(18.dp)).clickable { vm.openCountry(c.name); onPicked() }.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) { Text(flag, fontSize = 24.sp) }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(tx("%1\$s istasyon", n), fontSize = 13.sp, color = Quiet)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = Quiet)
                }
            }
        }
    }
}
