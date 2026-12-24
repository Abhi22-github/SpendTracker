package com.roaa.expensetracker.composable.glass

import android.os.Build
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

/**
 * A backdrop that glass surfaces may sample, tied to the window ([view]) that draws it.
 * Popups, dialogs and bottom sheets live in other windows and must not sample it.
 */
@Immutable
class GlassBackdrop(val backdrop: Backdrop, val view: View)

/**
 * The backdrop glass surfaces at this point of the tree can safely sample. Above [GlassScene]
 * (app chrome) it is the whole scene; inside it, only the ambient background, because a surface
 * can't sample a layer that contains itself.
 */
val LocalGlassBackdrop = staticCompositionLocalOf<GlassBackdrop?> { null }

object GlassDefaults {
    /** RenderEffect blur needs Android 12; the lens shader additionally needs Android 13. */
    val isBlurSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val Blur = 12.dp

    /** Whether the current theme is dark, judged by its surface color. */
    @Composable
    fun isDark() = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    /** Tint laid over the blurred backdrop. */
    @Composable
    fun tint(): Color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark()) 0.38f else 0.5f)

    /** Tint used when there is nothing to blur, so content behind stays readable. */
    @Composable
    fun fallbackTint(): Color =
        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (isDark()) 0.86f else 0.9f)

    /** Bright edge drawn around glass surfaces. */
    @Composable
    fun rim(): Brush {
        val strong = Color.White.copy(alpha = if (isDark()) 0.22f else 0.7f)
        val weak = Color.White.copy(alpha = if (isDark()) 0.04f else 0.15f)
        return Brush.linearGradient(listOf(strong, weak, strong))
    }

    /** Container color for bottom sheets and dialogs, which are separate windows. */
    @Composable
    fun sheetColor(): Color =
        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = if (isDark()) 0.94f else 0.96f)

    val SheetShape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
}

/**
 * Draws this element as Liquid Glass: the backdrop behind it is blurred, saturated and, when
 * [refraction] is non-zero and the device supports it, bent at the edges like a lens.
 */
@Composable
fun Modifier.liquidGlass(
    shape: Shape,
    tint: Color = GlassDefaults.tint(),
    blur: Dp = GlassDefaults.Blur,
    refraction: Dp = 0.dp,
    glass: GlassBackdrop? = LocalGlassBackdrop.current,
): Modifier {
    val view = LocalView.current
    val backdrop = glass?.takeIf { it.view === view && GlassDefaults.isBlurSupported }?.backdrop
    if (backdrop == null) {
        val rim = GlassDefaults.rim()
        return this
            .shadow(8.dp, shape, ambientColor = Color.Black.copy(0.2f), spotColor = Color.Black.copy(0.2f))
            .background(GlassDefaults.fallbackTint(), shape)
            .border(0.75.dp, rim, shape)
            .clip(shape)
    }
    return this
        .drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = {
                vibrancy()
                blur(blur.toPx())
                if (refraction > 0.dp) {
                    val height = minOf(refraction.toPx(), size.minDimension / 2f)
                    lens(refractionHeight = height, refractionAmount = height * 2f)
                }
            },
            onDrawSurface = { drawRect(tint) },
        )
        .clip(shape)
}

/** A rounded glass container. */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    tint: Color = GlassDefaults.tint(),
    refraction: Dp = 0.dp,
    glass: GlassBackdrop? = LocalGlassBackdrop.current,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .liquidGlass(shape, tint = tint, refraction = refraction, glass = glass)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        content = content,
    )
}

/**
 * Hosts screen content over the ambient background and records both into [sceneBackdrop], which
 * chrome drawn above the scene (top bar, drawer) samples.
 */
@Composable
fun GlassScene(
    sceneBackdrop: LayerBackdrop,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val ambientBackdrop = rememberLayerBackdrop()
    val view = LocalView.current
    val glass = remember(ambientBackdrop, view) { GlassBackdrop(ambientBackdrop, view) }
    Box(modifier.fillMaxSize().layerBackdrop(sceneBackdrop)) {
        AmbientBackground(Modifier.fillMaxSize().layerBackdrop(ambientBackdrop))
        CompositionLocalProvider(LocalGlassBackdrop provides glass, content = content)
    }
}

/** Wraps [backdrop] for use as [LocalGlassBackdrop] by chrome drawn above it. */
@Composable
fun rememberGlassBackdrop(backdrop: Backdrop): GlassBackdrop {
    val view = LocalView.current
    return remember(backdrop, view) { GlassBackdrop(backdrop, view) }
}

/**
 * Glass for a surface floating over [layer] inside a [GlassScene], e.g. a FAB over a list: it
 * samples the ambient background and [layer] together.
 */
@Composable
fun rememberGlassOver(layer: LayerBackdrop): GlassBackdrop? {
    val base = LocalGlassBackdrop.current ?: return null
    val combined = rememberCombinedBackdrop(base.backdrop, layer)
    return remember(combined, base.view) { GlassBackdrop(combined, base.view) }
}

/** Soft color fields from the theme for the glass to pick up. */
@Composable
fun AmbientBackground(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val alpha = if (GlassDefaults.isDark()) 0.32f else 0.42f
    val primary = colors.primary.copy(alpha = alpha)
    val tertiary = colors.tertiary.copy(alpha = alpha * 0.8f)
    val secondary = colors.secondaryContainer.copy(alpha = alpha * 1.2f)
    val background = colors.background
    Box(
        modifier.drawBehind {
            drawRect(background)
            /** Draws one soft circle of [color]. */
            fun blob(color: Color, center: Offset, radius: Float) = drawRect(
                Brush.radialGradient(listOf(color, Color.Transparent), center, radius)
            )
            val r = size.maxDimension
            blob(primary, Offset(size.width * 0.05f, size.height * 0.08f), r * 0.55f)
            blob(tertiary, Offset(size.width * 1.0f, size.height * 0.45f), r * 0.5f)
            blob(secondary, Offset(size.width * 0.15f, size.height * 0.95f), r * 0.55f)
        }
    )
}
