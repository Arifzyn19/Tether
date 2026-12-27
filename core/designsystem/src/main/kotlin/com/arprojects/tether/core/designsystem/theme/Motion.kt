package com.arprojects.tether.core.designsystem.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween

object TetherMotion {
    private val Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** Respons sentuhan. */
    fun <T> fast(): FiniteAnimationSpec<T> = tween(durationMillis = 150, easing = Easing)

    /** Perubahan status. */
    fun <T> standard(): FiniteAnimationSpec<T> = tween(durationMillis = 250, easing = Easing)
}
