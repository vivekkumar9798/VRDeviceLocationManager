package com.tecorb.vrdevicelocationmanager.ui.common

import android.animation.Animator
import android.animation.AnimatorSet
import android.animation.ArgbEvaluator
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.animation.AccelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.TextView
import androidx.core.view.isVisible

object UiAnimations {

    private const val REVEAL_DURATION = 420L
    private const val STAGGER_DELAY = 70L

    fun entrance(vararg views: View) {
        views.forEachIndexed { index, view -> reveal(view, index * STAGGER_DELAY, force = true) }
    }

    fun reveal(view: View, delay: Long = 0L, force: Boolean = false) {
        if (view.isVisible && !force) return
        view.alpha = 0f
        view.translationY = view.resources.displayMetrics.density * 32f
        view.isVisible = true
        view.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(delay)
            .setDuration(REVEAL_DURATION)
            .setInterpolator(DecelerateInterpolator(2f))
            .start()
    }

    fun pop(view: View) {
        view.animate().cancel()
        view.scaleX = 0.4f
        view.scaleY = 0.4f
        view.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setStartDelay(0L)
            .setDuration(450L)
            .setInterpolator(OvershootInterpolator(3f))
            .start()
    }

    fun shake(view: View) {
        val distance = view.resources.displayMetrics.density * 10f
        ObjectAnimator.ofFloat(view, View.TRANSLATION_X, 0f, distance, -distance, distance * 0.6f, -distance * 0.6f, 0f)
            .setDuration(450L)
            .start()
    }

    fun changeText(textView: TextView, text: CharSequence) {
        if (textView.text.toString() == text.toString()) return
        textView.animate().cancel()
        textView.translationY = 0f
        textView.animate()
            .alpha(0f)
            .setDuration(110L)
            .setInterpolator(AccelerateInterpolator())
            .withEndAction {
                textView.text = text
                textView.animate()
                    .alpha(1f)
                    .setDuration(180L)
                    .setInterpolator(DecelerateInterpolator())
                    .start()
            }
            .start()
    }

    fun pulse(view: View): Animator {
        val scaleX = ObjectAnimator.ofFloat(view, View.SCALE_X, 0.7f, 1.6f)
        val scaleY = ObjectAnimator.ofFloat(view, View.SCALE_Y, 0.7f, 1.6f)
        val alpha = ObjectAnimator.ofFloat(view, View.ALPHA, 0.45f, 0f)
        listOf(scaleX, scaleY, alpha).forEach {
            it.repeatCount = ValueAnimator.INFINITE
            it.repeatMode = ValueAnimator.RESTART
        }
        return AnimatorSet().apply {
            playTogether(scaleX, scaleY, alpha)
            duration = 1200L
            interpolator = DecelerateInterpolator()
            start()
        }
    }

    fun stopPulse(animator: Animator?, view: View) {
        animator?.cancel()
        view.animate().alpha(0f).setDuration(150L).start()
    }

    fun animateGradient(drawable: GradientDrawable, from: IntArray, to: IntArray): ValueAnimator {
        val evaluator = ArgbEvaluator()
        return ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 450L
            interpolator = DecelerateInterpolator()
            addUpdateListener { animator ->
                val fraction = animator.animatedFraction
                drawable.colors = IntArray(to.size) { index ->
                    evaluator.evaluate(fraction, from[index], to[index]) as Int
                }
            }
            start()
        }
    }
}
