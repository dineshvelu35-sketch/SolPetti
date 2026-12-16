package com.solpetti.app.domain.srs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpacedRepetitionSchedulerTest {
    private fun fresh() = SpacedRepetitionScheduler.initial(1L, "word", "en")

    @Test fun `first correct answer sets interval to one day`() {
        val updated = SpacedRepetitionScheduler.review(fresh(), correct = true, nowEpochDay = 100, nowMillis = 0)
        assertEquals(1, updated.intervalDays)
        assertEquals(1, updated.repetitions)
        assertEquals(101L, updated.dueAtEpochDay)
    }

    @Test fun `second correct answer sets interval to six days`() {
        var state = SpacedRepetitionScheduler.review(fresh(), correct = true, nowEpochDay = 100, nowMillis = 0)
        state = SpacedRepetitionScheduler.review(state, correct = true, nowEpochDay = 101, nowMillis = 0)
        assertEquals(6, state.intervalDays)
        assertEquals(2, state.repetitions)
    }

    @Test fun `incorrect answer resets repetitions and interval`() {
        var state = SpacedRepetitionScheduler.review(fresh(), correct = true, nowEpochDay = 100, nowMillis = 0)
        state = SpacedRepetitionScheduler.review(state, correct = true, nowEpochDay = 101, nowMillis = 0)
        state = SpacedRepetitionScheduler.review(state, correct = false, nowEpochDay = 107, nowMillis = 0)
        assertEquals(0, state.repetitions)
        assertEquals(1, state.intervalDays)
    }

    @Test fun `ease factor never drops below minimum`() {
        var state = fresh()
        repeat(20) {
            state = SpacedRepetitionScheduler.review(state, correct = false, nowEpochDay = it.toLong(), nowMillis = 0)
        }
        assertTrue(state.easeFactor >= 1.3f)
    }

    @Test fun `word is not learned before enough repetitions`() {
        val updated = SpacedRepetitionScheduler.review(fresh(), correct = true, nowEpochDay = 0, nowMillis = 0)
        assertFalse(updated.isLearned)
    }

    @Test fun `tracks correct and incorrect counts`() {
        var state = fresh()
        state = SpacedRepetitionScheduler.review(state, correct = true, nowEpochDay = 0, nowMillis = 0)
        state = SpacedRepetitionScheduler.review(state, correct = false, nowEpochDay = 1, nowMillis = 0)
        assertEquals(1, state.timesCorrect)
        assertEquals(1, state.timesIncorrect)
    }
}
