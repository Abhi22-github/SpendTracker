package com.roaa.expensetracker.redesign.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

// All movement is here. Android's "Remove animations" turns it off by itself.

private const val SCREEN_MILLIS = 300
private const val PART_MILLIS = 220
private const val CHART_MILLIS = 600
private const val PRESSED_SCALE = 0.97f

/** Starts fast and comes to rest slowly. */
private val Ease = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private fun <T> screen(): FiniteAnimationSpec<T> = tween(SCREEN_MILLIS, easing = Ease)

/** For parts of a screen that move or change. */
fun <T> part(): FiniteAnimationSpec<T> = tween(PART_MILLIS, easing = Ease)

// Screens: the next one slides over this one, and Back slides it off again, following the finger

private typealias Screens = AnimatedContentTransitionScope<*>

fun Screens.openIn(): EnterTransition = slideIntoContainer(SlideDirection.Start, screen())
fun Screens.openOut(): ExitTransition = slideOutOfContainer(SlideDirection.Start, screen()) { it / 4 }
fun Screens.backIn(): EnterTransition = slideIntoContainer(SlideDirection.End, screen()) { it / 4 }
fun Screens.backOut(): ExitTransition = slideOutOfContainer(SlideDirection.End, screen())

// Adding: comes up from below, over the screen that steps back a little

fun riseIn(): EnterTransition = slideInVertically(screen()) { it }
fun sinkOut(): ExitTransition = slideOutVertically(screen()) { it }
fun stepBack(): ExitTransition = scaleOut(screen(), 0.96f) + fadeOut(screen(), 0.6f)
fun stepForward(): EnterTransition = scaleIn(screen(), 0.96f) + fadeIn(screen(), 0.6f)

/** Between pages next to each other, such as tabs. They move a little to the side that was chosen. */
fun Screens.toPage(isForward: Boolean): ContentTransform {
    val side = if (isForward) SlideDirection.Start else SlideDirection.End
    return (slideIntoContainer(side, part()) { it / 10 } + fadeIn(part())) togetherWith fadeOut(tween(PART_MILLIS / 2)) using SizeTransform(clip = false)
}

/** One text or icon takes the place of another. */
fun swap(): ContentTransform = fadeIn(part()) togetherWith fadeOut(part())

/** Goes from 0 to 1 the first time something is on a screen, not again on the way back to it. */
@Composable
fun growth(): () -> Float {
    var isDone by rememberSaveable { mutableStateOf(false) }
    val grown = remember { Animatable(if (isDone) 1f else 0f) }
    LaunchedEffect(Unit) {
        grown.animateTo(1f, tween(CHART_MILLIS, easing = Ease))
        isDone = true
    }
    return { grown.value }
}

/** Gets a little smaller while it is held down. */
@Composable
fun Modifier.sinkWhenPressed(source: InteractionSource): Modifier {
    val isPressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) PRESSED_SCALE else 1f, part(), label = "press")
    return graphicsLayer { scaleX = scale; scaleY = scale }
}
