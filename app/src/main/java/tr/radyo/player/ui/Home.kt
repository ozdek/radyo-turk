package tr.radyo.player.ui

import tr.radyo.core.tx
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import tr.radyo.core.Played
import tr.radyo.core.RadioStation
import tr.radyo.core.StationOrder
import tr.radyo.player.MainViewModel
import tr.radyo.player.R

/** What the home page's big card is about. */
internal class Carry(val station: RadioStation, val label: String, val detail: String, val playing: Boolean, val buffering: Boolean, val current: Boolean)

/** The radio that plays, else the one last listened to, else null (nothing listened to yet). */
@Composable
internal fun rememberCarry(vm: MainViewModel): Carry? {
    val play by vm.play.collectAsStateWithLifecycle()
    val stations by vm.history.stations.collectAsStateWithLifecycle()
    val times by vm.history.playedAt.collectAsStateWithLifecycle()
    play.station?.let {
        return Carry(it, if (play.playing || play.buffering) tx("Şimdi çalıyor") else tx("Duraklatıldı"), if (play.buffering) tx("Bağlanıyor…") else play.song ?: tx("Canlı yayın"), play.playing, play.buffering, true)
    }
    val last = stations.firstOrNull() ?: return null
    return Carry(last, tx("Kaldığın yerden"), Played.lastText(times[last.uuid] ?: 0L, System.currentTimeMillis()), playing = false, buffering = false, current = false)
}

