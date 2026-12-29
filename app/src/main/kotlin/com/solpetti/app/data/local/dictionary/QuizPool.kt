package com.solpetti.app.data.local.dictionary

/** SQL filters for each practice pool (see DictionaryDao.randomFromPool). */
enum class QuizPool(val where: String) {
    /** Tamil headword, short English meaning. */
    TA_EN(
        "lang='ta' AND meaning_en IS NOT NULL AND length(meaning_en) BETWEEN 3 AND 45 " +
            "AND length(headword) BETWEEN 2 AND 14 AND instr(headword,' ')=0 AND instr(headword,'-')=0 " +
            "AND instr(meaning_en,'.')=0 AND instr(meaning_en,'(')=0 AND meaning_en NOT LIKE '% of'",
    ),

    /** English headword, short Tamil meaning. */
    EN_TA(
        "lang='en' AND meaning_ta IS NOT NULL AND length(meaning_ta) BETWEEN 2 AND 40 " +
            "AND length(headword) BETWEEN 3 AND 14 AND headword NOT GLOB '*[^a-z]*' " +
            "AND instr(meaning_ta,'என்பதன்')=0 AND instr(meaning_ta,'வடிவம்')=0 AND instr(meaning_ta,'(')=0",
    ),

    /** Tamil headword that appears in its own Tamil example sentence (fill in the blank). */
    FILL_TA(
        "lang='ta' AND example_ta IS NOT NULL AND meaning_en IS NOT NULL AND length(meaning_en) BETWEEN 3 AND 60 " +
            "AND length(headword) BETWEEN 3 AND 14 AND instr(headword,' ')=0 AND instr(headword,'-')=0 " +
            "AND instr(substr(example_ta, instr(example_ta,'. ')+2), headword) > 0",
    ),

    /** Everyday Tamil words with a short, simple English meaning (Wiktionary). Used first. */
    TA_EN_SIMPLE(
        "lang='ta' AND rank <= 2 AND meaning_en IS NOT NULL AND length(meaning_en) BETWEEN 2 AND 45 " +
            "AND length(headword) BETWEEN 2 AND 14 AND instr(headword,' ')=0",
    ),

    /** Everyday English words with their common Tamil word (Wiktionary translations). */
    EN_TA_SIMPLE(
        "lang='en' AND rank <= 2 AND meaning_ta IS NOT NULL AND length(meaning_ta) BETWEEN 2 AND 40 " +
            "AND length(headword) BETWEEN 3 AND 14 AND headword NOT GLOB '*[^a-z]*'",
    ),

    /** Modern Wiktionary example sentences that contain the word. */
    FILL_TA_SIMPLE(
        "lang='ta' AND rank = 1 AND example_ta IS NOT NULL AND meaning_en IS NOT NULL " +
            "AND length(headword) BETWEEN 2 AND 14 AND instr(headword,' ')=0 AND instr(example_ta, headword) > 0",
    ),
    ;

    /** The everyday-words pool to try before this broader one, if any. */
    val simpler: QuizPool?
        get() = when (this) {
            TA_EN -> TA_EN_SIMPLE
            EN_TA -> EN_TA_SIMPLE
            FILL_TA -> FILL_TA_SIMPLE
            else -> null
        }
}
