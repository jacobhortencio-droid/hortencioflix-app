package com.hortencioflix.tv.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Activity
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import com.hortencioflix.tv.R

/** Plays the brand reveal after the platform launch window. */
fun Activity.showSplash() {
    if (!allowsBrandMotion()) return
    val root = window.decorView as? ViewGroup ?: return
    val overlay = FrameLayout(this).apply {
        setBackgroundColor(ContextCompat.getColor(context, R.color.hf_brand_ink))
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
    }
    val mark = ImageView(this).apply {
        setImageResource(R.drawable.logo_mark)
        alpha = 0f
    }
    val beam = View(this).apply {
        setBackgroundColor(ContextCompat.getColor(context, R.color.hf_brand_amber))
        alpha = 0f
    }
    val word = ImageView(this).apply {
        setImageResource(R.drawable.logo_wordmark)
        alpha = 0f
    }
    val artwork = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        addView(mark, LinearLayout.LayoutParams(dp(96), dp(96)))
        addView(beam, LinearLayout.LayoutParams(dp(43), dp(1)).apply {
            topMargin = dp(14)
        })
        addView(word, LinearLayout.LayoutParams(dp(212), dp(42)).apply {
            topMargin = dp(7)
        })
    }
    overlay.addView(
        artwork,
        FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER)
    )

    val motion = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1_120L
        addUpdateListener { animation ->
            val progress = animation.animatedFraction
            val aperture = progress.interval(0f, .46f)
            mark.alpha = aperture
            val scale = .92f + aperture * .08f
            mark.scaleX = scale
            mark.scaleY = scale
            val beamProgress = progress.interval(.14f, .46f)
            beam.alpha = beamProgress
            beam.scaleX = beamProgress
            word.alpha = progress.interval(.25f, .61f)
            overlay.alpha = 1f - progress.interval(.71f, 1f)
        }
        addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                if (overlay.parent === root) root.removeView(overlay)
            }
        })
    }
    overlay.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(view: View) = Unit

        override fun onViewDetachedFromWindow(view: View) {
            motion.removeAllListeners()
            motion.cancel()
        }
    })
    root.addView(overlay, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    motion.start()
}

private fun Activity.allowsBrandMotion(): Boolean {
    if (ContextCompat.getSystemService(this, AccessibilityManager::class.java)?.isTouchExplorationEnabled == true) return false
    if (ContextCompat.getSystemService(this, PowerManager::class.java)?.isPowerSaveMode == true) return false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !ValueAnimator.areAnimatorsEnabled()) return false

    // Shorten startup only through the normal motion setting. A user-selected
    // slower animation scale must not keep the startup overlay on screen longer.
    val scale = try {
        Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    } catch (_: SecurityException) {
        return false
    }
    return scale in .01f..1f
}

private fun Float.interval(start: Float, end: Float): Float = ((this - start) / (end - start)).coerceIn(0f, 1f)
