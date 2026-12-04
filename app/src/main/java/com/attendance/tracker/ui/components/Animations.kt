package com.attendance.tracker.ui.components

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.Alignment

object Animations {
    fun <T> defaultTween(
        duration: Int = Defaults.ANIMATION_DURATION,
        easing: Easing = LinearOutSlowInEasing
    ) = tween<T>(durationMillis = duration, easing = easing)

    val fadeIn = fadeIn(animationSpec = defaultTween())
    val fadeOut = fadeOut(animationSpec = defaultTween(Defaults.ANIMATION_DURATION_SHORT))

    /** Critically damped spring for smooth, interruptible UI motion. */
    fun <T> listSpring(dampingRatio: Float = 0.85f): SpringSpec<T> =
        spring(stiffness = 400f, dampingRatio = dampingRatio)

    val expandTopFadeIn = fadeIn + expandVertically(
        animationSpec = defaultTween(easing = FastOutSlowInEasing),
        expandFrom = Alignment.Top
    )
    val shrinkTopFadeOut = fadeOut + shrinkVertically(
        animationSpec = defaultTween(Defaults.ANIMATION_DURATION_SHORT, easing = FastOutSlowInEasing),
        shrinkTowards = Alignment.Top
    )

    val dialogEnter = fadeIn + scaleIn(
        initialScale = 0.95f,
        animationSpec = defaultTween(easing = FastOutSlowInEasing)
    )
    val dialogExit = fadeOut + scaleOut(
        targetScale = 0.95f,
        animationSpec = defaultTween(Defaults.ANIMATION_DURATION_SHORT)
    )

    fun fadeCrossfade(duration: Int = Defaults.ANIMATION_DURATION): AnimatedContentTransitionScope<*>.() -> ContentTransform = {
        fadeIn(tween(duration)) togetherWith fadeOut(tween(duration))
    }
}
