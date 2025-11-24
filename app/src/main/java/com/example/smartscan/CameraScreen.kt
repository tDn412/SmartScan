package com.example.smartscan

import android.Manifest
import android.graphics.BitmapFactory
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import java.io.File
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun CameraScreen(
    onImageCaptured: (File) -> Unit,
    onError: (ImageCaptureException) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var capturedImageFile by remember { mutableStateOf<File?>(null) }
    
    // Request camera permission
    val cameraPermissionState = rememberPermissionState(Manifest.permission.CAMERA)
    
    LaunchedEffect(Unit) {
        if (!cameraPermissionState.status.isGranted) {
            cameraPermissionState.launchPermissionRequest()
        }
    }

    if (cameraPermissionState.status.isGranted) {
        if (capturedImageFile == null) {
            // Camera Preview Mode
            val controller = remember { LifecycleCameraController(context) }
            
            DisposableEffect(Unit) {
                controller.bindToLifecycle(lifecycleOwner)
                onDispose {
                    controller.unbind()
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        PreviewView(ctx).apply {
                            this.controller = controller
                        }
                    }
                )
                Button(
                    onClick = {
                        val file = File(context.externalCacheDir, "${System.currentTimeMillis()}.jpg")
                        val output = ImageCapture.OutputFileOptions.Builder(file).build()
                        controller.takePicture(output, ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(res: ImageCapture.OutputFileResults) {
                                    capturedImageFile = file
                                }
                                override fun onError(e: ImageCaptureException) = onError(e)
                            }
                        )
                    },
                    modifier = Modifier.align(Alignment.BottomCenter).padding(32.dp)
                ) { 
                    Text("CHỤP ẢNH") 
                }
            }
        } else {
            // Image Preview Mode
            val bitmap = remember(capturedImageFile) {
                BitmapFactory.decodeFile(capturedImageFile!!.absolutePath)
            }
            
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Captured Image",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
                
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(32.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    OutlinedButton(
                        onClick = {
                            capturedImageFile?.delete()
                            capturedImageFile = null
                        }
                    ) {
                        Text("CHỤP LẠI")
                    }
                    
                    Button(
                        onClick = {
                            onImageCaptured(capturedImageFile!!)
                        }
                    ) {
                        Text("SỬ DỤNG ẢNH NÀY")
                    }
                }
            }
        }
    } else {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Camera permission is required")
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { cameraPermissionState.launchPermissionRequest() }) {
                    Text("Grant Permission")
                }
            }
        }
    }
}
