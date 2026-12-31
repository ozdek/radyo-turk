package tr.radyo.player.ui

import tr.radyo.core.tx
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A page's name at its top, with its buttons on the right. */
@Composable
internal fun PageTitle(text: String, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp).heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text, Modifier.weight(1f).semantics { heading() }, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.6).sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        actions()
    }
}

/** A heading inside a page, with "Tümü" when there is more to see. */
@Composable
internal fun SectionHead(text: String, modifier: Modifier = Modifier, onAll: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().heightIn(min = 40.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f).semantics { heading() }, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.2).sp)
        if (onAll != null) Text(
            tx("Tümü"), Modifier.clip(CircleShape).clickable(onClick = onAll).padding(horizontal = 10.dp, vertical = 8.dp),
            color = Red, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
        )
    }
}

/** A pill to choose or open something with. */
@Composable
internal fun Pill(
    text: String, on: Boolean, modifier: Modifier = Modifier, icon: ImageVector? = null, after: ImageVector? = null, afterLabel: String? = null,
    height: Dp = 42.dp, idle: Color = MaterialTheme.colorScheme.surface, onClick: () -> Unit,
) {
    val fg = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Row(
        modifier.clip(CircleShape).background(if (on) Red else idle).selectable(on, role = Role.Button, onClick = onClick)
            .heightIn(min = height).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(18.dp), tint = fg)
        Text(text, color = fg, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        if (after != null) Icon(after, afterLabel, Modifier.size(16.dp), tint = fg)
    }
}

/** One choice out of a few, side by side in one rounded bar. */
@Composable
internal fun Segmented(options: List<String>, selected: Int, modifier: Modifier = Modifier, height: Dp = 42.dp, fontSize: TextUnit = 14.sp, onPick: (Int) -> Unit) {
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(MaterialTheme.colorScheme.surface).padding(4.dp).selectableGroup()) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            val bg by animateColorAsState(if (on) Red else Color.Transparent, label = "segment")
            Box(
                Modifier.weight(1f).clip(CircleShape).background(bg).selectable(on, role = Role.Tab) { onPick(i) }.heightIn(min = height).padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (on) MaterialTheme.colorScheme.onPrimary else Quiet, fontSize = fontSize, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** A round button with an icon; [bg] is transparent for the quiet ones. */
@Composable
internal fun IconDot(
    icon: ImageVector, label: String, modifier: Modifier = Modifier, size: Dp = 48.dp, iconSize: Dp = 24.dp,
    bg: Color = Color.Transparent, tint: Color = MaterialTheme.colorScheme.onSurface, shape: androidx.compose.ui.graphics.Shape = CircleShape, onClick: () -> Unit,
) = Box(modifier.size(size).clip(shape).background(bg).clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
    Icon(icon, label, Modifier.size(iconSize), tint = tint)
}

/** The little dancing bars beside what is playing; they rest while it is paused. */
@Composable
internal fun EqBars(playing: Boolean, modifier: Modifier = Modifier, color: Color = Red, size: Dp = 18.dp) {
    if (!playing) { Bars(modifier, color, size) { REST[it] }; return }
    val t = rememberInfiniteTransition(label = "bars")
    val moving = DURATIONS.map { ms -> t.animateFloat(0.25f, 1f, infiniteRepeatable(tween(ms, easing = LinearEasing), RepeatMode.Reverse), label = "bar") }
    Bars(modifier, color, size) { moving[it].value }
}

private val REST = listOf(0.4f, 0.7f, 0.5f, 0.3f)
private val DURATIONS = listOf(430, 610, 520, 700)

@Composable
private fun Bars(modifier: Modifier, color: Color, size: Dp, height: (Int) -> Float) = Canvas(modifier.size(size)) {
    val w = this.size.width / 5.5f
    repeat(4) { i ->
        val h = this.size.height * height(i)
        drawRoundRect(color, Offset(i * w * 1.5f, this.size.height - h), Size(w, h), CornerRadius(w / 2))
    }
}

private val RAYS = listOf(
    listOf(-400, -40, -400, -110), listOf(-400, -190, -400, -300), listOf(-330, -400, -220, -400), listOf(-140, -400, -60, -400),
    listOf(20, -400, 100, -400), listOf(180, -400, 290, -400), listOf(400, -320, 400, -210), listOf(400, -130, 400, -50),
)

/** The logo's sun rays on its orange, behind the big card. */
internal fun Modifier.sunRays(): Modifier = background(Brand).drawBehind {
    val k = maxOf(size.width / 400f, size.height / 180f)
    val x = size.width / 2; val y = size.height - 20 * k
    RAYS.forEach { (a, b, c, d) ->
        drawPath(Path().apply { moveTo(x, y); lineTo(x + a * k, y + b * k); lineTo(x + c * k, y + d * k); close() }, Color(0xBFF6A05A))
    }
}

/** Dark text and buttons for the orange card. */
internal val OnBrand = Color(0xFF1A0E06)
internal val BrandButton = Color(0xFF14212B)

/** The genres the home page can show as coloured tiles (the settings pick which): what the directory calls them, how they are written, their colour (white text is readable on each). */
internal val GENRES get() = listOf(
    Triple("türkü", tx("Türkü"), Color(0xFF5B6B1B)), Triple("haber", tx("Haber"), Color(0xFF1F5FA8)), Triple("arabesk", tx("Arabesk"), Color(0xFF8A1C3C)),
    Triple("slow", "Slow", Color(0xFF20655F)), Triple("pop", "Pop", Color(0xFF7A2E6B)), Triple("rock", "Rock", Color(0xFF4A4F57)),
    Triple("spor", tx("Spor"), Color(0xFF2B6E3A)), Triple("dini", tx("Dini"), Color(0xFF3F4C94)),
    Triple("klasik", tx("Klasik"), Color(0xFF6B4A2B)), Triple("jazz", "Jazz", Color(0xFF5A3F8F)),
)

/** "Türkü, Haber": the genres picked for the home page, in words. */
internal fun genreNames(chosen: Set<String>): String = GENRES.filter { it.first in chosen }.joinToString { it.second }.ifEmpty { tx("Hiçbiri") }

/** "türkü" → "Türkü", with Turkish letters. */
internal fun titled(tag: String): String = tag.replaceFirstChar { it.titlecase(tr.radyo.core.L10n.locale) }
