package com.hortencioflix.tv.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Activity
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import com.hortencioflix.tv.R
import com.hortencioflix.tv.data.Prefs

/** Plays the brand reveal after the platform launch window. */
fun Activity.showSplash() {
    if (!allowsBrandMotion()) return
    val root = window.decorView as? ViewGroup ?: return
    if (root.findViewWithTag<View>("hf.cinema.intro") != null) return
    val overlay = FrameLayout(this).apply {
        tag = "hf.cinema.intro"
        isClickable = true
        isFocusable = true
        setBackgroundColor(ContextCompat.getColor(context, R.color.cinema_night))
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
    }
    val halo = View(this).apply {
        background = android.graphics.drawable.GradientDrawable().apply {
            gradientType = android.graphics.drawable.GradientDrawable.RADIAL_GRADIENT
            colors = intArrayOf(0x88583B34.toInt(), 0x301D2A3A, 0x000B1019)
            gradientRadius = dp(160).toFloat()
        }
        alpha = 0f
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    val left = ImageView(this).apply {
        setImageResource(R.drawable.logo_mark_left)
        alpha = 0f
    }
    val right = ImageView(this).apply {
        setImageResource(R.drawable.logo_mark_right)
        alpha = 0f
    }
    val isTv = packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
    val availableHeight = resources.configuration.screenHeightDp
    val markSize = (if (isTv) 142 else 104).coerceAtMost((availableHeight / 3).coerceAtLeast(64))
    val mark = FrameLayout(this).apply {
        clipChildren = false
        addView(left, FrameLayout.LayoutParams(-1, -1))
        addView(right, FrameLayout.LayoutParams(-1, -1))
    }
    val beam = View(this).apply {
        setBackgroundColor(ContextCompat.getColor(context, R.color.cinema_amber))
        alpha = 0f
    }
    val word = ImageView(this).apply {
        setImageResource(R.drawable.logo_wordmark)
        alpha = 0f
    }
    val artwork = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        clipChildren = false
        addView(mark, LinearLayout.LayoutParams(dp(markSize), dp(markSize)))
        addView(beam, LinearLayout.LayoutParams(dp(markSize * 44 / 100), dp(if (isTv) 2 else 1)).apply {
            topMargin = dp(14)
        })
        addView(word, LinearLayout.LayoutParams(dp(markSize * 22 / 10), dp(markSize * 44 / 100)).apply {
            topMargin = dp(7)
        })
    }
    val haloSize = dp((markSize * 3).coerceAtMost(420))
    overlay.addView(halo, FrameLayout.LayoutParams(haloSize, haloSize, Gravity.CENTER))
    overlay.addView(
        artwork,
        FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER)
    )

    val horizontalTravel = dp(13)
    val verticalTravel = dp(8)
    val wordTravel = dp(9)
    val motion = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1_120L
        interpolator = LinearInterpolator()
        addUpdateListener { animation ->
            val progress = animation.animatedFraction
            val leftTravel = 1f - easeOut(progress.interval(0f, .48f))
            val rightTravel = 1f - easeOut(progress.interval(.07f, .52f))
            left.alpha = progress.interval(0f, .30f)
            left.translationX = -horizontalTravel * leftTravel
            left.translationY = verticalTravel * leftTravel
            right.alpha = progress.interval(.07f, .39f)
            right.translationX = horizontalTravel * rightTravel
            right.translationY = -verticalTravel * rightTravel
            val haloProgress = easeOut(progress.interval(.12f, .62f))
            halo.alpha = haloProgress
            halo.scaleX = .84f + .16f * haloProgress
            halo.scaleY = halo.scaleX
            val beamProgress = easeOut(progress.interval(.32f, .64f))
            beam.alpha = beamProgress
            beam.scaleX = beamProgress
            val wordProgress = easeOut(progress.interval(.32f, .66f))
            word.alpha = wordProgress
            word.translationY = wordTravel * (1f - wordProgress)
            overlay.alpha = 1f - progress.interval(.74f, 1f)
        }
        addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                if (overlay.parent === root) root.removeView(overlay)
            }
        })
    }
    val previousFocus = root.findFocus()
    val deadline = Runnable { if (overlay.parent === root) root.removeView(overlay) }
    overlay.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(view: View) = Unit

        override fun onViewDetachedFromWindow(view: View) {
            root.removeCallbacks(deadline)
            motion.removeAllListeners()
            motion.removeAllUpdateListeners()
            motion.cancel()
            if (previousFocus?.isAttachedToWindow == true && !isFinishing && !isDestroyed) {
                previousFocus.requestFocus()
            }
        }
    })
    // A tap dismisses the reveal instead of activating a hidden catalogue item.
    overlay.setOnClickListener { motion.cancel() }
    root.addView(overlay, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    // Never strand the launch window if the animator fails to finish.
    overlay.requestFocus()
    root.postDelayed(deadline, 1500L)
    try {
        motion.start()
    } catch (_: RuntimeException) {
        deadline.run()
    }
}

private fun Activity.allowsBrandMotion(): Boolean {
    if (Prefs.str("introAnim", "1") != "1" || !allowsEditorialMotion()) return false

    // A slower system animation scale must not extend the startup overlay.
    val scale = try {
        Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    } catch (_: SecurityException) {
        return false
    }
    return CinemaMotionPolicy.introAllowed(true, true, scale)
}

private fun Float.interval(start: Float, end: Float): Float = ((this - start) / (end - start)).coerceIn(0f, 1f)

private fun easeOut(progress: Float): Float {
    val rest = 1f - progress
    return 1f - rest * rest * rest
}
