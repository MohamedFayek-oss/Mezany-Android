package com.example.mezany

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Launches the real Compose Activity with Health Connect absent/locked. */
@RunWith(AndroidJUnit4::class)
class AppLaunchSmokeTest {
    @Test fun appLaunchesWithoutConnectedWatch() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertFalse(activity.isFinishing)
                assertEquals("ميزاني",activity.applicationInfo.loadLabel(activity.packageManager).toString())
            }
        }
    }
}
