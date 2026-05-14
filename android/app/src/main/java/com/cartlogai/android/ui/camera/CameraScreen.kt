package com.cartlogai.android.ui.camera

import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.cartlogai.android.data.model.*
import com.cartlogai.android.ui.theme.*
import java.util.concurrent.Executors

@Composable
fun CameraScreen(viewModel: CameraViewModel) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
        if (!isGranted) {
            Toast.makeText(context, "Camera permission is required", Toast.LENGTH_LONG).show()
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasAudioPermission = isGranted
        if (!isGranted) {
            Toast.makeText(context, "Audio permission is required for voice input", Toast.LENGTH_SHORT).show()
        }
    }

    var isListening by remember { mutableStateOf(false) }
    val speechRecognizer = remember { SpeechRecognizer.createSpeechRecognizer(context) }

    DisposableEffect(Unit) {
        val listener = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) { isListening = false }
            override fun onResults(results: Bundle?) {
                isListening = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!matches.isNullOrEmpty()) {
                    val currentText = viewModel.uiState.value.currentMessage
                    val newText = if (currentText.isNotEmpty()) "$currentText ${matches[0]}" else matches[0]
                    viewModel.onMessageChange(newText)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        }
        speechRecognizer.setRecognitionListener(listener)
        onDispose {
            speechRecognizer.destroy()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val imageCapture = remember { ImageCapture.Builder().build() }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    // Rebind camera whenever isFrontCamera or isFlashOn changes
    LaunchedEffect(state.isFrontCamera, state.isFlashOn) {
        val cameraProvider = ProcessCameraProvider.getInstance(context).get()
        val preview = Preview.Builder().build().also {
            it.surfaceProvider = previewView.surfaceProvider
        }
        val cameraSelector = if (state.isFrontCamera) {
            CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
            CameraSelector.DEFAULT_BACK_CAMERA
        }
        try {
            cameraProvider.unbindAll()
            val camera = cameraProvider.bindToLifecycle(
                lifecycleOwner, cameraSelector, preview, imageCapture
            )
            // Control flashlight
            if (camera.cameraInfo.hasFlashUnit()) {
                camera.cameraControl.enableTorch(state.isFlashOn)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(SurfaceDark)) {
        if (hasCameraPermission) {
            // Camera Preview
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )

            // ─── Top gradient overlay ───
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent)
                        )
                    )
                    .align(Alignment.TopCenter)
            )

            // ─── Top bar ───
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "CARTLOG AI",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White.copy(0.9f),
                    letterSpacing = 2.sp
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Flashlight toggle button
                    IconButton(
                        onClick = { viewModel.toggleFlash() },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (state.isFlashOn) VioletPrimary.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.1f))
                    ) {
                        Icon(
                            if (state.isFlashOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            "Toggle flashlight",
                            tint = if (state.isFlashOn) Color.White else Color.White.copy(0.9f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Camera flip button
                    IconButton(
                        onClick = { viewModel.toggleCamera() },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.1f))
                    ) {
                        Icon(
                            Icons.Default.Cameraswitch,
                            "Toggle camera",
                            tint = Color.White.copy(0.9f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // ─── Chat messages overlay ───
            if (state.chatMessages.isNotEmpty() && state.searchResults == null) {
                val listState = rememberLazyListState()
                LaunchedEffect(state.chatMessages.size) {
                    listState.animateScrollToItem(state.chatMessages.size - 1)
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 100.dp, bottom = 300.dp)
                        .align(Alignment.TopCenter),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.chatMessages) { msg ->
                        ChatBubble(msg)
                    }
                }
            }

            // ─── Processing indicator ───
            if (state.isProcessing) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(0.6f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 100.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = VioletPrimary
                        )
                        Text("Analyzing...", color = Color.White.copy(0.7f), fontSize = 13.sp)
                    }
                }
            }

            // ─── Error message ───
            state.error?.let { error ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RoseError.copy(0.15f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 32.dp)
                ) {
                    Text(
                        error,
                        color = Color(0xFFFDA4AF),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            // ─── Search Results overlay ───
            state.searchResults?.let { results ->
                SearchResultsOverlay(results, viewModel)
            }

            // ─── Bottom gradient overlay ───
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                        )
                    )
                    .align(Alignment.BottomCenter)
            )

            // ─── Bottom Controls ───
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 80.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Text input row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = state.currentMessage,
                        onValueChange = viewModel::onMessageChange,
                        placeholder = {
                            Text("Ask about a product...", color = Color.White.copy(0.3f), fontSize = 13.sp)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = Color.White.copy(0.1f),
                            focusedBorderColor = VioletPrimary.copy(0.4f),
                            unfocusedContainerColor = Color.Black.copy(0.4f),
                            focusedContainerColor = Color.Black.copy(0.5f),
                            cursorColor = VioletPrimary
                        ),
                        modifier = Modifier.weight(1f).height(48.dp),
                        textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, color = Color.White)
                    )

                    // Mic button
                    IconButton(
                        onClick = {
                            if (hasAudioPermission) {
                                if (isListening) {
                                    speechRecognizer.stopListening()
                                    isListening = false
                                } else {
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    }
                                    speechRecognizer.startListening(intent)
                                    isListening = true
                                }
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(0.1f))
                    ) {
                        Icon(
                            if (isListening) Icons.Default.Mic else Icons.Default.MicNone,
                            "Voice input",
                            tint = if (isListening) RoseError else Color.White.copy(0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Send text button
                    IconButton(
                        onClick = { viewModel.sendTextMessage() },
                        enabled = state.currentMessage.isNotBlank() && !state.isProcessing,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(VioletPrimary.copy(if (state.currentMessage.isNotBlank()) 0.8f else 0.2f))
                    ) {
                        Icon(Icons.Default.Send, "Send", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }

                // Capture button row
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // New chat button
                    if (state.chatMessages.isNotEmpty()) {
                        IconButton(
                            onClick = { viewModel.clearResults() },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(0.1f))
                        ) {
                            Icon(Icons.Default.Refresh, "New chat", tint = Color.White.copy(0.7f), modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(24.dp))
                    }

                    // Capture button
                    IconButton(
                        onClick = {
                            imageCapture.takePicture(
                                cameraExecutor,
                                object : ImageCapture.OnImageCapturedCallback() {
                                    override fun onCaptureSuccess(image: ImageProxy) {
                                        viewModel.sendImageMessage(image)
                                    }
                                    override fun onError(exception: ImageCaptureException) {
                                        exception.printStackTrace()
                                    }
                                }
                            )
                        },
                        enabled = !state.isProcessing,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(VioletPrimary, FuchsiaAccent)
                                )
                            )
                    ) {
                        Icon(
                            Icons.Default.CameraAlt,
                            "Capture",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        } else {
            // No camera permission
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.CameraAlt, null, tint = TextTertiary, modifier = Modifier.size(64.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text("Camera permission required", color = TextSecondary)
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text("Grant Permission")
                }
            }
        }
    }
}

