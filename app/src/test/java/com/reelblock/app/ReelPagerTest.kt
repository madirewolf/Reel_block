package com.reelblock.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReelPagerTest {
    @Test fun swipeToAnotherPageBlocks() {
        val p = ReelPager()
        assertFalse(p.onScroll(1, 4, 0))
        assertFalse(p.onScroll(1, 4, 2000))
        assertTrue(p.onScroll(1, 5, 3000))
    }
    @Test fun nextViewerStartsFresh() {
        val p = ReelPager()
        p.onScroll(1, 0, 0)
        assertFalse(p.onScroll(2, 7, 3000))
        p.forget()
        assertFalse(p.onScroll(2, 9, 6000))
    }
}
