package cz.ap7mt.eatit.ui.scanner

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

/** The current [access] and what the button under the explanation does. */
class CameraPermission(val access: CameraAccess, val onAllow: () -> Unit)

/**
 * Asks for the camera when the scanner opens and keeps [CameraPermission.access] up to date,
 * also after the user comes back from the app settings.
 */
@Composable
fun rememberCameraPermission(hasCamera: Boolean): CameraPermission {
    val activity = checkNotNull(LocalActivity.current) { "The scanner needs an activity" }

    var isGranted by remember { mutableStateOf(activity.isCameraGranted()) }
    var shouldExplain by remember { mutableStateOf(activity.shouldExplainCamera()) }
    // Two flags, because the screen can rotate while the system dialog is still open:
    // the question must not be asked twice, and it is not answered yet.
    var wasAsked by rememberSaveable { mutableStateOf(false) }
    var wasAnswered by rememberSaveable { mutableStateOf(false) }

    fun refresh() {
        isGranted = activity.isCameraGranted()
        shouldExplain = activity.shouldExplainCamera()
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        wasAnswered = true
        refresh()
    }
    LifecycleResumeEffect(activity) {
        refresh()
        onPauseOrDispose { }
    }

    val access = cameraAccess(hasCamera, isGranted, shouldExplain, wasAnswered)
    LaunchedEffect(access) {
        if (access == CameraAccess.NOT_ASKED && !wasAsked) {
            wasAsked = true
            launcher.launch(Manifest.permission.CAMERA)
        }
    }
    return CameraPermission(
        access = access,
        onAllow = {
            if (access == CameraAccess.BLOCKED) activity.openAppSettings()
            else launcher.launch(Manifest.permission.CAMERA)
        },
    )
}

private fun Activity.isCameraGranted(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

private fun Activity.shouldExplainCamera(): Boolean =
    ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.CAMERA)

private fun Activity.openAppSettings() {
    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
}
