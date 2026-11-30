package com.tide.ui.design

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/** Tide design tokens. Values mirror docs/DESIGN.md and design/src/tide.css. */
@Immutable
data class TideColors(
    val paper: Color,
    val paper2: Color,
    val card: Color,
    val line: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val water: Color,
    val water2: Color,
    val warn: Color,
    val warnSoft: Color,
    val scrim: Color,
    val isDark: Boolean,
    private val categories: Map<String, Color>,
) {
    fun category(name: String?): Color = categories[name] ?: ink3
}

private val LightColors = TideColors(
    paper = Color(0xFFF3F7F5), paper2 = Color(0xFFE9EFEC), card = Color(0xFFFFFFFF),
    line = Color(0x1A14292B),
    ink = Color(0xFF14292B), ink2 = Color(0xFF3F5654), ink3 = Color(0xFF5A6E6C),
    accent = Color(0xFF2C7A73), onAccent = Color(0xFFFFFFFF), accentSoft = Color(0xFFD6E9E5),
    water = Color(0xFF7FC3B8), water2 = Color(0xFFA5D8CF),
    warn = Color(0xFF8E3F27), warnSoft = Color(0xFFF6E3DA),
    scrim = Color(0x6110191B), isDark = false,
    categories = mapOf(
        "Food" to Color(0xFF2C7A73), "Transport" to Color(0xFF3F78A5), "Groceries" to Color(0xFF4F8A35),
        "Bills" to Color(0xFF7566AE), "Shopping" to Color(0xFFB8603F), "Fun" to Color(0xFF9A6A12),
        "Health" to Color(0xFFB05577),
    ),
)

private val DarkColors = TideColors(
    paper = Color(0xFF0F1B1C), paper2 = Color(0xFF0B1516), card = Color(0xFF162526),
    line = Color(0x17FFFFFF),
    ink = Color(0xFFE6F1EF), ink2 = Color(0xFFB5C8C5), ink3 = Color(0xFF8FA6A3),
    accent = Color(0xFF6CC4B7), onAccent = Color(0xFF07211E), accentSoft = Color(0xFF1D3A38),
    water = Color(0xFF2F7F76), water2 = Color(0xFF3F9A8F),
    warn = Color(0xFFF3A98F), warnSoft = Color(0xFF3B2219),
    scrim = Color(0x8C000000), isDark = true,
    categories = mapOf(
        "Food" to Color(0xFF6CC4B7), "Transport" to Color(0xFF7FB4DD), "Groceries" to Color(0xFF9CCB7C),
        "Bills" to Color(0xFFB4A8E0), "Shopping" to Color(0xFFEFA588), "Fun" to Color(0xFFEBC477),
        "Health" to Color(0xFFE39AB4),
    ),
)

/**
 * Fonts. The design calls for Instrument Serif (display) and Figtree (body).
 * Until the TTF files are added to res/font, system serif and sans-serif are used.
 * To switch: add the files, then replace these two values with FontFamily(Font(R.font.xxx, ...)).
 */
object TideFonts {
    val display: FontFamily = FontFamily.Serif
    val body: FontFamily = FontFamily.SansSerif
}

/** Text styles. 13sp is the smallest size used. Tabular figures keep amounts aligned. */
object TideText {
    private fun body(size: TextUnit, weight: FontWeight = FontWeight.Normal) = TextStyle(
        fontFamily = TideFonts.body, fontSize = size, fontWeight = weight,
        lineHeight = size * 1.4f, fontFeatureSettings = "tnum",
    )

    private fun display(size: TextUnit) = TextStyle(
        fontFamily = TideFonts.display, fontSize = size, fontWeight = FontWeight.Normal,
        lineHeight = size * 1.1f, fontFeatureSettings = "tnum",
    )

    val meta = body(13.sp)
    val bodyText = body(14.sp)
    val bodyStrong = body(14.sp, FontWeight.Medium)
    val label = body(14.sp, FontWeight.SemiBold)
    val title16 = body(16.sp, FontWeight.SemiBold)
    val section = body(18.sp, FontWeight.SemiBold)
    val screenTitle = display(32.sp)
    val subTitle = display(28.sp)
    val money24 = display(24.sp)
    val money44 = display(44.sp)
    val money56 = display(56.sp)
}

private val LocalTideColors = compositionLocalOf { LightColors }

object Tide {
    val colors: TideColors
        @Composable @ReadOnlyComposable get() = LocalTideColors.current
}

private fun scheme(c: TideColors): ColorScheme =
    if (c.isDark) darkColorScheme(
        primary = c.accent, onPrimary = c.onAccent, background = c.paper, onBackground = c.ink,
        surface = c.card, onSurface = c.ink, surfaceVariant = c.paper2, onSurfaceVariant = c.ink2,
        outline = c.line, error = c.warn,
    ) else lightColorScheme(
        primary = c.accent, onPrimary = c.onAccent, background = c.paper, onBackground = c.ink,
        surface = c.card, onSurface = c.ink, surfaceVariant = c.paper2, onSurfaceVariant = c.ink2,
        outline = c.line, error = c.warn,
    )

@Composable
fun TideTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkColors else LightColors
    CompositionLocalProvider(LocalTideColors provides colors) {
        MaterialTheme(colorScheme = scheme(colors), content = content)
    }
}

/** True when the user turned animations off in system settings. Motion should become near-instant. */
@Composable
fun rememberReduceMotion(): Boolean {
    val ctx = LocalContext.current
    return remember {
        try {
            Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        } catch (_: Exception) {
            false
        }
    }
}

@Suppress("unused")
private val keepImport = TextOverflow.Clip
