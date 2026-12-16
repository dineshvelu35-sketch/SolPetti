package com.solpetti.app

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import com.solpetti.app.ui.nav.SolPettiNavHost
import com.solpetti.app.ui.theme.SolPettiTheme
import com.solpetti.app.ui.theme.resolveDarkTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.runBlocking
import java.util.Locale

class MainActivity : ComponentActivity() {

    /** Language actually applied to this Activity's resources in attachBaseContext. */
    private var appliedLanguage: String = "en"

    @Volatile private var settingsReady = false

    override fun attachBaseContext(newBase: Context) {
        // Applies the user's chosen interface language (English/Tamil) at the Activity level.
        // A plain Configuration override is used instead of pulling in the AppCompat library,
        // which would add real APK weight just for per-app locale switching on API 26+.
        val language = runCatching {
            runBlocking {
                com.solpetti.app.data.datastore.SettingsDataStore(newBase).settingsFlow.first().interfaceLanguage
            }
        }.getOrDefault("en")
        appliedLanguage = language
        val locale = Locale(language)
        Locale.setDefault(locale)
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as SolPettiApp
        val container = app.container
        val openWordOfDay = intent?.getBooleanExtra(EXTRA_OPEN_WORD_OF_DAY, false) ?: false

        // Keep the splash visible only until we know whether onboarding has been completed,
        // so the very first frame the user sees is never a flash of the wrong screen.
        // Released from a lifecycle coroutine, not from composition: composition-driven release
        // deadlocks under Compose UI tests (test clock never advances while the splash blocks).
        splash.setKeepOnScreenCondition { !settingsReady }
        lifecycleScope.launch {
            runCatching { container.settingsDataStore.settingsFlow.first() }
            settingsReady = true
        }

        setContent {
            val settings by container.settingsDataStore.settingsFlow.collectAsState(initial = null)
            val resolved = settings ?: return@setContent

            // Switching language in Settings must take effect immediately, not only after a restart:
            // resources are bound in attachBaseContext, so recreate once when the stored value differs.
            androidx.compose.runtime.LaunchedEffect(resolved.interfaceLanguage) {
                if (resolved.interfaceLanguage != appliedLanguage) recreate()
            }

            SolPettiTheme(themeMode = resolved.themeMode, fontScale = resolved.fontScale) {
                // The manifest theme (values/themes.xml, values-night/themes.xml) only follows
                // the *system* light/dark setting. When the user overrides the theme inside the
                // app (Settings > Theme), the actually-rendered Compose background can disagree
                // with that system-driven native theme, which would otherwise leave the status
                // bar/navigation bar icons at the wrong contrast (e.g. dark icons on a dark
                // background) - exactly the "incorrect system-bar colours" failure mode to avoid.
                // Re-deriving and re-applying icon contrast here, from the same resolved dark/
                // light state Compose itself is using, keeps the two in sync in every case.
                val isDark = resolveDarkTheme(resolved.themeMode)
                val view = LocalView.current
                SideEffect {
                    val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !isDark
                    controller.isAppearanceLightNavigationBars = !isDark
                }

                SolPettiNavHost(
                    container = container,
                    startAtOnboarding = !resolved.onboardingCompleted,
                    openWordOfDayOnStart = openWordOfDay,
                )
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_WORD_OF_DAY = "open_word_of_day"
    }
}
