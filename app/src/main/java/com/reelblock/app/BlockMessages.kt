package com.reelblock.app

/** One card of text: an emoji, a main phrase and a supporting phrase. */
data class BlockMessage(val emoji: String, val main: String, val support: String)

/** The messages shown on the card after a block, in rotation. */
object BlockMessages {
    val all: List<BlockMessage> = listOf(
        BlockMessage("🌿", "You came here for people,", "not endless scrolling."),
        BlockMessage("🧠", "An urge isn't an instruction.", "You're in control."),
        BlockMessage("🌻", "Your friends are here.", "The endless scroll can wait."),
        BlockMessage("🚀", "Break the loop.", "You've got better things to do!"),
        BlockMessage("🌱", "Every time you resist,", "you're building a better habit."),
        BlockMessage("💚", "There's nothing you're missing.", "Stay connected, not consumed."),
    )

    /** Any counter value maps to a message; negative values are safe. */
    fun at(index: Int): BlockMessage = all[Math.floorMod(index, all.size)]
}