@Composable
fun ChatBubble(msg: ChatMessageUi) {
    val isUser = msg.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp, topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            color = if (isUser) VioletPrimary.copy(0.3f) else Color.White.copy(0.08f),
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Text(
                msg.content,
                color = Color.White.copy(0.9f),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

@Composable
fun SearchResultsOverlay(results: SearchResults, viewModel: CameraViewModel) {
    val allItems = mutableListOf<Pair<ProductItem, String>>()
    results.ebay?.forEach { allItems.add(it to "eBay") }
    results.amazon?.forEach { allItems.add(it to "Amazon") }

    if (allItems.isEmpty()) return

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(horizontal = 12.dp)
            .padding(top = 100.dp, bottom = 260.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(allItems) { (item, source) ->
            ProductCard(item = item, source = source)
        }
    }
}

@Composable
fun ProductCard(item: ProductItem, source: String) {
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    
    Surface(
        onClick = { item.url?.let { uriHandler.openUri(it) } },
        shape = RoundedCornerShape(16.dp),
        color = Color.Black.copy(alpha = 0.7f),
        border = ButtonDefaults.outlinedButtonBorder.copy(
            brush = Brush.linearGradient(listOf(Color.White.copy(0.08f), Color.White.copy(0.03f)))
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item.image_url?.let { url ->
                AsyncImage(
                    model = url,
                    contentDescription = item.title,
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(0.05f))
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.title ?: "Unknown",
                    color = Color.White.copy(0.9f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        item.price ?: "N/A",
                        color = EmeraldSuccess,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (source == "Amazon") Color(0xFFFF9900).copy(0.2f) else Color(0xFF3B82F6).copy(0.2f)
                    ) {
                        Text(
                            source,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (source == "Amazon") Color(0xFFFF9900) else Color(0xFF3B82F6),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
