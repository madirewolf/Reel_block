package com.reelblock.app

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TabBarEdgeTest {
    @Test fun usesTheBarEdgeItSaw() {
        TabBarEdge.note(2200, 2330)
        assertThat(TabBarEdge.coverHeight(2400, 0, 3f, 1900)).isEqualTo(2200)
    }

    @Test fun ignoresAnOddReadingAndUsesTheSavedEdge() {
        TabBarEdge.note(300, 2400)
        assertThat(TabBarEdge.coverHeight(2400, 0, 3f, 2210)).isEqualTo(2210)
    }

    @Test fun guessesWhenNothingIsKnown() {
        TabBarEdge.note(0, 0)
        assertThat(TabBarEdge.coverHeight(2400, 100, 3f, 0)).isEqualTo(2400 - 100 - 168)
    }
}
