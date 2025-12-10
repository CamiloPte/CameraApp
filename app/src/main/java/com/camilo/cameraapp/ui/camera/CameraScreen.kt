package com.camilo.cameraapp.ui.camera

import android.Manifest
import android.content.Context
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.Grid3x3
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun CameraScreen(
    onNavigateToGallery: () -> Unit = {}
) {
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)

    LaunchedEffect(Unit) {
        if (!cameraPermissionState.status.isGranted) {
            cameraPermissionState.launchPermissionRequest()
        }
    }

    when {
        cameraPermissionState.status.isGranted -> {
            CameraContent(onNavigateToGallery)
        }

        else -> {
            PermissionDeniedScreen {
                cameraPermissionState.launchPermissionRequest()
            }
        }
    }
}

@Composable
fun PermissionDeniedScreen(onRequestPermission: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Se necesita permiso para usar la cámara")
            Button(onClick = onRequestPermission) {
                Text("Otorgar permiso")
            }
        }
    }
}

@Composable
fun CameraContent(
    onNavigateToGallery: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var showMessage by remember { mutableStateOf<String?>(null) }

    var isFrontCamera by remember { mutableStateOf(false) }
    var flashMode by remember { mutableStateOf(ImageCapture.FLASH_MODE_OFF) }
    var isCapturing by remember { mutableStateOf(false) }
    var showGrid by remember { mutableStateOf(false) }

    val previewView = remember { PreviewView(context) }

    LaunchedEffect(isFrontCamera, flashMode) {
        Log.d("CameraScreen", "Inicializando cámara")
        val cameraProvider = context.getCameraProvider()
        Log.d("CameraScreen", "CameraProvider obtenido")

        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }

        imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .setFlashMode(flashMode)
            .build()

        val selector = if (isFrontCamera) {
            CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
            CameraSelector.DEFAULT_BACK_CAMERA
        }

        try {
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                selector,
                preview,
                imageCapture
            )
            Log.d("CameraScreen", "Cámara enlazada exitosamente")
        } catch (e: Exception) {
            Log.e("CameraScreen", "Error al iniciar cámara", e)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {

        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        CameraOverlay(showGrid = showGrid)

        // Botón cambio cámara
        IconButton(
            onClick = { isFrontCamera = !isFrontCamera },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.FlipCameraAndroid,
                contentDescription = "Cambiar cámara",
                tint = Color.White
            )
        }

        // Botón flash
        IconButton(
            onClick = {
                flashMode = when (flashMode) {
                    ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_ON
                    ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_AUTO
                    else -> ImageCapture.FLASH_MODE_OFF
                }
            },
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp)
        ) {
            val icon = when (flashMode) {
                ImageCapture.FLASH_MODE_OFF -> Icons.Filled.FlashOff
                ImageCapture.FLASH_MODE_ON -> Icons.Filled.FlashOn
                else -> Icons.Filled.FlashAuto
            }
            Icon(
                imageVector = icon,
                contentDescription = "Flash",
                tint = Color.White
            )
        }

        // Botón grid
        IconButton(
            onClick = { showGrid = !showGrid },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(16.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Grid3x3,
                contentDescription = "Grid",
                tint = if (showGrid) Color.Yellow else Color.White
            )
        }

        CameraControls(
            onNavigateToGallery = onNavigateToGallery,
            onTakePhoto = {
                val capture = imageCapture
                if (capture != null && !isCapturing) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    isCapturing = true
                    takePhoto(
                        context = context,
                        imageCapture = capture,
                        onPhotoTaken = { success ->
                            showMessage = if (success) {
                                "Foto guardada correctamente"
                            } else {
                                "Error al guardar la foto"
                            }
                            isCapturing = false
                        }
                    )
                }
            }
        )

        if (isCapturing) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = Color.White
            )
        }

        showMessage?.let { msg ->
            Snackbar(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(16.dp),
                action = {
                    TextButton(onClick = { showMessage = null }) {
                        Text("OK")
                    }
                }
            ) {
                Text(msg)
            }

            LaunchedEffect(msg) {
                delay(3000)
                showMessage = null
            }
        }
    }
}

private fun takePhoto(
    context: Context,
    imageCapture: ImageCapture,
    onPhotoTaken: (Boolean) -> Unit
) {
    Log.d("CameraScreen", "Capturando foto")
    val photoFile = File(
        context.getExternalFilesDir(null),
        SimpleDateFormat(
            "yyyy-MM-dd-HH-mm-ss-SSS",
            Locale.US
        ).format(System.currentTimeMillis()) + ".jpg"
    )

    val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

    imageCapture.takePicture(
        outputOptions,
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                Log.d("CameraScreen", "Foto guardada: ${photoFile.absolutePath}")
                onPhotoTaken(true)
            }

            override fun onError(exception: ImageCaptureException) {
                Log.e("CameraScreen", "Error al guardar foto", exception)
                onPhotoTaken(false)
            }
        }
    )
}

private suspend fun Context.getCameraProvider(): ProcessCameraProvider =
    suspendCoroutine { continuation ->
        ProcessCameraProvider.getInstance(this).also { future ->
            future.addListener(
                { continuation.resume(future.get()) },
                ContextCompat.getMainExecutor(this)
            )
        }
    }

@Composable
fun BoxScope.CameraControls(
    onNavigateToGallery: () -> Unit,
    onTakePhoto: () -> Unit
) {
    Column(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 32.dp)
            .fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .background(Color.White.copy(alpha = 0.7f), CircleShape)
                    .clickable { onNavigateToGallery() },
                contentAlignment = Alignment.Center
            ) {
                Text("📷")
            }

            Box(
                modifier = Modifier
                    .size(80.dp)
                    .border(4.dp, Color.White, CircleShape)
                    .padding(8.dp)
                    .background(Color.White, CircleShape)
                    .clickable { onTakePhoto() }
            )

            Spacer(modifier = Modifier.size(60.dp))
        }
    }
}

@Composable
fun CameraOverlay(showGrid: Boolean) {
    if (!showGrid) return

    Canvas(
        modifier = Modifier.fillMaxSize()
    ) {
        val w = size.width
        val h = size.height

        val thirdW = w / 3f
        val thirdH = h / 3f

        val lineColor = Color.White.copy(alpha = 0.5f)

        // Verticales
        drawLine(
            color = lineColor,
            start = Offset(thirdW, 0f),
            end = Offset(thirdW, h),
            strokeWidth = 2f
        )
        drawLine(
            color = lineColor,
            start = Offset(thirdW * 2, 0f),
            end = Offset(thirdW * 2, h),
            strokeWidth = 2f
        )

        // Horizontales
        drawLine(
            color = lineColor,
            start = Offset(0f, thirdH),
            end = Offset(w, thirdH),
            strokeWidth = 2f
        )
        drawLine(
            color = lineColor,
            start = Offset(0f, thirdH * 2),
            end = Offset(w, thirdH * 2),
            strokeWidth = 2f
        )
    }
}
