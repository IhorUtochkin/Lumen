package com.ihor.lumen.ui.checkin

import android.content.Context
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import kotlin.coroutines.resume

data class CameraStatus(
    val isReady: Boolean = false,
    val isUnavailable: Boolean = false,
    val hasFlash: Boolean = false,
    val flashOn: Boolean = false,
    val canSwitch: Boolean = false,
    val lensFacing: Int = CameraSelector.LENS_FACING_BACK
)

class CheckInCamera {

    private val _surfaceRequest = MutableStateFlow<SurfaceRequest?>(null)
    val surfaceRequest: StateFlow<SurfaceRequest?> = _surfaceRequest.asStateFlow()

    private val _status = MutableStateFlow(CameraStatus())
    val status: StateFlow<CameraStatus> = _status.asStateFlow()

    private val preview = Preview.Builder().build().apply {
        setSurfaceProvider { request -> _surfaceRequest.value = request }
    }

    private val imageCapture = ImageCapture.Builder()
        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
        .setFlashMode(ImageCapture.FLASH_MODE_OFF)
        .setResolutionSelector(
            ResolutionSelector.Builder()
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                .setResolutionStrategy(
                    ResolutionStrategy(
                        Size(PHOTO_LONG_SIDE, PHOTO_SHORT_SIDE),
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER
                    )
                )
                .build()
        )
        .build()

    suspend fun bind(context: Context, lifecycleOwner: LifecycleOwner, lensFacing: Int) {
        val provider = try {
            ProcessCameraProvider.awaitInstance(context)
        } catch (e: Exception) {
            _status.update { it.copy(isReady = false, isUnavailable = true) }
            return
        }
        val hasBack = provider.hasCameraSafely(CameraSelector.DEFAULT_BACK_CAMERA)
        val hasFront = provider.hasCameraSafely(CameraSelector.DEFAULT_FRONT_CAMERA)
        val lens = when {
            lensFacing == CameraSelector.LENS_FACING_FRONT && hasFront -> CameraSelector.LENS_FACING_FRONT
            hasBack -> CameraSelector.LENS_FACING_BACK
            hasFront -> CameraSelector.LENS_FACING_FRONT
            else -> {
                _status.update { it.copy(isReady = false, isUnavailable = true) }
                return
            }
        }
        val selector = CameraSelector.Builder().requireLensFacing(lens).build()
        val camera = try {
            provider.unbind(preview, imageCapture)
            provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
        } catch (e: Exception) {
            _status.update { it.copy(isReady = false, isUnavailable = true) }
            return
        }
        val hasFlash = camera.cameraInfo.hasFlashUnit()
        if (!hasFlash) imageCapture.flashMode = ImageCapture.FLASH_MODE_OFF
        _status.update {
            it.copy(
                isReady = true,
                isUnavailable = false,
                hasFlash = hasFlash,
                flashOn = hasFlash && it.flashOn,
                canSwitch = hasBack && hasFront,
                lensFacing = lens
            )
        }
        try {
            awaitCancellation()
        } finally {
            provider.unbind(preview, imageCapture)
            _surfaceRequest.value = null
            _status.update { it.copy(isReady = false) }
        }
    }

    fun toggleFlash() {
        val on = !_status.value.flashOn
        imageCapture.flashMode = if (on) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
        _status.update { it.copy(flashOn = on) }
    }

    suspend fun takePicture(context: Context, file: File): Boolean =
        suspendCancellableCoroutine { continuation ->
            val metadata = ImageCapture.Metadata().apply {
                isReversedHorizontal = _status.value.lensFacing == CameraSelector.LENS_FACING_FRONT
            }
            val options = ImageCapture.OutputFileOptions.Builder(file).setMetadata(metadata).build()
            imageCapture.takePicture(
                options,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        if (continuation.isActive) continuation.resume(true)
                    }

                    override fun onError(exception: ImageCaptureException) {
                        if (continuation.isActive) continuation.resume(false)
                    }
                }
            )
        }

    private fun ProcessCameraProvider.hasCameraSafely(selector: CameraSelector): Boolean =
        try {
            hasCamera(selector)
        } catch (e: Exception) {
            false
        }

    private companion object {
        const val PHOTO_LONG_SIDE = 1600
        const val PHOTO_SHORT_SIDE = 1200
    }
}
