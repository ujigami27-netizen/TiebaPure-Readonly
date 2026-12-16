package dev.infinityf4p.tiebapure.peace

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import dev.infinityf4p.tiebapure.core.designsystem.PeaceMotionTokens

/**
 * Unified, restrained Material 3 motion transitions:
 * - Top-level root tabs (Home / Forums / Me) use a crisp FadeThrough crossfade (no horizontal slide).
 * - Hierarchical drill-down routes use subtle Shared-Axis X transitions with FastOutSlowInEasing.
 * Avoids bouncy/jelly spring overshoots so navigation feels calm and consistent.
 */
object PeaceMotion {
    private val enterTweenInt = tween<androidx.compose.ui.unit.IntOffset>(
        durationMillis = PeaceMotionTokens.NAVIGATION_ENTER_MS,
        easing = FastOutSlowInEasing,
    )
    private val exitTweenInt = tween<androidx.compose.ui.unit.IntOffset>(
        durationMillis = PeaceMotionTokens.NAVIGATION_EXIT_MS,
        easing = FastOutSlowInEasing,
    )
    private val enterTweenFloat = tween<Float>(
        durationMillis = PeaceMotionTokens.NAVIGATION_ENTER_MS,
        easing = FastOutSlowInEasing,
    )
    private val exitTweenFloat = tween<Float>(
        durationMillis = PeaceMotionTokens.NAVIGATION_EXIT_MS,
        easing = FastOutSlowInEasing,
    )
    private val tabFadeInSpec = tween<Float>(
        durationMillis = PeaceMotionTokens.TAB_CROSSFADE_MS,
        easing = FastOutSlowInEasing,
    )
    private val tabFadeOutSpec = tween<Float>(
        durationMillis = PeaceMotionTokens.TAB_CROSSFADE_MS,
        easing = FastOutSlowInEasing,
    )

    fun tabEnter(): EnterTransition = fadeIn(animationSpec = tabFadeInSpec)

    fun tabExit(): ExitTransition = fadeOut(animationSpec = tabFadeOutSpec)

    fun pushEnter(): EnterTransition =
        slideInHorizontally(animationSpec = enterTweenInt) { fullWidth -> fullWidth / 12 } +
            fadeIn(animationSpec = enterTweenFloat)

    fun pushExit(): ExitTransition =
        slideOutHorizontally(animationSpec = exitTweenInt) { fullWidth -> -fullWidth / 24 } +
            fadeOut(animationSpec = exitTweenFloat)

    fun popEnter(): EnterTransition =
        slideInHorizontally(animationSpec = enterTweenInt) { fullWidth -> -fullWidth / 24 } +
            fadeIn(animationSpec = enterTweenFloat)

    fun popExit(): ExitTransition =
        slideOutHorizontally(animationSpec = exitTweenInt) { fullWidth -> fullWidth / 12 } +
            fadeOut(animationSpec = exitTweenFloat)
}
