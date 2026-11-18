package com.example.mezany

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File

/**
 * Uses an external camera app and a one-off full-resolution image stored in this
 * application's private cache. No CAMERA / storage permission or cloud upload.
 */
internal object CameraPhotoCapture {
    fun createTempUri(context: Context): Uri {
        val folder = File(context.cacheDir, "mezany-camera")
        check(folder.isDirectory || folder.mkdirs()) { "تعذر تجهيز التصوير" }
        val file = File.createTempFile("mezany-", ".jpg", folder)
        return try {
            FileProvider.getUriForFile(
                context, context.packageName + ".capture", file
            )
        } catch (failure: Exception) {
            file.delete()
            throw failure
        }
    }

    /** Only delete URIs issued by our private FileProvider, never gallery photos. */
    fun deleteTempUri(context: Context, uri: Uri?) {
        if (uri?.scheme != "content" ||
            uri.authority != context.packageName + ".capture") return
        runCatching { context.contentResolver.delete(uri, null, null) }
    }
}

@Composable
internal fun CameraCaptureButton(
    label: String,
    enabled: Boolean = true,
    onCaptured: (Uri) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    // Save the pending URI across camera Activity recreation.
    var pendingUriString by rememberSaveable { mutableStateOf<String?>(null) }
    val camera = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingUriString?.let(Uri::parse)
        pendingUriString = null
        if (success && uri != null) onCaptured(uri)
        else CameraPhotoCapture.deleteTempUri(context, uri)
    }
    OutlinedButton(
        onClick = {
            var candidate: Uri? = null
            try {
                candidate = CameraPhotoCapture.createTempUri(context)
                pendingUriString = candidate.toString()
                camera.launch(candidate)
            } catch (e: Exception) {
                pendingUriString = null
                CameraPhotoCapture.deleteTempUri(context, candidate)
                onError("تعذر فتح الكاميرا: " + (e.localizedMessage ?: "تأكد من وجود تطبيق كاميرا"))
            }
        },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth()
    ) { Text(label) }
}
