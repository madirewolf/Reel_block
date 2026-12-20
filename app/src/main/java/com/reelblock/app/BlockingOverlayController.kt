package com.reelblock.app

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.TextView

/**
 * A single, tappable interruption screen. Its height stops above Instagram's
 * bottom navigation bar, and it dismisses on tap or after ten seconds.
 */
class BlockingOverlayController(private val service: AccessibilityService) {

    private val handler = OverlayThread.handler
    private var view: View? = null
    private var inflated: View? = null

    @Volatile
    var isShowing = false
        private set

    fun warmUp() {
        handler.post { coverView() }
    }

    fun reloadStyle() {
        handler.post { inflated?.let { applyStyle(it) } }
    }

    private fun applyStyle(v: View) {
        val settings = SettingsStore(service)
        val photo = if (settings.coverStyle == CoverStyle.PHOTO) CoverLook.loadPhoto(service) else null
        CoverLook.apply(
            service,
            v,
            v.findViewById(R.id.blocking_photo),
            v.findViewById(R.id.blocking_main),
            settings.coverStyle,
            settings.coverColor,
            photo,
        )
    }

    /** Show the exact selected message in a window [heightPx] tall. */
    fun showBlocked(message: BlockMessage, heightPx: Int) {
        handler.post { showNow(message, heightPx) }
    }

    /** Kept for existing callers; dismissal is handled by tap, timeout or tab navigation. */
    fun hideSoon() = Unit

    fun hide() {
        handler.post { hideNow() }
    }

    private fun showNow(message: BlockMessage, heightPx: Int) {
        val v = coverView()
        v.findViewById<TextView>(R.id.blocking_emoji).text = message.emoji
        v.findViewById<TextView>(R.id.blocking_main).text = message.text
        handler.removeCallbacks(timeout)
        handler.postDelayed(timeout, TIMEOUT_MS)

        val wm = service.getSystemService(WindowManager::class.java) ?: return
        view?.let { existing ->
            try {
                val lp = existing.layoutParams as WindowManager.LayoutParams
                if (lp.height != heightPx) {
                    lp.height = heightPx
                    wm.updateViewLayout(existing, lp)
                }
            } catch (t: Throwable) {
                Log.w(TAG, "block screen resize failed", t)
            }
            return
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            heightPx,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            FLAGS,
            PixelFormat.OPAQUE,
        ).apply {
            gravity = Gravity.TOP
            title = "BetterFeedBlock"
        }
        try {
            wm.addView(v, params)
            view = v
            isShowing = true
        } catch (t: Throwable) {
            Log.w(TAG, "block screen addView failed", t)
            handler.removeCallbacks(timeout)
        }
    }

    private val timeout = Runnable { hideNow() }

    private fun coverView(): View = inflated ?: LayoutInflater.from(service)
        .inflate(R.layout.blocking_overlay, null).also { v ->
            v.findViewById<TextView>(R.id.blocking_main).maxWidth =
                (service.resources.displayMetrics.widthPixels * 0.8f).toInt()
            v.isClickable = true
            v.setOnClickListener { hideNow() }
            applyStyle(v)
            inflated = v
        }

    private fun hideNow() {
        handler.removeCallbacks(timeout)
        val v = view ?: return
        view = null
        isShowing = false
        try {
            service.getSystemService(WindowManager::class.java)?.removeViewImmediate(v)
        } catch (t: Throwable) {
            Log.w(TAG, "block screen removeView failed", t)
        }
    }

    private companion object {
        const val TAG = "BetterFeed/Cover"
        const val TIMEOUT_MS = 10_000L
        const val FLAGS = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
    }
}
