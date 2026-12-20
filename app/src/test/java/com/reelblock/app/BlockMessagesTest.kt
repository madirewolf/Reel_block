package com.reelblock.app

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class BlockMessagesTest {
    @Test fun hasSixMessagesWithEveryPart() {
        assertThat(BlockMessages.all).hasSize(6)
        BlockMessages.all.forEach {
            assertThat(it.emoji).isNotEmpty()
            assertThat(it.main).isNotEmpty()
            assertThat(it.support).isNotEmpty()
        }
    }

    @Test fun rotatesInOrderAndWraps() {
        assertThat(BlockMessages.at(0)).isEqualTo(BlockMessages.all[0])
        assertThat(BlockMessages.at(5)).isEqualTo(BlockMessages.all[5])
        assertThat(BlockMessages.at(6)).isEqualTo(BlockMessages.all[0])
        assertThat(BlockMessages.at(-1)).isEqualTo(BlockMessages.all[5])
    }
}
