package com.reelblock.app

import kotlin.random.Random

/** A complete, fixed message shown after an attempted Reel interruption. */
data class BlockMessage(val emoji: String, val text: String) {
    companion object {
        fun parse(line: String) = BlockMessage(line.substringBefore(' '), line.substringAfter(' '))
    }
}

/**
 * The six message sets used by the session-based progression.
 * Message wording is intentionally kept verbatim; it is never composed or rewritten.
 */
object BlockMessages {
    val levels: List<List<BlockMessage>> = listOf(
        listOf(
            BlockMessage("😊", "Here for your people? Make this visit count."),
            BlockMessage("👋", "A little connection can go a long way."),
            BlockMessage("💬", "Your friends' updates are worth catching up on."),
            BlockMessage("🙂", "Stay connected to what matters to you."),
            BlockMessage("❤️", "There are people behind those profiles."),
            BlockMessage("🌱", "Use your time for things you genuinely enjoy."),
            BlockMessage("😊", "A meaningful scroll starts with an intention."),
            BlockMessage("🫶", "Check in with your people, not just your feed."),
            BlockMessage("✨", "Make Instagram work for you."),
            BlockMessage("😌", "Enjoy the moments you came here for."),
            BlockMessage("💚", "Your attention is worth spending thoughtfully."),
            BlockMessage("🌻", "Find something meaningful in your visit."),
        ),
        listOf(
            BlockMessage("🧠", "What did you actually come here to see?"),
            BlockMessage("🤔", "Are you choosing what to watch, or just following along?"),
            BlockMessage("😊", "A little intention can change your whole visit."),
            BlockMessage("👀", "Not everything that catches your attention deserves it."),
            BlockMessage("💭", "Is this what you wanted to spend your time on?"),
            BlockMessage("🌿", "You can enjoy Instagram without watching everything."),
            BlockMessage("🧘", "Take a moment. What are you looking for?"),
            BlockMessage("🙂", "Your feed doesn't have to decide where your attention goes."),
            BlockMessage("💡", "Follow your interests, not every recommendation."),
            BlockMessage("🤍", "You don't have to keep scrolling to stay connected."),
            BlockMessage("🧐", "Is this content adding anything to your day?"),
            BlockMessage("🌼", "Choose what deserves a little more of your time."),
        ),
        listOf(
            BlockMessage("🧹", "Is everything in your following list worth keeping?"),
            BlockMessage("🌱", "Your feed reflects what you choose to follow."),
            BlockMessage("👀", "Consider unfollowing accounts that no longer interest you."),
            BlockMessage("🧠", "Follow more of what inspires you. Less of what drains your time."),
            BlockMessage("✨", "A better feed begins with better choices."),
            BlockMessage("🧹", "Maybe it's time for a little feed clean-up."),
            BlockMessage("📵", "Try reducing suggested content and prioritising followed accounts."),
            BlockMessage("🤔", "Are these accounts giving you something worthwhile?"),
            BlockMessage("🌿", "Make room for content that genuinely interests you."),
            BlockMessage("🙂", "You can always unfollow what no longer serves you."),
            BlockMessage("💡", "Your feed should reflect your interests, not just your habits."),
            BlockMessage("🌻", "Keep the people and content you actually care about."),
        ),
        listOf(
            BlockMessage("🌤️", "What else could you do with these next few minutes?"),
            BlockMessage("🤔", "Is there something you've been meaning to do?"),
            BlockMessage("🌱", "A short break from scrolling can be refreshing."),
            BlockMessage("💭", "How are you feeling after spending time here?"),
            BlockMessage("🕊️", "Sometimes, a little pause is all you need."),
            BlockMessage("😊", "There's more to your day than what's on your screen."),
            BlockMessage("🌿", "Maybe your attention belongs somewhere else right now."),
            BlockMessage("💡", "What would make these next few minutes worthwhile?"),
            BlockMessage("🌻", "Give yourself a moment away from the feed."),
            BlockMessage("🧘", "You can always come back when you have something in mind."),
            BlockMessage("🌍", "There's a whole world beyond this screen."),
            BlockMessage("💚", "Your time is yours. Spend it intentionally."),
        ),
        listOf(
            BlockMessage("💚", "Maybe it's a good time to reconnect with the world around you."),
            BlockMessage("🌿", "Someone might appreciate a conversation with you today."),
            BlockMessage("😊", "How about checking in with someone you care about?"),
            BlockMessage("🌤️", "A little fresh air might feel good right now."),
            BlockMessage("🫶", "Your real-life moments deserve your attention too."),
            BlockMessage("🌱", "Maybe take a few minutes for yourself."),
            BlockMessage("💭", "Is there something outside your screen you'd rather be doing?"),
            BlockMessage("☀️", "Step away for a moment. The feed will still be here."),
            BlockMessage("❤️", "Make some room for the people around you."),
            BlockMessage("🌻", "You deserve moments that aren't spent looking at a screen."),
            BlockMessage("🙂", "Perhaps now is a good time for something different."),
            BlockMessage("🕊️", "Give yourself a chance to enjoy the present moment."),
        ),
        listOf(
            BlockMessage("🌱", "You've checked in. Maybe it's time to put the phone down."),
            BlockMessage("💚", "You've spent enough time here for now. Take a little break."),
            BlockMessage("🌤️", "How about giving the rest of your day some attention?"),
            BlockMessage("🫶", "Your time matters. Save some for yourself."),
            BlockMessage("😊", "It's okay to close Instagram and move on with your day."),
            BlockMessage("🌿", "Maybe this is a good moment to step away."),
            BlockMessage("☀️", "Put the phone aside for a while. Enjoy what's around you."),
            BlockMessage("💭", "You don't need another Reel. Take a moment for yourself."),
            BlockMessage("❤️", "There are meaningful things waiting beyond this screen."),
            BlockMessage("🕊️", "Let this be a good place to pause."),
            BlockMessage("🌻", "Give your attention back to yourself."),
            BlockMessage("💚", "You've had your moment here. Go enjoy the rest of your day."),
        ),
    )

    val all: List<BlockMessage> = levels.flatten()
}

/**
 * Picks one fixed message per block. Each attempt advances one level; level 6
 * remains active until Instagram has been inactive for the session gap. A
 * message is not reused within the last ten interruptions where alternatives
 * remain. This state is memory-only.
 */
class MessageRotation(
    private val random: Random = Random.Default,
    private val levels: List<List<BlockMessage>> = BlockMessages.levels,
    private val sessionGapMs: Long = SESSION_GAP_MS,
) {
    private var attempts = 0
    private var lastActiveAt: Long? = null
    private val recent = ArrayDeque<BlockMessage>()

    /** A short trip to another app does not reset the current visit. */
    fun noteInstagramActive(now: Long) {
        val previous = lastActiveAt
        if (attempts > 0 && previous != null && now - previous > sessionGapMs) reset()
        lastActiveAt = now
    }

    fun reset() {
        attempts = 0
        lastActiveAt = null
        recent.clear()
    }

    fun next(): BlockMessage {
        val level = levels[minOf(attempts, levels.size - 1)]
        val last = recent.lastOrNull()
        val pick = level.filter { it !in recent }.randomOrNull(random)
            ?: level.filter { it != last }.randomOrNull(random)
            ?: level.random(random)
        attempts++
        recent.add(pick)
        while (recent.size > HISTORY) recent.removeFirst()
        return pick
    }

    companion object {
        const val HISTORY = 10
        const val SESSION_GAP_MS = 5 * 60_000L
    }
}
