package com.reelblock.app

/**
 * Remembers the top edge of Instagram's bottom tab bar, read from its
 * accessibility tree. The interruption overlay ends at this edge so the
 * navigation tabs remain tappable.
 */
object TabBarEdge {
    @Volatile var top: Int = 0
        private set
    @Volatile var bottom: Int = 0
        private set

    fun note(top: Int, bottom: Int) {
        this.top = top
        this.bottom = bottom
    }

    /** Use the latest plausible tree reading, a saved reading, or a 56dp fallback. */
    fun coverHeight(screenHeight: Int, navBarHeight: Int, density: Float, saved: Int): Int {
        fun plausible(px: Int) = px > screenHeight * 0.5f && px < screenHeight
        val barHeight = bottom - top
        return when {
            plausible(top) && barHeight in (40 * density).toInt()..(160 * density).toInt() -> top
            plausible(saved) -> saved
            else -> (screenHeight - navBarHeight - (56 * density).toInt()).coerceAtLeast(1)
        }
    }
}
