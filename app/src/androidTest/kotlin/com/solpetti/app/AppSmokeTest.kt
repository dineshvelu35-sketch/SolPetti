package com.solpetti.app

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToLog
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.FixMethodOrder
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters

/**
 * End-to-end smoke test on a real emulator: onboarding, all bottom-nav tabs, offline Tamil /
 * English / Tanglish search against the bundled database, word detail actions, favourites,
 * practice entry, theme switching, Tamil/English interface switching (with Activity recreation)
 * and the reset confirmation dialog. Strings are resolved from resources so the assertions
 * follow the active interface language.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class AppSmokeTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun s(id: Int) = rule.activity.getString(id)
    private val long = 60_000L

    private fun passOnboardingIfShown() {
        rule.waitUntil(long) {
            rule.onAllNodes(hasText(s(R.string.onboarding_skip))).fetchSemanticsNodes().isNotEmpty() ||
                rule.onAllNodes(hasContentDescription(s(R.string.nav_home))).fetchSemanticsNodes().isNotEmpty()
        }
        if (rule.onAllNodes(hasText(s(R.string.onboarding_skip))).fetchSemanticsNodes().isNotEmpty()) {
            rule.onNodeWithText(s(R.string.onboarding_skip)).performClick()
        }
        rule.waitUntilAtLeastOneExists(hasContentDescription(s(R.string.nav_home)), long)
    }

    private fun tab(id: Int) {
        rule.onNodeWithContentDescription(s(id)).performClick()
        rule.waitForIdle()
    }

    private fun search(q: String) {
        rule.onNodeWithTag("search_field").performTextClearance()
        rule.onNodeWithTag("search_field").performTextInput(q)
    }

    @Test
    fun a_navigationTabsAllOpen() {
        passOnboardingIfShown()
        tab(R.string.nav_dictionary)
        rule.waitUntilAtLeastOneExists(hasTestTag("search_field"), long)
        tab(R.string.nav_practice)
        rule.waitUntilAtLeastOneExists(hasText(s(R.string.practice_flashcards)), long)
        tab(R.string.nav_saved)
        rule.waitUntilAtLeastOneExists(hasText(s(R.string.saved_favourites)), long)
        rule.onNodeWithText(s(R.string.saved_collections)).performClick()
        rule.onNodeWithText(s(R.string.saved_history)).performClick()
        tab(R.string.nav_settings)
        rule.waitUntilAtLeastOneExists(hasText(s(R.string.settings_theme)), long)
        tab(R.string.nav_home)
        rule.waitUntilAtLeastOneExists(hasText(s(R.string.home_word_of_day)), long)
    }

    @Test
    fun b_offlineSearchTamilEnglishTanglishAndDetail() {
        passOnboardingIfShown()
        tab(R.string.nav_dictionary)
        rule.waitUntilAtLeastOneExists(hasTestTag("search_field"), long)

        for (q in listOf("water", "தண்ணீர்", "thanneer", "vanakkam", "madikanini", "nadigar", "laptop")) {
            search(q)
            try {
                rule.waitUntil(long) { rule.onAllNodesWithTag("word_row").fetchSemanticsNodes().isNotEmpty() }
            } catch (e: Throwable) {
                rule.onRoot().printToLog("SOLPETTI_TREE")
                throw AssertionError("No results for '$q'", e)
            }
        }

        search("zzqxqzzq")
        rule.waitUntilAtLeastOneExists(hasText(s(R.string.search_empty_title), substring = true), long)

        // Open a word and exercise the detail actions that need no external app.
        search("water")
        rule.waitUntil(long) { rule.onAllNodesWithTag("word_row").fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithTag("word_row").onFirst().performClick()
        rule.waitUntilAtLeastOneExists(hasContentDescription(s(R.string.word_favourite)), long)
        rule.onNodeWithContentDescription(s(R.string.word_favourite)).performClick()
        rule.onNodeWithContentDescription(s(R.string.word_copy)).performClick()
        rule.onNodeWithContentDescription(s(R.string.word_play_pronunciation)).performClick() // must not crash without a voice
        rule.onNodeWithContentDescription(s(R.string.word_add_to_collection)).performClick()
        rule.waitUntilAtLeastOneExists(hasText(s(R.string.action_ok)), long)
        rule.onNodeWithText(s(R.string.action_ok)).performClick()
        Espresso.pressBack()

        tab(R.string.nav_saved)
        rule.waitUntilAtLeastOneExists(hasText("water"), long)
    }

    @Test
    fun c_practiceModesOpenAndClose() {
        passOnboardingIfShown()
        val modes = listOf(R.string.practice_flashcards, R.string.practice_quiz_ta_en, R.string.practice_quiz_en_ta, R.string.practice_fill_blank, R.string.practice_revise_mistakes)
        for (m in modes) {
            tab(R.string.nav_practice)
            rule.waitUntilAtLeastOneExists(hasText(s(m)), long)
            rule.onNodeWithText(s(m)).performClick()
            rule.waitUntilAtLeastOneExists(hasContentDescription(s(R.string.action_cancel)), long)
            rule.onNodeWithContentDescription(s(R.string.action_cancel)).performClick()
        }
    }

    @Test
    fun d_themesAboutAndResetDialog() {
        passOnboardingIfShown()
        tab(R.string.nav_settings)
        rule.waitUntilAtLeastOneExists(hasText(s(R.string.settings_theme_dark)), long)
        rule.onNodeWithText(s(R.string.settings_theme_dark)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText(s(R.string.settings_theme_light)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText(s(R.string.settings_theme_system)).performClick()

        val list = rule.onNode(hasScrollAction())
        list.performScrollToNode(hasText(s(R.string.settings_reset)))
        rule.onNodeWithText(s(R.string.settings_reset)).performClick()
        rule.waitUntilAtLeastOneExists(hasText(s(R.string.settings_reset_confirm_title)), long)
        rule.onNodeWithText(s(R.string.action_cancel)).performClick()

        list.performScrollToNode(hasText(s(R.string.settings_about)))
        rule.onNodeWithText(s(R.string.settings_about)).performClick()
        rule.waitUntilAtLeastOneExists(hasText(s(R.string.about_dataset_heading)), long)
        rule.onNodeWithContentDescription(s(R.string.action_cancel)).performClick()
    }

    @Test
    fun e_languageSwitchesToTamilAndBack() {
        passOnboardingIfShown()
        tab(R.string.nav_settings)
        rule.waitUntilAtLeastOneExists(hasText("English"), long)
        rule.onNodeWithText("English").performClick()
        rule.waitUntilAtLeastOneExists(hasText("தமிழ்"), long)
        rule.onNodeWithText("தமிழ்").performClick()
        // Activity recreates with Tamil resources; the nav bar must now be in Tamil.
        rule.waitUntilAtLeastOneExists(hasContentDescription("அமைப்புகள்"), long)
        rule.onNodeWithContentDescription("அமைப்புகள்").performClick()
        rule.waitUntilAtLeastOneExists(hasText("தமிழ்"), long)
        rule.onNodeWithText("தமிழ்").performClick()
        rule.waitUntilAtLeastOneExists(hasText("English"), long)
        rule.onAllNodes(hasText("English"))[rule.onAllNodes(hasText("English")).fetchSemanticsNodes().size - 1].performClick()
        rule.waitUntilAtLeastOneExists(hasContentDescription("Settings"), long)
    }

    @Test
    fun f_stateSurvivesActivityRecreation() {
        passOnboardingIfShown()
        rule.activityRule.scenario.recreate()
        // Onboarding must not reappear and the favourite saved in test b must still be listed.
        rule.waitUntilAtLeastOneExists(hasContentDescription(s(R.string.nav_saved)), long)
        tab(R.string.nav_saved)
        rule.waitUntilAtLeastOneExists(hasText("water"), long)
        org.junit.Assert.assertTrue(rule.onAllNodes(hasText(s(R.string.onboarding_skip))).fetchSemanticsNodes().isEmpty())
    }

    // ---- Practice: direction, no repeats, every mode completes ----

    private fun isTamil(t: String) = t.any { it.code in 0x0B80..0x0BFF }

    private fun exists(m: androidx.compose.ui.test.SemanticsMatcher) =
        rule.onAllNodes(m).fetchSemanticsNodes().isNotEmpty()

    private fun promptText(): String = rule.onAllNodes(hasAnyAncestor(hasTestTag("practice_prompt")), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .firstNotNullOf { n -> n.config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text }?.takeIf { it.isNotBlank() } }

    private fun optionTexts(): List<String> = rule.onAllNodes(hasTestTag("quiz_option")).fetchSemanticsNodes()
        .map { n -> n.config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text }.orEmpty() }

    /** Plays one whole session; returns the prompts it showed. [check] validates each question. */
    private fun playSession(check: (prompt: String, options: List<String>) -> Unit = { _, _ -> }): List<String> {
        val prompts = mutableListOf<String>()
        repeat(15) {
            rule.waitUntil(long) {
                exists(hasTestTag("practice_new_set")) || exists(hasTestTag("practice_prompt"))
            }
            if (exists(hasTestTag("practice_new_set"))) return prompts
            val prompt = promptText()
            prompts += prompt
            when {
                exists(hasTestTag("quiz_option")) -> {
                    val options = optionTexts()
                    check(prompt, options)
                    rule.onAllNodesWithTag("quiz_option").onFirst().performClick()
                }
                exists(hasTestTag("fill_input")) -> rule.onNodeWithText(s(R.string.practice_show_answer)).performClick()
                else -> {
                    rule.onNodeWithText(s(R.string.practice_flip_card)).performClick()
                    rule.waitUntilAtLeastOneExists(hasText(s(R.string.practice_knew_it)), long)
                    rule.onNodeWithText(s(R.string.practice_knew_it)).performClick()
                }
            }
            rule.waitUntilAtLeastOneExists(hasTestTag("practice_next"), long)
            rule.onNodeWithTag("practice_next").performClick()
        }
        rule.waitUntilAtLeastOneExists(hasTestTag("practice_new_set"), long)
        return prompts
    }

    private fun openMode(label: Int) {
        tab(R.string.nav_practice)
        rule.waitUntilAtLeastOneExists(hasText(s(label)), long)
        rule.onNodeWithText(s(label)).performClick()
    }

    @Test
    fun g_tamilToEnglishQuizStaysInDirectionAndNextSetIsNew() {
        passOnboardingIfShown()
        openMode(R.string.practice_quiz_ta_en)
        val directionCheck: (String, List<String>) -> Unit = { prompt, options ->
            assertTrue("prompt should be Tamil: $prompt", isTamil(prompt))
            assertEquals(4, options.size)
            assertEquals(4, options.toSet().size)
            options.forEach { assertTrue("option should be English: $it", !isTamil(it)) }
        }
        val first = playSession(directionCheck)
        rule.onNodeWithTag("practice_new_set").performClick()
        val second = playSession(directionCheck)
        assertTrue(first.size >= 4 && second.size >= 4)
        assertEquals(first.size, first.toSet().size)
        assertTrue("next set repeated a word: ${first.intersect(second.toSet())}", first.intersect(second.toSet()).isEmpty())
    }

    @Test
    fun h_englishToTamilQuizStaysInDirection() {
        passOnboardingIfShown()
        openMode(R.string.practice_quiz_en_ta)
        playSession { prompt, options ->
            assertTrue("prompt should be English: $prompt", !isTamil(prompt))
            options.forEach { assertTrue("option should be Tamil: $it", isTamil(it)) }
        }
    }

    @Test
    fun i_fillBlankAndFlashcardsComplete() {
        passOnboardingIfShown()
        openMode(R.string.practice_fill_blank)
        assertTrue(playSession().size >= 4)
        // The results screen has no bottom bar; "Finish practice" goes back to the practice list.
        rule.onNodeWithText(s(R.string.practice_finish)).performClick()
        openMode(R.string.practice_flashcards)
        assertTrue(playSession().size >= 4)
    }

    // ---- Navigation, history, collections ----

    @Test
    fun j_homeButtonWorksFromDictionaryAndHistoryOpensWord() {
        passOnboardingIfShown()
        tab(R.string.nav_dictionary)
        rule.waitUntilAtLeastOneExists(hasTestTag("search_field"), long)
        tab(R.string.nav_home)
        rule.waitUntilAtLeastOneExists(hasText(s(R.string.home_word_of_day)), long)

        tab(R.string.nav_dictionary)
        rule.waitUntilAtLeastOneExists(hasTestTag("search_field"), long)
        rule.onNodeWithTag("search_field").performTextClearance()
        // Test b searched and opened "water", so a recent search exists.
        rule.waitUntilAtLeastOneExists(hasTestTag("history_row"), long)
        rule.onAllNodesWithTag("history_row").onFirst().performClick()
        rule.waitUntilAtLeastOneExists(hasContentDescription(s(R.string.word_favourite)), long)
        Espresso.pressBack()
    }

    @Test
    fun k_collectionWordOpensDetail() {
        passOnboardingIfShown()
        tab(R.string.nav_dictionary)
        rule.waitUntilAtLeastOneExists(hasTestTag("search_field"), long)
        search("tree")
        rule.waitUntil(long) { rule.onAllNodesWithTag("word_row").fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithTag("word_row").onFirst().performClick()
        rule.waitUntilAtLeastOneExists(hasContentDescription(s(R.string.word_add_to_collection)), long)
        rule.onNodeWithContentDescription(s(R.string.word_add_to_collection)).performClick()
        rule.waitUntilAtLeastOneExists(hasSetTextAction(), long)
        rule.onNode(hasSetTextAction()).performTextInput("Study")
        rule.onNodeWithText(s(R.string.saved_new_collection)).performClick()
        rule.onNodeWithText(s(R.string.action_ok)).performClick()
        Espresso.pressBack()

        tab(R.string.nav_saved)
        rule.onNodeWithText(s(R.string.saved_collections)).performClick()
        rule.waitUntilAtLeastOneExists(hasText("Study"), long)
        rule.onNodeWithText("Study").performClick()
        rule.waitUntilAtLeastOneExists(hasTestTag("collection_word"), long)
        rule.onAllNodesWithTag("collection_word").onFirst().performClick()
        rule.waitUntilAtLeastOneExists(hasContentDescription(s(R.string.word_favourite)), long)
        // Share sheet opens and closes without leaving the app.
        rule.onNodeWithContentDescription(s(R.string.word_share)).performClick()
        rule.waitUntilAtLeastOneExists(hasTestTag("share_sheet"), long)
        Espresso.pressBack()
    }

    @Test
    fun l_everydayWordsHaveSimpleMeanings() {
        passOnboardingIfShown()
        tab(R.string.nav_dictionary)
        rule.waitUntilAtLeastOneExists(hasTestTag("search_field"), long)
        // Tanglish spelling of மடிக்கணினி should bring up the word with the meaning "laptop".
        search("madikanini")
        rule.waitUntilAtLeastOneExists(hasText("மடிக்கணினி"), long)
        rule.waitUntilAtLeastOneExists(hasText("laptop", substring = true, ignoreCase = true), long)
        search("nadigar")
        rule.waitUntilAtLeastOneExists(hasText("நடிகர்"), long)
        rule.waitUntilAtLeastOneExists(hasText("actor", substring = true, ignoreCase = true), long)
    }
}
