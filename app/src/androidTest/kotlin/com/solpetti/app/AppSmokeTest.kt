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

        for (q in listOf("water", "தண்ணீர்", "thanneer", "vanakkam")) {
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
        rule.waitUntilAtLeastOneExists(hasText(s(R.string.action_cancel)), long)
        rule.onNodeWithText(s(R.string.action_cancel)).performClick()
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
}
