package com.primal.yoloapp

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.io.File
import java.text.SimpleDateFormat

import android.Manifest
import android.content.pm.PackageManager
import android.os.Environment
import androidx.compose.material3.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import android.content.ContentValues
import android.os.Build
import android.provider.MediaStore
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider

import androidx.lifecycle.LifecycleOwner

@Composable
fun CameraScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // This will hold the ImageCapture use case once the camera is started
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {

        // PreviewView wrapped in AndroidView; camera is bound when it's created
        AndroidView(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            factory = { ctx ->
                val previewView = PreviewView(ctx)

                // Start camera and bind preview + imageCapture
                startCamera(
                    context = ctx,
                    lifecycleOwner = lifecycleOwner,
                    previewView = previewView
                ) { icUseCase ->
                    imageCapture = icUseCase
                }

                previewView
            }
        )

        Button(
            onClick = {
                val ic = imageCapture
                if (ic != null) {
                    takePhoto(context, ic)
                } else {
                    Toast.makeText(context, "Camera not ready yet", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text("Capture")
        }
    }
}

private fun startCamera(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    previewView: PreviewView,
    onImageCaptureReady: (ImageCapture) -> Unit
) {
    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

    cameraProviderFuture.addListener({
        val cameraProvider = cameraProviderFuture.get()

        val preview = Preview.Builder()
            .build()
            .also { it.setSurfaceProvider(previewView.surfaceProvider) }

        val imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()

        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

        try {
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                preview,
                imageCapture
            )

            onImageCaptureReady(imageCapture)
        } catch (exc: Exception) {
            Log.e("CameraXApp", "Use case binding failed", exc)
        }
    }, ContextCompat.getMainExecutor(context))
}


@Composable
fun CameraApp() {
    val context = LocalContext.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestPermission()
        ) { granted ->
            hasCameraPermission = granted
        }

    // Request permission on first composition if not granted
    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (hasCameraPermission) {
        CameraScreen()
    } else {
        // Simple fallback UI while permission is not granted
        Surface {
            Text("Camera permission is required to use this feature.")
        }
    }
}

fun takePhoto(context: Context, imageCapture: ImageCapture) {
    val name = SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.US)
        .format(System.currentTimeMillis())
    val mimeType = "image/jpeg"

    val outputOptions: ImageCapture.OutputFileOptions

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        // Android 10+ — use MediaStore with RELATIVE_PATH
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                "${Environment.DIRECTORY_PICTURES}/CameraXApp"
            )
        }

        outputOptions = ImageCapture.OutputFileOptions.Builder(
            context.contentResolver,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            contentValues
        ).build()
    } else {
        // Android 9 and below — direct file in public Pictures/CameraXApp
        val picturesDir =
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        val appDir = File(picturesDir, "CameraXApp").apply {
            if (!exists()) mkdirs()
        }
        val photoFile = File(appDir, "$name.jpg")

        outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
    }

    imageCapture.takePicture(
        outputOptions,
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {
            override fun onError(exc: ImageCaptureException) {
                Log.e(
                    "CameraXApp",
                    "Photo capture failed: ${exc.message}, code=${exc.imageCaptureError}",
                    exc
                )
                Toast.makeText(
                    context,
                    "Capture failed: ${exc.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }

            override fun onImageSaved(result: ImageCapture.OutputFileResults) {
                val uri = result.savedUri
                Log.d("CameraXApp", "Photo saved: $uri")
                Toast.makeText(
                    context,
                    "Saved to Pictures/CameraXApp",
                    Toast.LENGTH_SHORT
                ).show()

                if (uri != null) {
                    // 🚀 Immediately send to YOLO server
                    uploadImageToServer(context, uri)
                } else {
                    Toast.makeText(context, "No URI from MediaStore", Toast.LENGTH_SHORT).show()
                }
            }
        }
    )
}
