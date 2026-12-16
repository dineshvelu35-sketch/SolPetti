package com.solpetti.app.domain.srs

/** Plain, persistence-agnostic snapshot of one word's spaced-repetition state. Deliberately not
 * the Room entity itself, so this whole file has zero Android/Room dependency and can be
 * compiled and unit-tested as plain Kotlin/JVM; [com.solpetti.app.data.repository.UserDataRepository]
 * converts to/from [com.solpetti.app.data.local.db.entity.WordProgressEntity] at the persistence
 * boundary. */
data class SrsState(
    val wordId: Long,
    val headword: String,
    val lang: String,
    val easeFactor: Float = 2.5f,
    val intervalDays: Int = 0,
    val repetitions: Int = 0,
    val dueAtEpochDay: Long = 0,
    val lastReviewedAt: Long = 0,
    val timesCorrect: Int = 0,
    val timesIncorrect: Int = 0,
    val isLearned: Boolean = false,
)

/**
 * A simplified SM-2 (SuperMemo 2) spaced-repetition scheduler. Pure, deterministic, unit-testable
 * logic with no Android dependencies: given the existing progress for a word and whether the
 * learner answered correctly just now, it returns the updated progress state.
 */
object SpacedRepetitionScheduler {
    private const val MIN_EASE = 1.3f
    private const val LEARNED_AFTER_REPETITIONS = 5
    private const val LEARNED_AFTER_INTERVAL_DAYS = 21

    fun review(current: SrsState, correct: Boolean, nowEpochDay: Long, nowMillis: Long): SrsState {
        val newEase: Float
        val newRepetitions: Int
        val newInterval: Int

        if (correct) {
            newRepetitions = current.repetitions + 1
            newEase = (current.easeFactor + 0.1f).coerceAtLeast(MIN_EASE)
            newInterval = when (newRepetitions) {
                1 -> 1
                2 -> 6
                else -> Math.round(current.intervalDays.coerceAtLeast(1) * newEase)
            }
        } else {
            newRepetitions = 0
            newEase = (current.easeFactor - 0.2f).coerceAtLeast(MIN_EASE)
            newInterval = 1
        }

        val learned = newRepetitions >= LEARNED_AFTER_REPETITIONS && newInterval >= LEARNED_AFTER_INTERVAL_DAYS

        return current.copy(
            easeFactor = newEase,
            intervalDays = newInterval,
            repetitions = newRepetitions,
            dueAtEpochDay = nowEpochDay + newInterval,
            lastReviewedAt = nowMillis,
            timesCorrect = current.timesCorrect + if (correct) 1 else 0,
            timesIncorrect = current.timesIncorrect + if (correct) 0 else 1,
            isLearned = learned,
        )
    }

    fun initial(wordId: Long, headword: String, lang: String): SrsState =
        SrsState(wordId = wordId, headword = headword, lang = lang)
}
