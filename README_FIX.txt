Mezany - Gradle sync repair (2026-11-16)
Restores known baseline Android Gradle Plugin 8.13.2 / Kotlin 2.2.21 / Gradle wrapper 8.13.

1. Close Gradle Sync. Back up D:\Projects\Mezany\build.gradle.kts and gradle\wrapper\gradle-wrapper.properties.
2. Extract this ZIP into D:\Projects\Mezany (the project ROOT, not into app). Agree to replace only these two configuration files.
3. Android Studio > Sync Project with Gradle Files. Then Run when sync succeeds.

Does not change the app's Health Connect code, database, or installed app.
If the issue persists, inspect project root and app plugin declarations to identify unexpected plugins.
