package com.ludopeak.game.ui.animations

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically

/**
 * Centralized, reusable motion presets for LUDO KINGDOM.
 * Keeps transitions snappy, tactile, and consistent across all screens and modals.
 */
object LudoMotion {
    const val SCREEN_FADE_MS = 260
    const val MODAL_ENTER_MS = 220
    const val PULSE_MS = 760

    val buttonPressSpring: FiniteAnimationSpec<Float> = spring(
        dampingRatio = 0.65f,
        stiffness = 480f,
    )

    val cardScaleSpring: FiniteAnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    val screenCrossfadeSpec: FiniteAnimationSpec<Float> = tween(
        durationMillis = SCREEN_FADE_MS,
        easing = FastOutSlowInEasing,
    )

    val pulseRepeatable: InfiniteRepeatableSpec<Float> = infiniteRepeatable(
        animation = tween(durationMillis = PULSE_MS, easing = FastOutSlowInEasing),
        repeatMode = RepeatMode.Reverse,
    )

    val bannerEnter: EnterTransition =
        fadeIn(tween(190)) + slideInVertically(tween(220)) { -it / 2 }

    val bannerExit: ExitTransition =
        fadeOut(tween(160)) + slideOutVertically(tween(180)) { -it / 2 }

    val modalEnter: EnterTransition =
        fadeIn(tween(MODAL_ENTER_MS)) + scaleIn(
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
            initialScale = 0.90f,
        )

    val modalExit: ExitTransition =
        fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.92f)
}
