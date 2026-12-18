package com.billp.onepiecetcgmanager.feature.scanner

import android.content.Context
import android.graphics.Bitmap
import android.util.Size
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.billp.onepiecetcgmanager.data.scanner.CapturedPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Photos large enough for small card text, without decoding a full sensor image. */
private val PHOTO_TARGET_SIZE = Size(2560, 1920)

/**
 * The scanner's camera: a 4:3 preview and photo capture, matching the preview area and the card frame.
 * It runs while [bind] is active and while the bound lifecycle is started, so leaving the screen or the
 * app releases it.
 */
internal class ScannerCamera(private val context: Context) {

    private val _surfaceRequest = MutableStateFlow<SurfaceRequest?>(null)

    /** The surface the viewfinder shows the preview on, once the camera has started. */
    val surfaceRequest: StateFlow<SurfaceRequest?> = _surfaceRequest.asStateFlow()

    private val _hasTorch = MutableStateFlow(false)

    /** True when the bound camera has a light that can stay on. */
    val hasTorch: StateFlow<Boolean> = _hasTorch.asStateFlow()

    private val _isTorchOn = MutableStateFlow(false)
    val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

    private val preview = Preview.Builder()
        .setResolutionSelector(fourByThree())
        .build()
        .apply { setSurfaceProvider { request -> _surfaceRequest.value = request } }

    private val imageCapture = ImageCapture.Builder()
        .setResolutionSelector(
            fourByThree(ResolutionStrategy(PHOTO_TARGET_SIZE, ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER)),
        )
        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
        .build()

    private var camera: Camera? = null

    /**
     * Binds the back camera, or the front one on devices without a back camera, to [lifecycleOwner]
     * until cancelled. Throws when no camera can be opened.
     */
    suspend fun bind(lifecycleOwner: LifecycleOwner) {
        val provider = ProcessCameraProvider.awaitInstance(context)
        val selector = if (provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
            CameraSelector.DEFAULT_BACK_CAMERA
        } else {
            CameraSelector.DEFAULT_FRONT_CAMERA
        }
        val boundCamera = provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
        camera = boundCamera
        _hasTorch.value = boundCamera.cameraInfo.hasFlashUnit()
        try {
            awaitCancellation()
        } finally {
            provider.unbind(preview, imageCapture)
            camera = null
            _hasTorch.value = false
            _isTorchOn.value = false
            _surfaceRequest.value = null
        }
    }

    /** Turns the light on or off; the light helps read cards in dim rooms. */
    fun setTorch(on: Boolean) {
        val boundCamera = camera ?: return
        boundCamera.cameraControl.enableTorch(on)
        _isTorchOn.value = on
    }

    /**
     * Takes a photo and decodes it off the main thread. [onPhoto] or [onError] is then called on the
     * main thread.
     */
    fun takePhoto(onPhoto: (CapturedPhoto) -> Unit, onError: () -> Unit) {
        val mainExecutor = ContextCompat.getMainExecutor(context)
        imageCapture.takePicture(
            Dispatchers.Default.asExecutor(),
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val photo = try {
                        DecodedPhoto(image.toBitmap(), image.imageInfo.rotationDegrees)
                    } catch (e: Exception) {
                        null
                    } finally {
                        image.close()
                    }
                    mainExecutor.execute { if (photo != null) onPhoto(photo) else onError() }
                }

                override fun onError(exception: ImageCaptureException) {
                    mainExecutor.execute(onError)
                }
            },
        )
    }

    private fun fourByThree(resolutionStrategy: ResolutionStrategy? = null): ResolutionSelector =
        ResolutionSelector.Builder()
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .apply { resolutionStrategy?.let(::setResolutionStrategy) }
            .build()

    private class DecodedPhoto(private val bitmap: Bitmap, override val rotationDegrees: Int) : CapturedPhoto {
        override fun decode(): Bitmap = bitmap
    }
}
