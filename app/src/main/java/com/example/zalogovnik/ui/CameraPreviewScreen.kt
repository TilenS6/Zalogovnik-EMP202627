package com.example.zalogovnik.ui

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.zalogovnik.model.MarkItemData
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.delay

private data class StackedToastMessage(
    val id: Long = System.currentTimeMillis() + (0..100000).random(),
    val text: String
)

@Composable
fun CameraPreviewScreen(
    modifier: Modifier = Modifier,
    isBatchMode: Boolean = false,
    onItemMarked: (MarkItemData) -> Unit = {}
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var showMarkItemDialog by remember { mutableStateOf(false) }
    var scannedId by remember { mutableStateOf("") }

    // Batch scan session state: persists while on Batch Scan screen, resets when leaving screen
    var batchScannedIds by remember { mutableStateOf(setOf<String>()) }

    // Top-left History of last scanned items (max 10)
    var scanHistory by remember { mutableStateOf(listOf<MarkItemData>()) }

    // Stacked Toast Notifications
    var stackedToasts by remember { mutableStateOf(listOf<StackedToastMessage>()) }

    fun addScannedToHistory(item: MarkItemData) {
        scanHistory = (listOf(item) + scanHistory).take(10)
    }

    fun addToast(text: String) {
        stackedToasts = stackedToasts + StackedToastMessage(text = text)
    }

    // Auto-remove toasts after 3.5 seconds
    LaunchedEffect(stackedToasts) {
        if (stackedToasts.isNotEmpty()) {
            delay(3500L)
            stackedToasts = stackedToasts.drop(1)
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted ->
            hasCameraPermission = isGranted
        }
    )

    if (hasCameraPermission) {
        Box(modifier = modifier.fillMaxSize()) {
            CameraPreview(
                isScanningEnabled = !showMarkItemDialog,
                onBarcodesScanned = { codes ->
                    if (isBatchMode) {
                        val newCodes = codes.filter { !batchScannedIds.contains(it) }
                        if (newCodes.isNotEmpty()) {
                            batchScannedIds = batchScannedIds + newCodes
                            fetchDeviceLocation(context) { lat, lon ->
                                newCodes.forEach { code ->
                                    val batchData = MarkItemData(
                                        name = code,
                                        id = code,
                                        latitude = lat,
                                        longitude = lon,
                                        comments = ""
                                    )
                                    onItemMarked(batchData)
                                    addScannedToHistory(batchData)
                                    addToast("Batch marked: '$code'")
                                }
                            }
                        }
                    } else {
                        codes.firstOrNull()?.let { code ->
                            scannedId = code
                            showMarkItemDialog = true
                        }
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Top-Left Scan History Overlay (Transparent background, max 10 items)
            if (scanHistory.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                        .background(Color.Transparent)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Scan History",
                            style = MaterialTheme.typography.titleMedium.copy(
                                shadow = Shadow(color = Color.Black, blurRadius = 8f)
                            ),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        scanHistory.forEachIndexed { index, item ->
                            Text(
                                text = "${index + 1}. ${item.id} (Lat: %.4f, Lon: %.4f)".format(item.latitude, item.longitude),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    shadow = Shadow(color = Color.Black, blurRadius = 8f)
                                ),
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Stacked Toast Notifications overlay (Bottom-Left)
            if (stackedToasts.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    stackedToasts.forEach { toast ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.9f)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = toast.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.inverseOnSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Manual button placed at the bottom right
            ExtendedFloatingActionButton(
                text = { Text("Manual") },
                icon = { Icon(Icons.Default.Edit, contentDescription = "Manual Entry") },
                onClick = {
                    scannedId = ""
                    showMarkItemDialog = true
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(24.dp)
            )

            if (showMarkItemDialog) {
                MarkItemDialog(
                    initialId = scannedId,
                    onDismiss = {
                        showMarkItemDialog = false
                        scannedId = ""
                    },
                    onSave = { itemData ->
                        if (isBatchMode && batchScannedIds.contains(itemData.id)) {
                            addToast("ID '${itemData.id}' already in batch!")
                        } else {
                            if (isBatchMode) {
                                batchScannedIds = batchScannedIds + itemData.id
                            }
                            showMarkItemDialog = false
                            scannedId = ""
                            onItemMarked(itemData)
                            addScannedToHistory(itemData)
                            addToast("Marked: '${itemData.name}'")
                        }
                    }
                )
            }
        }
    } else {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Camera permission is required to use this feature.",
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { launcher.launch(Manifest.permission.CAMERA) }) {
                    Text("Grant Permission")
                }
            }
        }
    }
}

@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    cameraSelector: CameraSelector = CameraSelector.DEFAULT_BACK_CAMERA,
    isScanningEnabled: Boolean = true,
    onBarcodesScanned: (List<String>) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val previewView = remember { PreviewView(context) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    LaunchedEffect(Unit) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            cameraProvider = cameraProviderFuture.get()
        }, ContextCompat.getMainExecutor(context))
    }

    LaunchedEffect(cameraProvider, cameraSelector) {
        val provider = cameraProvider ?: return@LaunchedEffect
        try {
            provider.unbindAll()

            val preview = Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }

            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            imageAnalysis.setAnalyzer(
                ContextCompat.getMainExecutor(context),
                BarcodeAnalyzer { codes ->
                    if (isScanningEnabled) {
                        onBarcodesScanned(codes)
                    }
                }
            )

            provider.bindToLifecycle(
                lifecycleOwner,
                cameraSelector,
                preview,
                imageAnalysis
            )
        } catch (e: Exception) {
            Log.e("CameraPreview", "Use case binding failed", e)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraProvider?.unbindAll()
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier.fillMaxSize()
    )
}

@OptIn(ExperimentalGetImage::class)
private class BarcodeAnalyzer(
    private val onBarcodesScanned: (List<String>) -> Unit
) : ImageAnalysis.Analyzer {

    private val scanner = BarcodeScanning.getClient()
    private var isProcessing = false

    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage != null && !isProcessing) {
            isProcessing = true
            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    val values = barcodes.mapNotNull { it.rawValue ?: it.displayValue }
                        .filter { it.isNotBlank() }
                        .distinct()
                    if (values.isNotEmpty()) {
                        onBarcodesScanned(values)
                    }
                }
                .addOnCompleteListener {
                    imageProxy.close()
                    isProcessing = false
                }
        } else {
            imageProxy.close()
        }
    }
}
