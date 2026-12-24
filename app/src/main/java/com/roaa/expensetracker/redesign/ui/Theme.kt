package com.roaa.expensetracker.redesign.ui

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.WindowCompat
import com.roaa.expensetracker.R
import com.roaa.expensetracker.composable.isNightMode

/** Colors of the new design. Orange means "do this" or "this is you", red only over a limit, delete or error. */
@Immutable
data class Palette(
    val isDark: Boolean,
    val background: Color,
    val card: Color,
    val field: Color,
    val line: Color,
    val bar: Color,
    val text: Color,
    val muted: Color,
    val soft: Color,
    val onSoft: Color,
    val income: Color,
    val error: Color,
    val close: Color,
    val overShape: Color,
    val overCard: Color,
    val onOverCard: Color,
    val quietBar: Color,
    /** Behind the colored category icons. Light in the dark theme too, so the icons stay visible. */
    val iconTile: Color,
    val iconCircle: Color,
    val snackbar: Color,
    val onSnackbar: Color,
    val snackbarAction: Color,
    val scrim: Color,
    val shadow: Color,
) {
    val orange = Color(0xFFE8961A)
    val onOrange = Color(0xFF2A1800)
    val onOrangeMuted = Color(0xFF432700)
    val orangeTrack = Color(0xFFF3AE47)
}

private val lightPalette = Palette(
    isDark = false,
    background = Color(0xFFFCFBF9), card = Color(0xFFF5F2EC), field = Color(0xFFE9E3D8), line = Color(0xFFE5DFD4),
    bar = Color.White, text = Color(0xFF1F1A13), muted = Color(0xFF5F574B), soft = Color(0xFFFFE7C4),
    onSoft = Color(0xFF6B3C00), income = Color(0xFF1B6B45), error = Color(0xFFB3261E), close = Color(0xFFB3401E),
    overShape = Color(0xFFF08C7D), overCard = Color(0xFFFFDAD6), onOverCard = Color(0xFF93000A),
    quietBar = Color(0xFFBDB3A3), iconTile = Color(0xFFF5F2EC), iconCircle = Color.White,
    snackbar = Color(0xFF2B251C), onSnackbar = Color.White, snackbarAction = Color(0xFFFFC46B),
    scrim = Color(0x7A161824), shadow = Color(0x2E462A00),
)

private val darkPalette = Palette(
    isDark = true,
    background = Color(0xFF12100D), card = Color(0xFF1E1B16), field = Color(0xFF383228), line = Color(0xFF2E2A23),
    bar = Color(0xFF29251E), text = Color(0xFFF1ECE4), muted = Color(0xFFB5AC9E), soft = Color(0xFF4A3210),
    onSoft = Color(0xFFFFDDA8), income = Color(0xFF86D8A8), error = Color(0xFFFFB4AB), close = Color(0xFFFF9B7A),
    overShape = Color(0xFF9A3A2E), overCard = Color(0xFF5C201C), onOverCard = Color(0xFFFFB4AB),
    quietBar = Color(0xFF756C5E), iconTile = Color(0xFFE3DCD0), iconCircle = Color(0xFFE3DCD0),
    snackbar = Color(0xFFF1ECE4), onSnackbar = Color(0xFF1F1A13), snackbarAction = Color(0xFF8A4B00),
    scrim = Color(0x9E000000), shadow = Color(0x8C000000),
)

val LocalPalette = staticCompositionLocalOf { lightPalette }
val palette: Palette @Composable get() = LocalPalette.current

@OptIn(ExperimentalTextApi::class)
private fun manrope(weight: Int) = Font(
    R.font.manrope_variable, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight))
)

val Manrope = FontFamily(manrope(500), manrope(600), manrope(700), manrope(800))

/** Used for every amount. */
val Outfit = FontFamily(Font(R.font.outfitmedium, FontWeight.Medium))

@Composable
fun RedesignTheme(dark: Boolean = isNightMode(), content: @Composable () -> Unit) {
    val p = if (dark) darkPalette else lightPalette
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).run {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
    // Material components, such as the date picker, take their colors from here
    val scheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = p.orange, onPrimary = p.onOrange, primaryContainer = p.soft, onPrimaryContainer = p.onSoft,
        secondary = p.orange, onSecondary = p.onOrange, secondaryContainer = p.soft, onSecondaryContainer = p.onSoft,
        tertiaryContainer = p.soft, onTertiaryContainer = p.onSoft, background = p.background, onBackground = p.text,
        surface = p.background, onSurface = p.text, surfaceVariant = p.field, onSurfaceVariant = p.muted,
        surfaceContainerLowest = p.background, surfaceContainerLow = p.background, surfaceContainer = p.card,
        surfaceContainerHigh = p.background, surfaceContainerHighest = p.field, outline = p.muted,
        outlineVariant = p.line, error = p.error,
    )
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
