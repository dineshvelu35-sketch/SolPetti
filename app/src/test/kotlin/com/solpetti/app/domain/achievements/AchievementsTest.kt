package com.solpetti.app.domain.achievements

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementsTest {
    @Test fun `first word unlocked after one favorite`() {
        val stats = AchievementStats(favoriteCount = 1)
        assertTrue(Achievements.isUnlocked("first_word", stats))
    }

    @Test fun `collector_10 not unlocked with only five favorites`() {
        val stats = AchievementStats(favoriteCount = 5)
        assertFalse(Achievements.isUnlocked("collector_10", stats))
    }

    @Test fun `evaluateUnlocked returns only achievements that are met`() {
        val stats = AchievementStats(favoriteCount = 10, currentStreak = 3, totalCorrectAnswers = 0)
        val unlocked = Achievements.evaluateUnlocked(stats)
        assertTrue(unlocked.contains("first_word"))
        assertTrue(unlocked.contains("collector_10"))
        assertTrue(unlocked.contains("streak_3"))
        assertFalse(unlocked.contains("streak_7"))
        assertFalse(unlocked.contains("correct_100"))
    }

    @Test fun `unknown id is never unlocked`() {
        assertFalse(Achievements.isUnlocked("does_not_exist", AchievementStats(favoriteCount = 9999)))
    }

    @Test fun `every achievement def has unique id`() {
        val ids = Achievements.ALL.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }
}
