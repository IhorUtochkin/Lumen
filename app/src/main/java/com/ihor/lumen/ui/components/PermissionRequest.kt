package com.ihor.lumen.ui.components

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.app.ActivityCompat
import com.ihor.lumen.data.sensors.activityRecognitionPermission

// permission is null on Android 9 and older, where counting steps doesn't need a permission
@Composable
fun rememberStepPermissionRequest(onResult: () -> Unit): () -> Unit =
    rememberPermissionRequest(permission = activityRecognitionPermission(), onResult = onResult)

// Reusable permission request (steps and notifications). If Android won't show the popup any more
// because the user already denied it, it opens the app's settings page instead.
@Composable
fun rememberPermissionRequest(permission: String?, onResult: () -> Unit): () -> Unit {
    val activity = LocalActivity.current
    var asked by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        onResult()
    }
    return remember(permission, activity, launcher) {
        {
            if (permission != null) {
                val blocked = asked && activity != null &&
                    !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
                if (blocked && activity != null) {
                    activity.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", activity.packageName, null)
                        )
                    )
                } else {
                    asked = true
                    launcher.launch(permission)
                }
            }
        }
    }
}
