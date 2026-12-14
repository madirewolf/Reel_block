package com.reelblock.app

/** The one swipe rule: the Reel list moved to another page. */
internal class ReelPager(private val settleMs: Long = 500L) {
    private var key: Int? = null
    private var index = 0
    private var since = 0L
    val isTracking: Boolean get() = key != null

    fun onScroll(pager: Int, page: Int, now: Long): Boolean {
        if (page < 0) return false
        if (pager != key || now - since < settleMs) {
            if (pager != key) since = now
            key = pager
            index = page
            return false
        }
        return page != index
    }

    fun forget() { key = null }
}
