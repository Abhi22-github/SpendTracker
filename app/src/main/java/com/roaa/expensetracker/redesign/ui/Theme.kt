package com.roaa.expensetracker.redesign.ui

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.core.view.WindowCompat
import com.roaa.expensetracker.R

/** Colors of the design. Orange means "do this" or "this is you", red only over a limit, delete or error. */
@Immutable
data class Palette(
    val isDark: Boolean,
    val background: Color,
    val card: Color,
    /** Behind bars, switches and round buttons. */
    val track: Color,
    val line: Color,
    /** Around fields, choices and second buttons. */
    val fieldLine: Color,
    val bar: Color,
    val barLine: Color,
    val text: Color,
    val muted: Color,
    /** Pale orange of everything that is chosen. */
    val soft: Color,
    val onSoft: Color,
    val quietBar: Color,
    val income: Color,
    val error: Color,
    val close: Color,
    val overDay: Color,
    val deleteTile: Color,
    val onDeleteTile: Color,
    val iconTile: Color,
    val hero: Color,
    val heroMuted: Color,
    val heroTrack: Color,
    val switchOff: Color,
    val segment: Color,
    val handle: Color,
    val snackbar: Color,
    val onSnackbar: Color,
    val snackbarAction: Color,
    val scrim: Color,
    val barShadow: Color,
    val plusShadow: Color,
) {
    val orange = Color(0xFFE8961A)
    val onOrange = Color(0xFF1A1A1C)
    val delete = Color(0xFFB3261E)
    val heroOver = Color(0xFFFFB3A7)
    val heroOverBar = Color(0xFFF2705F)

    /** Days in a chart that went over the budget. */
    val overBar = if (isDark) heroOverBar else delete

    /** Categories in a chart, in this order. The rest are [quietBar]. */
    val chart = listOf(orange, Color(0xFF4D67B5), Color(0xFF2E9E83), Color(0xFF8A63E6), Color(0xFFD0609E))
}

private val lightPalette = Palette(
    isDark = false,
    background = Color(0xFFF6F6F7), card = Color.White, track = Color(0xFFE9E9EC), line = Color(0xFFE6E6E9),
    fieldLine = Color(0xFFD6D6DB), bar = Color(0xF0FFFFFF), barLine = Color(0xCCFFFFFF), text = Color(0xFF1A1A1C),
    muted = Color(0xFF626267), soft = Color(0xFFFFEED8), onSoft = Color(0xFF744300), quietBar = Color(0xFFD9D9DE),
    income = Color(0xFF1B6B45), error = Color(0xFFB3261E), close = Color(0xFFB3401E), overDay = Color(0xFFF9C6C6),
    deleteTile = Color(0xFFFFDAD6), onDeleteTile = Color(0xFF93000A), iconTile = Color(0xFFF2F2F4),
    hero = Color(0xFF1D1D20), heroMuted = Color(0xFFB8B8BF), heroTrack = Color(0xFF434349),
    switchOff = Color(0xFFC6C6CC), segment = Color.White, handle = Color(0xFFD1D1D6),
    snackbar = Color(0xFF2A2A2D), onSnackbar = Color.White, snackbarAction = Color(0xFFFFC46B),
    scrim = Color(0x7A101012), barShadow = Color(0x1F141418), plusShadow = Color(0x2E141418),
)

private val darkPalette = Palette(
    isDark = true,
    background = Color(0xFF111113), card = Color(0xFF1C1C1F), track = Color(0xFF2D2D31), line = Color(0xFF2B2B2F),
    fieldLine = Color(0xFF3B3B40), bar = Color(0xF0202023), barLine = Color(0xFF343438), text = Color(0xFFEFEFF1),
    muted = Color(0xFFA2A2A9), soft = Color(0xFF3D2C14), onSoft = Color(0xFFF9D49C), quietBar = Color(0xFF4A4A50),
    income = Color(0xFF86D8A8), error = Color(0xFFFFB4AB), close = Color(0xFFFF9B7A), overDay = Color(0xFF7A3636),
    deleteTile = Color(0xFF5C201C), onDeleteTile = Color(0xFFFFB4AB), iconTile = Color(0xFF28282C),
    hero = Color(0xFF242428), heroMuted = Color(0xFFB4B4BB), heroTrack = Color(0xFF434349),
    switchOff = Color(0xFF4A4A50), segment = Color(0xFF3D3D42), handle = Color(0xFF4A4A50),
    snackbar = Color(0xFFF2F2F4), onSnackbar = Color(0xFF1A1A1C), snackbarAction = Color(0xFF8A4B00),
    scrim = Color(0x9E000000), barShadow = Color(0x73000000), plusShadow = Color(0x66000000),
)

val LocalPalette = staticCompositionLocalOf { lightPalette }
val palette: Palette @Composable get() = LocalPalette.current

/** Used for all text and every amount. */
val GoogleSans = FontFamily(
    Font(R.font.google_sans_medium, FontWeight(500)), Font(R.font.google_sans_semibold, FontWeight(600)), Font(R.font.google_sans_bold, FontWeight(700))
)

private fun TextStyle.inGoogleSans() = copy(fontFamily = GoogleSans)

/** Only seen in Material components, such as the date picker. */
private val typography = Typography().run {
    Typography(
        displayLarge.inGoogleSans(), displayMedium.inGoogleSans(), displaySmall.inGoogleSans(),
        headlineLarge.inGoogleSans(), headlineMedium.inGoogleSans(), headlineSmall.inGoogleSans(),
        titleLarge.inGoogleSans(), titleMedium.inGoogleSans(), titleSmall.inGoogleSans(),
        bodyLarge.inGoogleSans(), bodyMedium.inGoogleSans(), bodySmall.inGoogleSans(),
        labelLarge.inGoogleSans(), labelMedium.inGoogleSans(), labelSmall.inGoogleSans(),
    )
}

@Composable
fun RedesignTheme(dark: Boolean, content: @Composable () -> Unit) {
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
        surface = p.background, onSurface = p.text, surfaceVariant = p.track, onSurfaceVariant = p.muted,
        surfaceContainerLowest = p.background, surfaceContainerLow = p.background, surfaceContainer = p.card,
        surfaceContainerHigh = p.background, surfaceContainerHighest = p.track, outline = p.muted,
        outlineVariant = p.line, error = p.error,
    )
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}
