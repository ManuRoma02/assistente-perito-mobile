package com.example.assistenteperitomobile.ui

import android.animation.ValueAnimator
import android.content.Context
import android.provider.Settings
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.unit.IntSize

object PeritoMotionTokens {
    const val MODAL_ENTER_MS = 250
    const val MODAL_INITIAL_SCALE = 0.97f
    const val PRESS_SCALE = 0.97f
    const val PRESS_DURATION_MS = 150
    const val DIRECTIONAL_SLIDE_MS = 350
    const val ERROR_SHAKE_MS = 360

    val ModalEasing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)
    val DirectionalSlideEasing = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)

    val snappySpring: SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val pressTween: TweenSpec<Float> = tween(
        durationMillis = PRESS_DURATION_MS,
        easing = FastOutSlowInEasing
    )

    val sheetSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.86f,
        stiffness = Spring.StiffnessMediumLow
    )

    val contentSizeSpring: SpringSpec<IntSize> = spring(
        dampingRatio = 0.86f,
        stiffness = Spring.StiffnessMediumLow
    )

    val gentleFade: TweenSpec<Float> = tween(durationMillis = 220)

    fun modalEnter(animationsEnabled: Boolean): EnterTransition =
        if (!animationsEnabled) {
            EnterTransition.None
        } else {
            fadeIn(tween(MODAL_ENTER_MS, easing = ModalEasing)) +
                scaleIn(
                    initialScale = MODAL_INITIAL_SCALE,
                    animationSpec = tween(MODAL_ENTER_MS, easing = ModalEasing)
                )
        }

    fun modalExit(animationsEnabled: Boolean): ExitTransition =
        if (!animationsEnabled) {
            ExitTransition.None
        } else {
            fadeOut(tween(180, easing = ModalEasing)) +
                scaleOut(
                    targetScale = MODAL_INITIAL_SCALE,
                    animationSpec = tween(180, easing = ModalEasing)
                )
        }

    suspend fun triggerErrorShake(
        offsetX: Animatable<Float, AnimationVector1D>,
        animationsEnabled: Boolean = true
    ) {
        if (!animationsEnabled) {
            offsetX.snapTo(0f)
            return
        }
        offsetX.snapTo(0f)
        offsetX.animateTo(
            targetValue = 0f,
            animationSpec = keyframes {
                durationMillis = ERROR_SHAKE_MS
                0f at 0
                (-10f) at 55
                10f at 115
                (-6f) at 175
                6f at 235
                (-3f) at 295
                0f at ERROR_SHAKE_MS
            }
        )
    }

    fun areAnimationsEnabled(context: Context): Boolean {
        val animatorsOn = runCatching { ValueAnimator.areAnimatorsEnabled() }.getOrDefault(true)
        val scale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
        return animatorsOn && scale > 0f
    }
}