/** The first page: carry on with the last radio, the favourites, what is on the rise in Turkey, and genres. */
@Composable
internal fun HomeScreen(vm: MainViewModel, wide: Boolean, onHistory: () -> Unit, onSearch: () -> Unit, onFavorites: () -> Unit, onBrowse: () -> Unit) {
    val favs by vm.favorites.items.collectAsStateWithLifecycle()
    val trending by vm.trending.collectAsStateWithLifecycle()
    val chosen by vm.homeGenres.collectAsStateWithLifecycle()
    val genres = GENRES.filter { it.first in chosen }
    LaunchedEffect(Unit) { vm.loadTrending() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 10.dp, bottom = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp).heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!wide) {
                Image(painterResource(R.drawable.logo_round), null, Modifier.size(44.dp).clip(CircleShape))
                Spacer(Modifier.width(10.dp))
            }
            Text(
                greetingLine(vm), Modifier.weight(1f), overflow = TextOverflow.Ellipsis,
                fontSize = if (wide) 28.sp else 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp, maxLines = 1,
            )
            IconDot(Icons.Rounded.History, tx("Geçmiş"), onClick = onHistory)
            IconDot(Icons.Rounded.Search, tx("Ara"), onClick = onSearch)
        }
        Spacer(Modifier.height(10.dp))
        CarryCard(vm, onBrowse)
        Spacer(Modifier.height(18.dp))
        SectionHead(tx("Favorilerin"), onAll = if (favs.isEmpty()) null else onFavorites)
        if (favs.isEmpty()) Text(tx("Bir radyonun yanındaki kalbe dokun, burada dursun."), Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = Quiet, fontSize = 14.sp)
        else LazyRow(Modifier.padding(top = 6.dp), contentPadding = PaddingValues(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            items(favs, key = { it.uuid }) { s ->
                Column(
                    Modifier.width(88.dp).clip(RoundedCornerShape(20.dp)).clickable { vm.play(s, favs) }.padding(vertical = 6.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Logo(s, 72, shape = CircleShape)
                    Text(
                        s.name, Modifier.padding(top = 7.dp), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                        lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (trending.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            SectionHead(tx("Türkiye'de trend"), onAll = { vm.browse(by = StationOrder.Trending); onBrowse() })
            Spacer(Modifier.height(6.dp))
            if (wide) Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                trending.take(6).chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        pair.forEach { TrendCard(vm, it, trending, Modifier.weight(1f)) }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(trending, key = { it.uuid }) { s -> TrendCard(vm, s, trending, Modifier.width(184.dp)) }
            }
        }
        val columns = if (wide) 4 else 2
        if (genres.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            SectionHead(tx("Türler"), onAll = { vm.browse(); onBrowse() })
            Spacer(Modifier.height(6.dp))
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                genres.chunked(columns).forEach { line ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        line.forEach { (tag, name, color) ->
                            Box(
                                Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(color).clickable { vm.browse(tag); onBrowse() }
                                    .heightIn(min = 58.dp).padding(horizontal = 16.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) { Text(name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1) }
                        }
                        // A short last line keeps the size of the tiles above it.
                        repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

/** The big card: the radio between two loudspeakers, its logo and the play button below. */
@Composable
private fun CarryCard(vm: MainViewModel, onBrowse: () -> Unit) {
    val c = rememberCarry(vm)
    val full by vm.fullPlayer.collectAsStateWithLifecycle()
    val card = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(28.dp)).sunRays()
        .clickable { if (c == null) onBrowse() else if (!c.current) vm.play(c.station) else if (full) vm.openPlayer() }
    if (c == null) {
        // Nothing listened to yet: an invitation, with no speakers.
        Row(card.heightIn(min = 132.dp).padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f)) {
                Text(tx("Hoş geldin"), color = OnBrand, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(tx("İlk radyonu bul"), color = OnBrand, fontSize = 25.sp, lineHeight = 29.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp)
                Text(tx("Türkiye'den ve dünyadan binlerce radyo"), color = OnBrand, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            IconDot(Icons.Rounded.Explore, tx("Keşfet"), size = 56.dp, iconSize = 28.dp, bg = BrandButton, tint = Color.White) { onBrowse() }
        }
        return
    }
    val sounding = c.playing && !c.buffering
    val beat = beat(sounding)
    // A long word gets smaller letters, so that it is not broken in two.
    val size = if (c.station.name.split(' ').maxOf { it.length } > 9) 19 else 23
    Column(card.padding(horizontal = 8.dp, vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(c.label, color = OnBrand, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        // A tablet's wide card keeps the speakers next to the name.
        BoxWithConstraints(Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(top = 4.dp)) {
            val speaker = minOf(maxWidth * 0.29f, 118.dp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Speaker(speaker, beat)
                Text(
                    c.station.name, Modifier.weight(1f).padding(horizontal = 4.dp), color = OnBrand, fontSize = size.sp, lineHeight = (size + 4).sp,
                    fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis,
                )
                Speaker(speaker, beat, Modifier.graphicsLayer { scaleX = -1f })
            }
        }
        Text(
            c.detail, Modifier.padding(start = 10.dp, end = 10.dp, top = 6.dp), color = OnBrand, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Logo(c.station, 64, shape = RoundedCornerShape(18.dp))
            if (c.buffering) Box(Modifier.size(64.dp).background(BrandButton, CircleShape), Alignment.Center) { CircularProgressIndicator(Modifier.size(28.dp), color = Color.White, strokeWidth = 2.5.dp) }
            else IconDot(
                if (c.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (c.playing) tx("Duraklat") else tx("Çal"),
                size = 64.dp, iconSize = 32.dp, bg = BrandButton, tint = Color.White,
            ) { if (c.current) vm.togglePlay() else vm.play(c.station) }
        }
    }
}

@Composable
private fun TrendCard(vm: MainViewModel, s: RadioStation, queue: List<RadioStation>, modifier: Modifier) {
    val play by vm.play.collectAsStateWithLifecycle()
    val current = play.station?.uuid == s.uuid
    Row(
        modifier.clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surface).clickable { vm.play(s, queue) }.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Logo(s, 46)
        Column(Modifier.weight(1f)) {
            Text(s.name, color = if (current) Red else MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(genreOf(s) ?: tx("Canlı yayın"), color = Quiet, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (current) EqBars(play.playing)
    }
}

/** The first genre a station gives itself. */
internal fun genreOf(s: RadioStation): String? = s.tags.split(',').firstOrNull()?.trim()?.takeIf { it.isNotBlank() }?.let(::titled)
