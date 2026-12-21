package com.solpetti.app.ui.nav

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.solpetti.app.R
import com.solpetti.app.di.AppContainer
import com.solpetti.app.domain.practice.PracticeMode
import com.solpetti.app.ui.components.DoodleBackground
import com.solpetti.app.ui.components.SolPettiBottomNavBar
import com.solpetti.app.ui.components.SolPettiDestination
import com.solpetti.app.ui.screens.about.AboutScreen
import com.solpetti.app.ui.screens.dictionary.DictionaryScreen
import com.solpetti.app.ui.screens.home.HomeScreen
import com.solpetti.app.ui.screens.onboarding.OnboardingScreen
import com.solpetti.app.ui.screens.practice.PracticeHubScreen
import com.solpetti.app.ui.screens.practice.PracticeResultScreen
import com.solpetti.app.ui.screens.practice.PracticeSessionScreen
import com.solpetti.app.ui.screens.saved.SavedScreen
import com.solpetti.app.ui.screens.settings.SettingsScreen
import com.solpetti.app.ui.screens.worddetail.WordDetailScreen

private object Routes {
    const val ONBOARDING = "onboarding"
    const val HOME = "home"
    const val DICTIONARY = "dictionary"
    const val PRACTICE_HUB = "practice_hub"
    const val SAVED = "saved"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val WORD_DETAIL = "word/{wordId}"
    const val PRACTICE_SESSION = "practice_session/{mode}"
    const val PRACTICE_RESULT = "practice_result/{mode}/{correct}/{total}"

    fun wordDetail(id: Long) = "word/$id"
    fun practiceSession(mode: PracticeMode) = "practice_session/${mode.name}"
    fun practiceResult(mode: PracticeMode, correct: Int, total: Int) = "practice_result/${mode.name}/$correct/$total"
}

private val bottomNavRoutes = setOf(Routes.HOME, Routes.DICTIONARY, Routes.PRACTICE_HUB, Routes.SAVED, Routes.SETTINGS)

