package com.reelblock.app

import com.google.common.truth.Truth.assertThat
import kotlin.random.Random
import org.junit.Test

class BlockMessagesTest {
    @Test fun sixLevelsOfTwelveWithAnEmojiAndText() {
        assertThat(BlockMessages.levels).hasSize(6)
        BlockMessages.levels.forEach { level ->
            assertThat(level).hasSize(12)
            level.forEach {
                assertThat(it.emoji).isNotEmpty()
                assertThat(it.text).isNotEmpty()
            }
        }
        assertThat(BlockMessages.all).hasSize(72)
    }

    @Test fun splitsEmojiFromTheSentenceWithoutChangingTheWording() {
        val message = BlockMessage.parse("❤️ There are people behind those profiles.")
        assertThat(message.emoji).isEqualTo("❤️")
        assertThat(message.text).isEqualTo("There are people behind those profiles.")
    }

    @Test fun eachAttemptAdvancesOneLevelAndLevelSixStaysActive() {
        val rotation = MessageRotation(Random(1))
        val messages = List(9) { rotation.next() }
        val levels = messages.map { message -> BlockMessages.levels.indexOfFirst { message in it } }
        assertThat(levels).containsExactly(0, 1, 2, 3, 4, 5, 5, 5, 5).inOrder()
    }

    @Test fun avoidsRepeatingAnyOfTheLastTenMessagesWherePossible() {
        val rotation = MessageRotation(Random(7))
        val picks = List(30) { rotation.next() }
        picks.drop(5).windowed(11).forEach { assertThat(it.toSet()).hasSize(11) }
        picks.zipWithNext().forEach { (a, b) -> assertThat(a).isNotEqualTo(b) }
    }

    @Test fun aLongSilenceStartsANewVisitButAShortPauseDoesNot() {
        val rotation = MessageRotation(Random(3), sessionGapMs = 1_000L)
        rotation.noteInstagramActive(0L)
        repeat(3) { rotation.next() }
        rotation.noteInstagramActive(900L)
        assertThat(BlockMessages.levels[3]).contains(rotation.next())
        rotation.noteInstagramActive(5_000L)
        assertThat(BlockMessages.levels[0]).contains(rotation.next())
    }
}
