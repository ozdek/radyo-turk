package tr.radyo.player.ui

import android.app.Activity
import android.graphics.Bitmap
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tr.radyo.core.CoverColors
import tr.radyo.player.R

/** The colours of one look: ground, cards, raised parts, text, quiet text, accent and what is written on the accent. */
internal data class Tones(
    val bg: Color, val card: Color, val raised: Color, val ink: Color, val quiet: Color, val accent: Color, val onAccent: Color, val nav: Color,
)

internal val DarkTones = Tones(
    Color(0xFF101C26), Color(0xFF1B2C3A), Color(0xFF27404F), Color(0xFFF7F0E1), Color(0xFFA9B8C2), Color(0xFFF0783A), Color(0xFF14100C), Color(0xFF16242F),
)

/** Black background for OLED screens. */
internal val BlackTones = DarkTones.copy(bg = Color.Black, card = Color(0xFF14181B), raised = Color(0xFF22292E), nav = Color(0xFF0B0E10))

internal val LightTones = Tones(
    Color.White, Color(0xFFEDF1F3), Color(0xFFDCE4E8), Color(0xFF14212B), Color(0xFF50606B), Color(0xFFBF4A10), Color.White, Color(0xFFF4F7F8),
)

/** The app's own orange, for the big card and the logo's surroundings: the same in every theme. */
internal val Brand = Color(0xFFE9702E)

internal fun scheme(t: Tones, dark: Boolean): ColorScheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(
    primary = t.accent, onPrimary = t.onAccent, primaryContainer = t.accent, onPrimaryContainer = t.onAccent,
    secondary = t.accent, onSecondary = t.onAccent, secondaryContainer = t.accent, onSecondaryContainer = t.onAccent,
    background = t.bg, onBackground = t.ink, surface = t.card, onSurface = t.ink,
    surfaceVariant = t.raised, onSurfaceVariant = t.quiet, outline = t.quiet, outlineVariant = t.raised,
    surfaceContainerLowest = t.bg, surfaceContainerLow = t.card, surfaceContainer = t.card, surfaceContainerHigh = t.card,
    surfaceContainerHighest = t.raised, surfaceTint = t.card, inverseSurface = t.ink, inverseOnSurface = t.bg,
)

/** The accent colour of the look around it (the setting's name in the code before there were themes). */
internal val Red: Color @Composable get() = MaterialTheme.colorScheme.primary

/** Text that stands back: subtitles, hints, idle icons. */
internal val Quiet: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant

@OptIn(ExperimentalTextApi::class)
private fun figtree(w: FontWeight) = Font(R.font.figtree, w, variationSettings = FontVariation.Settings(FontVariation.weight(w.weight)))

internal val Figtree = FontFamily(
    figtree(FontWeight.Normal), figtree(FontWeight.Medium), figtree(FontWeight.SemiBold), figtree(FontWeight.Bold), figtree(FontWeight.ExtraBold),
)

private val RadioType: Typography = Typography().run {
    fun TextStyle.fig(w: FontWeight? = null) = copy(fontFamily = Figtree, fontWeight = w ?: fontWeight)
    copy(
        displayLarge = displayLarge.fig(), displayMedium = displayMedium.fig(), displaySmall = displaySmall.fig(),
        headlineLarge = headlineLarge.fig(FontWeight.ExtraBold), headlineMedium = headlineMedium.fig(FontWeight.ExtraBold),
        headlineSmall = headlineSmall.fig(FontWeight.ExtraBold).copy(fontSize = 26.sp, letterSpacing = (-0.4).sp),
        titleLarge = titleLarge.fig(FontWeight.ExtraBold), titleMedium = titleMedium.fig(FontWeight.Bold), titleSmall = titleSmall.fig(FontWeight.Bold),
        bodyLarge = bodyLarge.fig(), bodyMedium = bodyMedium.fig(), bodySmall = bodySmall.fig(),
        labelLarge = labelLarge.fig(FontWeight.Bold), labelMedium = labelMedium.fig(FontWeight.SemiBold), labelSmall = labelSmall.fig(FontWeight.SemiBold),
    )
}

/** [theme]: 0 dark, 1 black, 2 light, 3 what the phone uses. */
@Composable
internal fun isDark(theme: Int): Boolean = when (theme) { 2 -> false; 3 -> isSystemInDarkTheme(); else -> true }

@Composable
internal fun RadioTheme(theme: Int, content: @Composable () -> Unit) {
    val dark = isDark(theme)
    val tones = when { !dark -> LightTones; theme == 1 -> BlackTones; else -> DarkTones }
    MaterialTheme(colorScheme = remember(tones) { scheme(tones, dark) }, typography = RadioType, content = content)
}

/** Dark or light icons in the status and navigation bars, to be readable on what is behind them. */
@Composable
internal fun BarIcons(darkBehind: Boolean) {
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).run { isAppearanceLightStatusBars = !darkBehind; isAppearanceLightNavigationBars = !darkBehind }
    }
}

/** The player's look, taken from the picture at [url]: a dark ground in its main colour with a light accent. The app's dark look while there is none. */
@Composable
internal fun rememberPlayerTones(url: String?, on: Boolean): Tones {
    val ctx = LocalContext.current.applicationContext
    val tones by produceState(url?.let { cache[it] }?.takeIf { on } ?: DarkTones, url, on) {
        if (!on || url == null) { value = DarkTones; return@produceState }
        cache[url]?.let { value = it; return@produceState }
        val got = withContext(Dispatchers.Default) {
            runCatching {
                val req = ImageRequest.Builder(ctx).data(url).size(48).allowHardware(false).build()
                val img = (SingletonImageLoader.get(ctx).execute(req) as? SuccessResult)?.image ?: return@runCatching null
                val small = Bitmap.createScaledBitmap(img.toBitmap(), 32, 32, true)
                val px = IntArray(32 * 32)
                small.getPixels(px, 0, 32, 0, 0, 32, 32)
                CoverColors.of(px)
            }.getOrNull()
        }
        val t = if (got == null) DarkTones else Tones(
            Color(got.ground), Color(got.card), Color(got.raised), Color(0xFFFFF4EA), Color(got.quiet), Color(got.accent), Color(got.ground), Color(got.ground),
        )
        if (got != null) { if (cache.size > 60) cache.clear(); cache[url] = t }
        value = t
    }
    return tones
}

private val cache = java.util.concurrent.ConcurrentHashMap<String, Tones>()

/** Shows [content] in the player's own colours, whatever the app's theme is. */
@Composable
internal fun PlayerTheme(tones: Tones, content: @Composable () -> Unit) {
    @Composable fun move(c: Color) = androidx.compose.animation.animateColorAsState(c, androidx.compose.animation.core.tween(600), label = "tone").value
    val t = Tones(move(tones.bg), move(tones.card), move(tones.raised), move(tones.ink), move(tones.quiet), move(tones.accent), move(tones.onAccent), move(tones.nav))
    MaterialTheme(colorScheme = scheme(t, dark = true), typography = MaterialTheme.typography) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides t.ink, content = content)
    }
}
