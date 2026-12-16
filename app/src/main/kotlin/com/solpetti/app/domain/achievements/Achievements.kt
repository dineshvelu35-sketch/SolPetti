package com.solpetti.app.domain.achievements

data class AchievementDef(
    val id: String,
    val titleEn: String,
    val titleTa: String,
    val descriptionEn: String,
    val descriptionTa: String,
    val target: Int,
)

/** Snapshot of the counters an achievement might be evaluated against. */
data class AchievementStats(
    val favoriteCount: Int = 0,
    val currentStreak: Int = 0,
    val totalCorrectAnswers: Int = 0,
    val uniqueWordsPracticed: Int = 0,
    val wordsLearned: Int = 0,
    val quizzesTaken: Int = 0,
)

object Achievements {
    val ALL = listOf(
        AchievementDef("first_word", "First Word", "முதல் சொல்", "Favourite your first word", "உங்கள் முதல் சொல்லை விருப்பமாக்கவும்", 1),
        AchievementDef("collector_10", "Collector", "சேகரிப்பாளர்", "Favourite 10 words", "10 சொற்களை விருப்பமாக்கவும்", 10),
        AchievementDef("collector_50", "Word Hoarder", "சொல் சேமிப்பாளர்", "Favourite 50 words", "50 சொற்களை விருப்பமாக்கவும்", 50),
        AchievementDef("streak_3", "Getting Started", "தொடக்கம்", "Practice 3 days in a row", "தொடர்ந்து 3 நாட்கள் பயிலவும்", 3),
        AchievementDef("streak_7", "Week Streak", "வார தொடர்ச்சி", "Practice 7 days in a row", "தொடர்ந்து 7 நாட்கள் பயிலவும்", 7),
        AchievementDef("streak_30", "Dedicated Learner", "அர்ப்பணிப்புள்ள கற்பவர்", "Practice 30 days in a row", "தொடர்ந்து 30 நாட்கள் பயிலவும்", 30),
        AchievementDef("correct_100", "Quiz Novice", "வினாடி வினா புதியவர்", "Answer 100 practice questions correctly", "100 பயிற்சி வினாக்களுக்கு சரியாக பதிலளிக்கவும்", 100),
        AchievementDef("correct_500", "Quiz Master", "வினாடி வினா வல்லுநர்", "Answer 500 practice questions correctly", "500 பயிற்சி வினாக்களுக்கு சரியாக பதிலளிக்கவும்", 500),
        AchievementDef("learned_25", "Vocabulary Builder", "சொல்வளம் கட்டுபவர்", "Fully learn 25 words", "25 சொற்களை முழுமையாகக் கற்கவும்", 25),
        AchievementDef("learned_100", "Polyglot in the Making", "பல்மொழி ஆர்வலர்", "Fully learn 100 words", "100 சொற்களை முழுமையாகக் கற்கவும்", 100),
        AchievementDef("quizzes_20", "Consistent Practicer", "நிலையான பயிற்சியாளர்", "Complete 20 practice sessions", "20 பயிற்சி அமர்வுகளை முடிக்கவும்", 20),
    )

    private val byId = ALL.associateBy { it.id }

    fun progressFor(id: String, stats: AchievementStats): Int = when (id) {
        "first_word", "collector_10", "collector_50" -> stats.favoriteCount
        "streak_3", "streak_7", "streak_30" -> stats.currentStreak
        "correct_100", "correct_500" -> stats.totalCorrectAnswers
        "learned_25", "learned_100" -> stats.wordsLearned
        "quizzes_20" -> stats.quizzesTaken
        else -> 0
    }

    fun isUnlocked(id: String, stats: AchievementStats): Boolean {
        val def = byId[id] ?: return false
        return progressFor(id, stats) >= def.target
    }

    /** Returns the ids that should now be marked unlocked given the latest [stats]. */
    fun evaluateUnlocked(stats: AchievementStats): List<String> =
        ALL.filter { isUnlocked(it.id, stats) }.map { it.id }
}