@Composable
fun SolPettiNavHost(container: AppContainer, startAtOnboarding: Boolean, openWordOfDayOnStart: Boolean) {
    val navController = rememberNavController()
    // Fixed for this Activity instance: when onboarding completes, the persisted flag flips and
    // a changing startDestination would rebuild the graph and yank the user back to Home.
    val startRoute = androidx.compose.runtime.remember { if (startAtOnboarding) Routes.ONBOARDING else Routes.HOME }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    androidx.compose.runtime.LaunchedEffect(openWordOfDayOnStart, startAtOnboarding) {
        if (openWordOfDayOnStart && !startAtOnboarding) {
            val word = runCatching { container.dictionaryRepository.getWordOfTheDay() }.getOrNull()
            word?.let { navController.navigate(Routes.wordDetail(it.id)) }
        }
    }

    val navLabels = mapOf(
        SolPettiDestination.HOME to stringResource(R.string.nav_home),
        SolPettiDestination.DICTIONARY to stringResource(R.string.nav_dictionary),
        SolPettiDestination.PRACTICE to stringResource(R.string.nav_practice),
        SolPettiDestination.SAVED to stringResource(R.string.nav_saved),
        SolPettiDestination.SETTINGS to stringResource(R.string.nav_settings),
    )

    /**
     * Switches bottom-nav tabs. Home is always the root of the back stack (onboarding pops
     * itself), so tabs pop back to Home instead of the graph's start destination, which on a
     * first run is the already-removed onboarding screen. That mismatch broke the Home button.
     */
    fun openTab(route: String) {
        if (route == Routes.HOME) {
            if (!navController.popBackStack(Routes.HOME, inclusive = false)) {
                navController.navigate(Routes.HOME) { launchSingleTop = true }
            }
            return
        }
        navController.navigate(route) {
            popUpTo(Routes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(Modifier.fillMaxSize()) {
    DoodleBackground()
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        bottomBar = {
            if (currentRoute in bottomNavRoutes) {
                val current = when (currentRoute) {
                    Routes.DICTIONARY -> SolPettiDestination.DICTIONARY
                    Routes.PRACTICE_HUB -> SolPettiDestination.PRACTICE
                    Routes.SAVED -> SolPettiDestination.SAVED
                    Routes.SETTINGS -> SolPettiDestination.SETTINGS
                    else -> SolPettiDestination.HOME
                }
                SolPettiBottomNavBar(
                    current = current,
                    labels = navLabels,
                    onSelect = { destination ->
                        val route = when (destination) {
                            SolPettiDestination.HOME -> Routes.HOME
                            SolPettiDestination.DICTIONARY -> Routes.DICTIONARY
                            SolPettiDestination.PRACTICE -> Routes.PRACTICE_HUB
                            SolPettiDestination.SAVED -> Routes.SAVED
                            SolPettiDestination.SETTINGS -> Routes.SETTINGS
                        }
                        openTab(route)
                    },
                )
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = startRoute,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable(Routes.ONBOARDING) {
                OnboardingScreen(container) {
                    navController.navigate(Routes.HOME) { popUpTo(Routes.ONBOARDING) { inclusive = true } }
                }
            }
            composable(Routes.HOME) {
                HomeScreen(
                    container = container,
                    onOpenWord = { id -> navController.navigate(Routes.wordDetail(id)) },
                    onStartPractice = { openTab(Routes.PRACTICE_HUB) },
                    onOpenDictionary = { openTab(Routes.DICTIONARY) },
                )
            }
            composable(Routes.DICTIONARY) {
                DictionaryScreen(container) { id -> navController.navigate(Routes.wordDetail(id)) }
            }
            composable(Routes.PRACTICE_HUB) {
                PracticeHubScreen { mode -> navController.navigate(Routes.practiceSession(mode)) }
            }
            composable(Routes.SAVED) {
                SavedScreen(container) { id -> navController.navigate(Routes.wordDetail(id)) }
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(container) { navController.navigate(Routes.ABOUT) }
            }
            composable(Routes.ABOUT) {
                AboutScreen(container) { navController.popBackStack() }
            }
            composable(
                Routes.WORD_DETAIL,
                arguments = listOf(navArgument("wordId") { type = androidx.navigation.NavType.LongType }),
            ) { entry ->
                val wordId = entry.arguments?.getLong("wordId") ?: return@composable
                WordDetailScreen(container, wordId) { navController.popBackStack() }
            }
            composable(
                Routes.PRACTICE_SESSION,
                arguments = listOf(navArgument("mode") { type = androidx.navigation.NavType.StringType }),
            ) { entry ->
                val modeName = entry.arguments?.getString("mode") ?: PracticeMode.FLASHCARDS.name
                val mode = runCatching { PracticeMode.valueOf(modeName) }.getOrDefault(PracticeMode.FLASHCARDS)
                PracticeSessionScreen(
                    container = container,
                    mode = mode,
                    onClose = { navController.popBackStack(Routes.PRACTICE_HUB, inclusive = false) },
                    onComplete = { correct, total ->
                        navController.navigate(Routes.practiceResult(mode, correct, total)) {
                            popUpTo(Routes.PRACTICE_HUB) { inclusive = false }
                        }
                    },
                )
            }
            composable(
                Routes.PRACTICE_RESULT,
                arguments = listOf(
                    navArgument("mode") { type = androidx.navigation.NavType.StringType },
                    navArgument("correct") { type = androidx.navigation.NavType.IntType },
                    navArgument("total") { type = androidx.navigation.NavType.IntType },
                ),
            ) { entry ->
                val correct = entry.arguments?.getInt("correct") ?: 0
                val total = entry.arguments?.getInt("total") ?: 0
                val resultMode = runCatching { PracticeMode.valueOf(entry.arguments?.getString("mode").orEmpty()) }
                    .getOrDefault(PracticeMode.FLASHCARDS)
                PracticeResultScreen(
                    container = container,
                    correct = correct,
                    total = total,
                    onFinish = { navController.popBackStack(Routes.PRACTICE_HUB, inclusive = false) },
                    onOpenReminderSettings = { openTab(Routes.SETTINGS) },
                    onNewSet = {
                        navController.navigate(Routes.practiceSession(resultMode)) {
                            popUpTo(Routes.PRACTICE_HUB) { inclusive = false }
                        }
                    },
                )
            }
        }
    }
    }
}
