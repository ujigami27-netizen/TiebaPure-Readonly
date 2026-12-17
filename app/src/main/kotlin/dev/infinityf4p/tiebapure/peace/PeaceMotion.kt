package dev.infinityf4p.tiebapure.peace

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import dev.infinityf4p.tiebapure.core.designsystem.PeaceMotionTokens

/**
 * Unified, restrained Material 3 motion transitions:
 * - Top-level root tabs (Home / Forums / Me) use true M3 FadeThrough:
 *   the exiting screen fades out quickly first, then the entering screen fades in with subtle scale,
 *   avoiding muddy cross-faded overlap frames.
 * - Hierarchical drill-down routes use Material 3 Emphasized Decelerate / Accelerate easing on
 *   Shared-Axis X with clean non-overlapping fade choreography.
 */
object PeaceMotion {
    private val emphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    private val emphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

    private val enterSlideSpec = tween<androidx.compose.ui.unit.IntOffset>(
        durationMillis = PeaceMotionTokens.NAVIGATION_ENTER_MS,
        easing = emphasizedDecelerate,
    )
    private val exitSlideSpec = tween<androidx.compose.ui.unit.IntOffset>(
        durationMillis = PeaceMotionTokens.NAVIGATION_EXIT_MS,
        easing = emphasizedAccelerate,
    )
    private val enterFadeSpec = tween<Float>(
        durationMillis = PeaceMotionTokens.NAVIGATION_ENTER_MS - PeaceMotionTokens.NAVIGATION_FADE_IN_DELAY_MS,
        delayMillis = PeaceMotionTokens.NAVIGATION_FADE_IN_DELAY_MS,
        easing = LinearOutSlowInEasing,
    )
    private val exitFadeSpec = tween<Float>(
        durationMillis = PeaceMotionTokens.NAVIGATION_FADE_OUT_MS,
        easing = FastOutLinearInEasing,
    )
    private val tabFadeOutSpec = tween<Float>(
        durationMillis = PeaceMotionTokens.FADE_THROUGH_EXIT_MS,
        easing = FastOutLinearInEasing,
    )
    private val tabFadeInSpec = tween<Float>(
        durationMillis = PeaceMotionTokens.FADE_THROUGH_ENTER_MS,
        delayMillis = PeaceMotionTokens.FADE_THROUGH_EXIT_MS,
        easing = LinearOutSlowInEasing,
    )
    private val tabScaleInSpec = tween<Float>(
        durationMillis = PeaceMotionTokens.FADE_THROUGH_ENTER_MS,
        delayMillis = PeaceMotionTokens.FADE_THROUGH_EXIT_MS,
        easing = emphasizedDecelerate,
    )

    fun tabEnter(): EnterTransition =
        fadeIn(animationSpec = tabFadeInSpec) +
            scaleIn(initialScale = 0.96f, animationSpec = tabScaleInSpec)

    fun tabExit(): ExitTransition = fadeOut(animationSpec = tabFadeOutSpec)

    fun pushEnter(): EnterTransition =
        slideInHorizontally(animationSpec = enterSlideSpec) { fullWidth -> fullWidth / 10 } +
            fadeIn(animationSpec = enterFadeSpec)

    fun pushExit(): ExitTransition =
        slideOutHorizontally(animationSpec = exitSlideSpec) { fullWidth -> -fullWidth / 20 } +
            fadeOut(animationSpec = exitFadeSpec)

    fun popEnter(): EnterTransition =
        slideInHorizontally(animationSpec = enterSlideSpec) { fullWidth -> -fullWidth / 20 } +
            fadeIn(animationSpec = enterFadeSpec)

    fun popExit(): ExitTransition =
        slideOutHorizontally(animationSpec = exitSlideSpec) { fullWidth -> fullWidth / 10 } +
            fadeOut(animationSpec = exitFadeSpec)
}
