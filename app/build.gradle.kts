plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// No keystore or password is ever stored in source control.
// Signed release builds are enabled only when the complete secret set is present.
val betaKeystorePath = providers.environmentVariable("MEZANY_BETA_KEYSTORE_FILE").orNull
val betaStorePassword = providers.environmentVariable("MEZANY_BETA_STORE_PASSWORD").orNull
val betaKeyAlias = providers.environmentVariable("MEZANY_BETA_KEY_ALIAS").orNull
val betaKeyPassword = providers.environmentVariable("MEZANY_BETA_KEY_PASSWORD").orNull
val betaSecrets = listOf(betaKeystorePath, betaStorePassword, betaKeyAlias, betaKeyPassword)
val betaSigningEnabled = betaSecrets.all { !it.isNullOrBlank() }
if (betaSecrets.any { !it.isNullOrBlank() } && !betaSigningEnabled) {
    throw org.gradle.api.GradleException("Incomplete Mezany signing configuration: all four environment variables are required")
}

android {
    namespace = "com.example.mezany"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.example.mezany"
        minSdk = 28
        targetSdk = 35
        versionCode = 3
        versionName = "0.1.2-dev"
    }
    signingConfigs {
        if (betaSigningEnabled) {
            create("betaRelease") {
                storeFile = file(betaKeystorePath!!)
                storePassword = betaStorePassword!!
                keyAlias = betaKeyAlias!!
                keyPassword = betaKeyPassword!!
            }
        }
    }
    buildTypes {
        getByName("release") {
            if (betaSigningEnabled) {
                signingConfig = signingConfigs.getByName("betaRelease")
            }
        }
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    // Robolectric runs against API 35 on JDK 17; no emulator needed in CI.
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.jvmArgs(
                "--add-opens=java.base/java.lang=ALL-UNNAMED",
                "--add-opens=java.base/java.util=ALL-UNNAMED",
                "--add-opens=java.base/java.io=ALL-UNNAMED",
                "--add-opens=java.base/java.net=ALL-UNNAMED",
                "--add-opens=java.base/java.security=ALL-UNNAMED",
                "--add-opens=java.base/java.text=ALL-UNNAMED",
                "--add-opens=java.base/jdk.internal.access=ALL-UNNAMED",
                "--add-opens=java.desktop/java.awt.font=ALL-UNNAMED",
                "--add-opens=jdk.compiler/com.sun.tools.javac.api=ALL-UNNAMED"
            )
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.03.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.health.connect:connect-client:1.1.0")
    implementation("androidx.work:work-runtime-ktx:2.10.5")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.15.1")
}
