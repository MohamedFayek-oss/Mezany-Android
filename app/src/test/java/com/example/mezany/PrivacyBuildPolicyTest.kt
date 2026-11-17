package com.example.mezany

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PrivacyBuildPolicyTest {
    private val manifest = File("src/main/AndroidManifest.xml").readText()

    @Test fun noNetworkPermissionInPrivateOfflineBeta() {
        assertFalse(Regex("""<uses-permission\\s+android:name="android.permission.INTERNET"\s*/>""")
            .containsMatchIn(manifest))
    }
    @Test fun androidAutoBackupIsNotSilentlyEnabled() {
        assertTrue(manifest.contains("android:allowBackup=\"false\""))
        assertTrue(manifest.contains("android:fullBackupContent=\"false\""))
    }
    @Test fun launcherHasRealBrandAssetsAndRtlSupport() {
        assertTrue(manifest.contains("android:icon=\"@mipmap/ic_launcher\""))
        assertTrue(manifest.contains("android:roundIcon=\"@mipmap/ic_launcher_round\""))
        assertTrue(manifest.contains("android:supportsRtl=\"true\""))
    }
    @Test fun healthPermissionsAreReadOnly() {
        assertFalse(manifest.contains("android.permission.health.WRITE_"))
        assertTrue(manifest.contains("android.permission.health.READ_STEPS"))
    }
}
