package dev.albumshot.app.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.view.OrientationEventListener
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.albumshot.app.AlbumShotUiState
import dev.albumshot.app.AlbumShotViewModel
import dev.albumshot.app.UploadState
import dev.albumshot.app.decodeExifOrientedBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AlbumShotApp(
    viewModel: AlbumShotViewModel,
    onStartSignIn: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        when {
            uiState.signedInEmail == null -> SignInScreen(uiState, onStartSignIn)
            !hasCameraPermission -> PermissionScreen(
                uiState = uiState,
                onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            )
            uiState.pendingPhoto != null -> PhotoPreviewScreen(
                uiState = uiState,
                onUpload = viewModel::uploadPendingPhoto,
                onRetake = viewModel::retakePhoto,
            )
            else -> CameraScreen(
                uiState = uiState,
                onPhotoCaptured = viewModel::onPhotoCaptured,
            )
        }
    }
}

@Composable
private fun SignInScreen(
    uiState: AlbumShotUiState,
    onStartSignIn: () -> Unit,
) {
    CenteredContent(uiState) {
        Text(
            text = "AlbumShot",
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Google Photos の専用アルバムに写真を送信します。",
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onStartSignIn) {
            Text("Google アカウントに接続")
        }
    }
}

@Composable
private fun PermissionScreen(
    uiState: AlbumShotUiState,
    onRequestPermission: () -> Unit,
) {
    CenteredContent(uiState) {
        Text(
            text = "カメラの許可が必要です",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRequestPermission) {
            Text("カメラを許可")
        }
    }
}

@Composable
private fun CameraScreen(
    uiState: AlbumShotUiState,
    onPhotoCaptured: (File) -> Unit,
) {
    val context = LocalContext.current
    var targetRotation by remember { mutableStateOf(Surface.ROTATION_0) }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
            .build()
    }
    var captureError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(context) {
        val orientationListener = object : OrientationEventListener(context) {
            override fun onOrientationChanged(orientation: Int) {
                if (orientation == ORIENTATION_UNKNOWN) return
                targetRotation = orientation.toSurfaceRotation()
            }
        }
        if (orientationListener.canDetectOrientation()) {
            orientationListener.enable()
        }
        onDispose {
            orientationListener.disable()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        Header(uiState)
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surface),
        ) {
            CameraPreview(
                imageCapture = imageCapture,
                modifier = Modifier.fillMaxSize(),
            )
        }
        captureError?.let {
            Spacer(Modifier.height(8.dp))
            ErrorText(it)
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            Button(
                modifier = Modifier.size(88.dp),
                shape = CircleShape,
                onClick = {
                    captureError = null
                    takePhoto(
                        context = context,
                        imageCapture = imageCapture,
                        targetRotation = targetRotation,
                        onSuccess = onPhotoCaptured,
                        onError = { captureError = it },
                    )
                },
            ) {
                Text("撮影")
            }
        }
    }
}

@Composable
private fun PhotoPreviewScreen(
    uiState: AlbumShotUiState,
    onUpload: () -> Unit,
    onRetake: () -> Unit,
) {
    val photoFile = uiState.pendingPhoto
    var imageBitmap by remember(photoFile) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }

    LaunchedEffect(photoFile) {
        imageBitmap = withContext(Dispatchers.IO) {
            photoFile?.let(::decodeExifOrientedBitmap)?.asImageBitmap()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        Header(uiState)
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center,
        ) {
            if (imageBitmap == null) {
                CircularProgressIndicator()
            } else {
                Image(
                    bitmap = imageBitmap!!,
                    contentDescription = "撮影した写真",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedButton(
                onClick = onRetake,
                enabled = uiState.uploadState != UploadState.Uploading,
                modifier = Modifier.weight(1f),
            ) {
                Text("撮り直し")
            }
            Button(
                onClick = onUpload,
                enabled = uiState.uploadState != UploadState.Uploading,
                modifier = Modifier.weight(1f),
            ) {
                if (uiState.uploadState == UploadState.Uploading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text("送信")
                }
            }
        }
    }
}

@Composable
private fun CameraPreview(
    imageCapture: ImageCapture,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner, imageCapture) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        val listener = Runnable {
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                imageCapture,
            )
        }
        cameraProviderFuture.addListener(listener, executor)

        onDispose {
            if (cameraProviderFuture.isDone) {
                cameraProviderFuture.get().unbindAll()
            }
        }
    }

    androidx.compose.ui.viewinterop.AndroidView(
        factory = { previewView },
        modifier = modifier,
    )
}

@Composable
private fun Header(uiState: AlbumShotUiState) {
    Column {
        Text(
            text = "AlbumShot",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        uiState.signedInEmail?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
        uiState.statusMessage?.let {
            Spacer(Modifier.height(6.dp))
            Text(text = it, style = MaterialTheme.typography.bodyMedium)
        }
        uiState.errorMessage?.let {
            Spacer(Modifier.height(6.dp))
            ErrorText(it)
        }
    }
}

@Composable
private fun CenteredContent(
    uiState: AlbumShotUiState,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        content()
        uiState.errorMessage?.let {
            Spacer(Modifier.height(16.dp))
            ErrorText(it)
        }
        uiState.statusMessage?.let {
            Spacer(Modifier.height(16.dp))
            Text(text = it)
        }
    }
}

@Composable
private fun ErrorText(message: String) {
    Text(
        text = message,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodyMedium,
    )
}

private fun takePhoto(
    context: Context,
    imageCapture: ImageCapture,
    targetRotation: Int,
    onSuccess: (File) -> Unit,
    onError: (String) -> Unit,
) {
    val file = createTempPhotoFile(context)
    val outputOptions = ImageCapture.OutputFileOptions.Builder(file).build()
    imageCapture.targetRotation = targetRotation
    imageCapture.takePicture(
        outputOptions,
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                onSuccess(file)
            }

            override fun onError(exception: ImageCaptureException) {
                file.delete()
                onError(exception.message ?: "撮影に失敗しました")
            }
        },
    )
}

private fun createTempPhotoFile(context: Context): File {
    val dir = File(context.cacheDir, "albumshot").apply { mkdirs() }
    val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    return File(dir, "AlbumShot_$timestamp.jpg")
}

private fun Int.toSurfaceRotation(): Int {
    return when (this) {
        in 45 until 135 -> Surface.ROTATION_270
        in 135 until 225 -> Surface.ROTATION_180
        in 225 until 315 -> Surface.ROTATION_90
        else -> Surface.ROTATION_0
    }
}

