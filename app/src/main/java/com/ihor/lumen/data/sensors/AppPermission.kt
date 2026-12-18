package com.ihor.lumen.data.sensors

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// A runtime permission as a StateFlow, so the UI can react when it changes (e.g. after allowing it in Settings)
interface PermissionStatus {
    val granted: StateFlow<Boolean>

    fun refresh()
}

class AppPermission(
    private val context: Context,
    private val permission: String?
) : PermissionStatus {

    private val _granted = MutableStateFlow(isGranted())
    override val granted: StateFlow<Boolean> = _granted.asStateFlow()

    override fun refresh() {
        _granted.value = isGranted()
    }

    private fun isGranted(): Boolean =
        permission == null ||
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}

// Step counting needs this from Android 10. Before that there was no permission for it, hence null
fun activityRecognitionPermission(): String? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Manifest.permission.ACTIVITY_RECOGNITION else null

// Notifications only need to be asked for from Android 13
fun postNotificationsPermission(): String? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.POST_NOTIFICATIONS else null
