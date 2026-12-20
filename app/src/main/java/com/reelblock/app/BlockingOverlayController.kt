package com.reelblock.app

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.util.TypedValue
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.widget.TextViewCompat

/**
 * The full-screen "Reeled in." cover drawn the instant a reel is
 * blocked, so the reel is never visible while the service navigates
 * away.
 *
 * Drawn as a TYPE_ACCESSIBILITY_OVERLAY window from the accessibility
 * service itself: it needs no "Display over other apps" permission and
 * sits above Instagram. It is never focusable, so it does not steal
 * focus. The first card is not touchable and goes away on its own after
 * 2 s; [showMessage] swaps it for a message card that stays until it is
 * tapped or Instagram leaves the foreground.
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

    /** True while the message card (not the first cover) is up. */
    @Volatile
    var isCardShowing = false
        private set
    private var cardApplied = false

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
            showCoverLook(v)
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                COVER_FLAGS,
                PixelFormat.OPAQUE,
            ).apply {
                title = "ReelItInCover"
            }
            try {
                wm.addView(v, params)
                view = v
                isShowing = true
                shownAt = now
                // A cover that no message card replaces must never stay up.
                handler.postDelayed(coverTimeout, COVER_TIMEOUT_MS)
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

    /** Swap the block cover for the message card: touchable, tap to dismiss. */
    fun showMessage(message: BlockMessage) {
        handler.post { showMessageNow(message) }
    }

    private fun showMessageNow(message: BlockMessage) {
        val v = view ?: return
        handler.removeCallbacks(coverTimeout)
        v.setBackgroundColor(CARD_BG)
        v.findViewById<View>(R.id.blocking_photo).visibility = View.GONE
        v.findViewById<View>(R.id.blocking_title).visibility = View.GONE
        val group = v.findViewById<View>(R.id.blocking_message)
        v.findViewById<TextView>(R.id.blocking_emoji).text = message.emoji
        v.findViewById<TextView>(R.id.blocking_main).also {
            it.text = message.main
            TextViewCompat.setLineHeight(it, spPx(22f))
        }
        v.findViewById<TextView>(R.id.blocking_support).also {
            it.text = message.support
            TextViewCompat.setLineHeight(it, spPx(19f))
        }
        // The text group is never wider than 80% of the screen.
        group.layoutParams = (group.layoutParams as FrameLayout.LayoutParams).also {
            it.width = (service.resources.displayMetrics.widthPixels * 0.8f).toInt()
        }
        group.visibility = View.VISIBLE
        cardApplied = true
        isCardShowing = true
        v.isClickable = true
        v.setOnClickListener { hideNow() }
        try {
            val wm = service.getSystemService(WindowManager::class.java)
            val lp = v.layoutParams as WindowManager.LayoutParams
            lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            wm?.updateViewLayout(v, lp)
        } catch (t: Throwable) {
            Log.w(TAG, "card touch update failed", t)
        }
    }

    private fun spPx(sp: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, service.resources.displayMetrics).toInt()

    /** Back to the first card: the style from settings, no message. */
    private fun showCoverLook(v: View) {
        if (cardApplied) {
            applyStyle(v)
            cardApplied = false
        }
        v.findViewById<View>(R.id.blocking_message).visibility = View.GONE
        v.findViewById<View>(R.id.blocking_title).visibility = View.VISIBLE
        v.setOnClickListener(null)
        v.isClickable = false
    }

    private val coverTimeout = Runnable { hideNow() }

    /** One cover view, re-added on each block (removed views can be re-added). */
    private fun coverView(): View =
        inflated ?: LayoutInflater.from(service).inflate(R.layout.blocking_overlay, null).also {
            applyStyle(it)
            inflated = it
        }

    private fun hideNow() {
        val v = view ?: return
        handler.removeCallbacks(coverTimeout)
        view = null
        isShowing = false
        isCardShowing = false
        Log.d(TAG, "cover hidden after ${SystemClock.uptimeMillis() - shownAt}ms")
        try {
            service.getSystemService(WindowManager::class.java)?.removeViewImmediate(v)
        } catch (t: Throwable) {
            Log.w(TAG, "cover removeView failed", t)
        }
    }

    private companion object {
        const val TAG = "ReelBlock/Cover"
        const val COVER_TIMEOUT_MS = 2000L
        const val CARD_BG = 0xFF0E0E0E.toInt()
        const val COVER_FLAGS = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
    }
}
