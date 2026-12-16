package com.solpetti.app

import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The most basic possible instrumented check: the app launches on a real device/emulator and
 * reaches the RESUMED state without crashing, with the bundled (gzip-compressed) dictionary
 * asset actually present to decompress - exercising the exact startup path a user hits, which
 * none of the JVM-only unit tests can cover.
 */
@RunWith(AndroidJUnit4::class)
class MainActivityLaunchTest {
    @Test
    fun launchesAndReachesResumedState() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            assertEquals(Lifecycle.State.RESUMED, scenario.state)
        }
    }
}
