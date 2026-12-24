package com.afrocuisto.app.ui.screens.aichef

import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import android.util.Log
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors
import kotlin.math.max

/** The Live API reads at most one image per second. */
private const val FRAME_INTERVAL_MS = 1000L
private const val FRAME_MAX_SIDE = 768

/** Camera preview that also hands out one compressed JPEG per second. */
@Composable
internal fun LiveCameraPreview(
    useFrontCamera: Boolean,
    onFrame: (ByteArray) -> Unit,
    onError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnFrame by rememberUpdatedState(onFrame)
    val currentOnError by rememberUpdatedState(onError)
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner, useFrontCamera) {
        val executor = Executors.newSingleThreadExecutor()
        val future = ProcessCameraProvider.getInstance(context)
        val preview = Preview.Builder().build()
        val analysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .setResolutionSelector(
                ResolutionSelector.Builder().setResolutionStrategy(
                    ResolutionStrategy(
                        Size(1024, 768), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                    )
                ).build()
            )
            .build()
        var disposed = false
        var lastFrameAt = 0L

        analysis.setAnalyzer(executor) { image ->
            image.use {
                val now = SystemClock.elapsedRealtime()
                if (now - lastFrameAt >= FRAME_INTERVAL_MS) {
                    lastFrameAt = now
                    runCatching { it.toLiveJpeg() }.onSuccess { jpeg -> currentOnFrame(jpeg) }
                }
            }
        }
        future.addListener({
            if (!disposed) {
                runCatching {
                    preview.setSurfaceProvider(previewView.surfaceProvider)
                    val selector =
                        if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                    future.get().bindToLifecycle(lifecycleOwner, selector, preview, analysis)
                }.onFailure {
                    Log.w("LiveCamera", "Camera unavailable", it)
                    currentOnError()
                }
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            disposed = true
            analysis.clearAnalyzer()
            if (future.isDone) runCatching { future.get().unbind(preview, analysis) }
            executor.shutdown()
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}

private fun ImageProxy.toLiveJpeg(): ByteArray {
    val source = toBitmap()
    val scale = (FRAME_MAX_SIDE.toFloat() / max(source.width, source.height)).coerceAtMost(1f)
    val matrix = Matrix().apply {
        postScale(scale, scale)
        postRotate(imageInfo.rotationDegrees.toFloat())
    }
    val upright = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    return ByteArrayOutputStream(96 * 1024).use { out ->
        upright.compress(Bitmap.CompressFormat.JPEG, 72, out)
        out.toByteArray()
    }
}
