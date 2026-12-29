package com.solpetti.app.data.local.dictionary

/** One sense/definition row from the bundled dictionary. Read-only, never written to by the app. */
data class WordEntry(
    val id: Long,
    val headword: String,
    val lang: String, // "ta" or "en"
    val transliteration: String?,
    val pos: String?,
    val meaningEn: String?,
    val meaningTa: String?,
    val exampleEn: String?,
    val exampleTa: String?,
    val source: String,
    /** 1-2 = everyday words with simple meanings (Wiktionary), higher = older scholarly dictionaries. */
    val rank: Int = 5,
) {
    /** The best single-line meaning to show for a search result row. */
    val primaryMeaning: String?
        get() = meaningEn ?: meaningTa

    val isTamilHeadword: Boolean get() = lang == "ta"
}

data class DictionaryMeta(
    val wordCount: Int,
    val uniqueTamilHeadwords: Int,
    val uniqueEnglishHeadwords: Int,
)
