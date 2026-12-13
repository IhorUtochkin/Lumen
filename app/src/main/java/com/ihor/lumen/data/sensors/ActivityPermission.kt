package com.ihor.lumen.data.sensors

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface StepPermission {
    val granted: StateFlow<Boolean>

    fun refresh()
}

class ActivityPermission(private val context: Context) : StepPermission {

    private val permission: String? = activityRecognitionPermission()

    private val _granted = MutableStateFlow(isGranted())
    override val granted: StateFlow<Boolean> = _granted.asStateFlow()

    override fun refresh() {
        _granted.value = isGranted()
    }

    private fun isGranted(): Boolean =
        permission == null ||
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}

fun activityRecognitionPermission(): String? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Manifest.permission.ACTIVITY_RECOGNITION else null
