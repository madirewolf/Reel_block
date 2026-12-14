package com.reelblock.app

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager

/**
 * The full-screen "Reeled in." cover drawn the instant a reel is
 * blocked, so the reel is never visible while the service navigates
 * away.
 *
 * Drawn as a TYPE_ACCESSIBILITY_OVERLAY window from the accessibility
 * service itself: it needs no "Display over other apps" permission,
 * sits above Instagram, and — being not focusable and not touchable —
 * never steals focus, swallows a BACK, or blocks a tap. Timing lives in
 * [CoverTiming]: up immediately, down as soon as the user has landed
 * off the reel, and never longer than ~1.2 s.
 *
 * All window work runs on [OverlayThread], so the cover draws within a
 * frame even while the main thread is reading Instagram's tree. Calls
 * from the main thread are posted there in order.
 */
class BlockingOverlayController(private val service: AccessibilityService) {

    private val handler = OverlayThread.handler

    // Overlay thread only.
    private var view: View? = null
    private var inflated: View? = null
    private var shownAt = 0L

    /** True while the cover is on screen. Written on the overlay thread. */
    @Volatile
    var isShowing = false
        private set

    /** Inflate the cover ahead of time. The first block after the service
     *  starts took ~120 ms to inflate it; a warm one takes ~10 ms. */
    fun warmUp() {
        handler.post { coverView() }
    }

    /** The block screen's look changed in settings; restyle the cover
     *  now, off the main thread, so the next block shows it at once. */
    fun reloadStyle() {
        handler.post { inflated?.let { applyStyle(it) } }
    }

    private fun applyStyle(v: View) {
        val settings = SettingsStore(service)
        val style = settings.coverStyle
        val photo = if (style == CoverStyle.PHOTO) CoverLook.loadPhoto(service) else null
        CoverLook.apply(
            service, v,
            v.findViewById(R.id.blocking_photo),
            v.findViewById(R.id.blocking_title),
            style, settings.coverColor, photo,
        )
    }

    fun showBlocked() {
        val requestedAt = SystemClock.uptimeMillis()
        handler.post { showNow(requestedAt) }
    }

    /** Kept for callers: the cover now stays until [hide]. */
    fun hideSoon() = Unit

    fun hide() {
        handler.post { hideNow() }
    }

    private fun showNow(requestedAt: Long) {
        val now = SystemClock.uptimeMillis()
        if (view == null) {
            val wm = service.getSystemService(WindowManager::class.java) ?: return
            val v = coverView()
            // Leaving a strip at the top keeps Instagram's window readable.
            val metrics = service.resources.displayMetrics
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                metrics.heightPixels - (48 * metrics.density).toInt(),
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.OPAQUE,
            ).apply {
                gravity = Gravity.BOTTOM
                title = "ReelItInCover"
            }
            v.findViewById<View>(R.id.blocking_back).apply {
                visibility = View.VISIBLE
                setOnClickListener {
                    service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
                }
            }
            try {
                wm.addView(v, params)
                view = v
                isShowing = true
                shownAt = now
                Log.d(TAG, "cover shown ${SystemClock.uptimeMillis() - requestedAt}ms after request")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    v.viewTreeObserver.registerFrameCommitCallback {
                        Log.d(TAG, "cover on screen ${SystemClock.uptimeMillis() - requestedAt}ms after request")
                    }
                }
            } catch (t: Throwable) {
                Log.w(TAG, "cover addView failed", t)
                return
            }
        }
    }

    /** One cover view, re-added on each block (removed views can be re-added). */
    private fun coverView(): View =
        inflated ?: LayoutInflater.from(service).inflate(R.layout.blocking_overlay, null).also {
            applyStyle(it)
            inflated = it
        }

    private fun hideNow() {
        val v = view ?: return
        view = null
        isShowing = false
        Log.d(TAG, "cover hidden after ${SystemClock.uptimeMillis() - shownAt}ms")
        try {
            service.getSystemService(WindowManager::class.java)?.removeViewImmediate(v)
        } catch (t: Throwable) {
            Log.w(TAG, "cover removeView failed", t)
        }
    }

    private companion object {
        const val TAG = "ReelBlock/Cover"
    }
}
