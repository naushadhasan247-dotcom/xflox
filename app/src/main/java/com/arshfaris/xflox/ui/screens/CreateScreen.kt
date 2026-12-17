package com.arshfaris.xflox.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect as AndroidRenderEffect
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.arshfaris.xflox.model.CameraFilterPreset
import com.arshfaris.xflox.model.CaptureDestination
import com.arshfaris.xflox.model.bakeColorFilterToJpeg
import com.arshfaris.xflox.ui.components.GlassCard
import com.arshfaris.xflox.ui.components.TopProfileCrownButton
import com.arshfaris.xflox.ui.theme.CosmicBgTop
import com.arshfaris.xflox.ui.theme.GlassBorderLight
import com.arshfaris.xflox.ui.theme.GlassSurface
import com.arshfaris.xflox.ui.theme.NeonCyan
import com.arshfaris.xflox.ui.theme.NeonDanger
import com.arshfaris.xflox.ui.theme.NeonMagenta
import com.arshfaris.xflox.ui.theme.NeonOrange
import com.arshfaris.xflox.ui.theme.TextPrimary
import com.arshfaris.xflox.ui.theme.TextSecondary
import com.arshfaris.xflox.ui.theme.XfloxPrimaryButtonGradient
import com.arshfaris.xflox.ui.viewmodel.XfloxViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private const val CREATE_TAG = "XfloxCreateStudio"

@Composable
fun CreateScreen(
    viewModel: XfloxViewModel,
    onPublished: (CaptureDestination) -> Unit,
    onOpenProfile: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    var destination by remember { mutableStateOf(CaptureDestination.FEED) }
    var isVideoMode by remember { mutableStateOf(false) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_OFF) }
    var selectedFilter by remember { mutableStateOf(CameraFilterPreset.ORIGINAL) }

    var capturedUri by remember { mutableStateOf<Uri?>(null) }
    var capturedIsVideo by remember { mutableStateOf(false) }
    var caption by remember { mutableStateOf("") }
    var isBakingFilter by remember { mutableStateOf(false) }

    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableLongStateOf(0L) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }

    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }

    val previewView = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        hasCameraPermission = grants[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        hasMicPermission = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            val videoSelected = mime.startsWith("video/")
            capturedIsVideo = videoSelected
            capturedUri = uri
            if (videoSelected && destination == CaptureDestination.FEED) {
                isVideoMode = true
            } else if (!videoSelected && destination == CaptureDestination.REELS) {
                destination = CaptureDestination.FEED
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            cameraPermissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    // Apply real-time RenderEffect ColorMatrix filter directly on TextureView-backed PreviewView (API 31+)
    LaunchedEffect(selectedFilter, previewView) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val effect = if (selectedFilter == CameraFilterPreset.ORIGINAL) {
                null
            } else {
                AndroidRenderEffect.createColorFilterEffect(
                    ColorMatrixColorFilter(selectedFilter.matrixValues)
                )
            }
            previewView.setRenderEffect(effect)
        }
    }

    // Recording duration ticker
    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0L
            while (isActive && isRecording) {
                delay(1000L)
                recordingSeconds += 1L
            }
        } else {
            recordingSeconds = 0L
        }
    }

    // Bind CameraX Preview + ImageCapture + VideoCapture
    DisposableEffect(hasCameraPermission, useFrontCamera, capturedUri) {
        if (!hasCameraPermission || capturedUri != null) {
            onDispose { }
        } else {
            val providerFuture = ProcessCameraProvider.getInstance(context)
            val mainExecutor = ContextCompat.getMainExecutor(context)
            var providerRef: ProcessCameraProvider? = null

            providerFuture.addListener({
                try {
                    val provider = providerFuture.get()
                    providerRef = provider
                    val previewUseCase = Preview.Builder().build().apply {
                        surfaceProvider = previewView.surfaceProvider
                    }
                    val imgUseCase = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .setFlashMode(flashMode)
                        .build()

                    val recorder = Recorder.Builder()
                        .setQualitySelector(QualitySelector.from(Quality.HD))
                        .build()
                    val vidUseCase = VideoCapture.withOutput(recorder)

                    val selector = if (useFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }

                    provider.unbindAll()
                    val camera = provider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        previewUseCase,
                        imgUseCase,
                        vidUseCase
                    )
                    boundCamera = camera
                    imageCapture = imgUseCase
                    videoCapture = vidUseCase
                } catch (e: Exception) {
                    Log.w(CREATE_TAG, "CameraX bind failed", e)
                }
            }, mainExecutor)

            onDispose {
                try {
                    activeRecording?.stop()
                    activeRecording = null
                    isRecording = false
                    providerRef?.unbindAll()
                } catch (_: Exception) {
                }
            }
        }
    }

    LaunchedEffect(flashMode, isVideoMode, isRecording, boundCamera) {
        imageCapture?.flashMode = flashMode
        val torchOn = (isVideoMode || isRecording) && flashMode == ImageCapture.FLASH_MODE_ON
        boundCamera?.cameraControl?.enableTorch(torchOn)
    }

    fun takePhoto() {
        val capture = imageCapture ?: run {
            viewModel.postStatusMessage("Camera is initializing...")
            return
        }
        val outFile = File(context.cacheDir, "xflox_photo_${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(outFile).build()
        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    capturedIsVideo = false
                    capturedUri = outputFileResults.savedUri ?: Uri.fromFile(outFile)
                }

                override fun onError(exception: ImageCaptureException) {
                    viewModel.postStatusMessage(
                        exception.localizedMessage ?: "Photo capture failed"
                    )
                }
            }
        )
    }

    @SuppressLint("MissingPermission")
    fun toggleVideoRecording() {
        if (isRecording) {
            activeRecording?.stop()
            activeRecording = null
            return
        }
        val vc = videoCapture ?: run {
            viewModel.postStatusMessage("Video recorder is warming up...")
            return
        }
        val outFile = File(context.cacheDir, "xflox_video_${System.currentTimeMillis()}.mp4")
        val outputOptions = FileOutputOptions.Builder(outFile).build()
        var pending = vc.output.prepareRecording(context, outputOptions)
        if (hasMicPermission) {
            pending = pending.withAudioEnabled()
        }
        isRecording = true
        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Finalize -> {
                    isRecording = false
                    activeRecording = null
                    if (!event.hasError()) {
                        capturedIsVideo = true
                        capturedUri = event.outputResults.outputUri
                    } else {
                        viewModel.postStatusMessage("Recording stopped (${event.error})")
                    }
                }
            }
        }
    }

    val currentPreviewUri = capturedUri
    if (currentPreviewUri != null) {
        CaptureReviewComposer(
            mediaUri = currentPreviewUri,
            isVideo = capturedIsVideo,
            selectedFilter = selectedFilter,
            onSelectFilter = { selectedFilter = it },
            destination = destination,
            onSelectDestination = { dest ->
                destination = dest
            },
            caption = caption,
            onCaptionChange = { caption = it.take(220) },
            isBusy = isBusy || isBakingFilter,
            onDiscard = {
                capturedUri = null
                caption = ""
            },
            onPublish = {
                scope.launch {
                    val uploadUri = if (!capturedIsVideo && selectedFilter != CameraFilterPreset.ORIGINAL) {
                        isBakingFilter = true
                        val baked = bakeColorFilterToJpeg(context, currentPreviewUri, selectedFilter)
                        isBakingFilter = false
                        baked
                    } else {
                        currentPreviewUri
                    }
                    val targetDest = if (destination == CaptureDestination.REELS && !capturedIsVideo) {
                        CaptureDestination.FEED
                    } else {
                        destination
                    }
                    when (targetDest) {
                        CaptureDestination.FEED -> {
                            viewModel.publishFeedPost(
                                mediaUri = uploadUri,
                                isVideo = capturedIsVideo,
                                caption = caption,
                                filterName = selectedFilter.displayName
                            ) {
                                capturedUri = null
                                caption = ""
                                onPublished(CaptureDestination.FEED)
                            }
                        }
                        CaptureDestination.REELS -> {
                            viewModel.uploadAndPublishReel(
                                videoUri = uploadUri,
                                caption = caption,
                                filterName = selectedFilter.displayName
                            ) {
                                capturedUri = null
                                caption = ""
                                onPublished(CaptureDestination.REELS)
                            }
                        }
                        CaptureDestination.STORY -> {
                            viewModel.publishStory(
                                mediaUri = uploadUri,
                                isVideo = capturedIsVideo,
                                caption = caption,
                                filterName = selectedFilter.displayName
                            ) {
                                capturedUri = null
                                caption = ""
                                onPublished(CaptureDestination.STORY)
                            }
                        }
                    }
                }
            }
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBgTop)
    ) {
        if (hasCameraPermission) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )
            // Translucent color-grade veil for extra richness & consistent visual filter tint on all APIs
            if (selectedFilter.overlayAlpha > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(selectedFilter.overlayTint.copy(alpha = selectedFilter.overlayAlpha))
                )
            }
        } else {
            // Sleek dark-neon fallback if camera permission has not been granted yet
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                GlassCard(modifier = Modifier.widthIn(max = 460.dp)) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Xflox Pro Camera Studio",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Allow Camera & Mic access for live filters and Reels capture, or pick photos & videos directly from your Gallery below.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = {
                                cameraPermissionLauncher.launch(
                                    arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("grant_camera_permission_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonMagenta),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Enable Camera", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Top Floating Studio HUD
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Destination Selector Pills (Feed / Reels / Story)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.Black.copy(alpha = 0.56f))
                        .border(1.dp, GlassBorderLight, RoundedCornerShape(999.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CaptureDestination.entries.forEach { dest ->
                        val active = destination == dest
                        val pillColor by animateColorAsState(
                            targetValue = if (active) NeonMagenta else Color.Transparent,
                            label = "destPill"
                        )
                        Box(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(pillColor)
                                .clickable {
                                    destination = dest
                                    if (dest == CaptureDestination.REELS) {
                                        isVideoMode = true
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("create_dest_${dest.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = {
                            flashMode = when (flashMode) {
                                ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_ON
                                ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_AUTO
                                else -> ImageCapture.FLASH_MODE_OFF
                            }
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.56f))
                            .border(1.dp, GlassBorderLight, CircleShape)
                            .testTag("camera_flash_button")
                    ) {
                        val flashIcon = when (flashMode) {
                            ImageCapture.FLASH_MODE_ON -> Icons.Rounded.FlashOn
                            ImageCapture.FLASH_MODE_AUTO -> Icons.Rounded.FlashAuto
                            else -> Icons.Rounded.FlashOff
                        }
                        Icon(
                            imageVector = flashIcon,
                            contentDescription = "Toggle flash",
                            tint = if (flashMode == ImageCapture.FLASH_MODE_OFF) Color.White else NeonOrange
                        )
                    }

                    IconButton(
                        onClick = { useFrontCamera = !useFrontCamera },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.56f))
                            .border(1.dp, GlassBorderLight, CircleShape)
                            .testTag("camera_flip_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cameraswitch,
                            contentDescription = "Flip camera",
                            tint = Color.White
                        )
                    }

                    TopProfileCrownButton(
                        onClick = onOpenProfile,
                        testTag = "top_profile_button"
                    )
                }
            }

            if (isRecording) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .border(1.dp, NeonDanger, RoundedCornerShape(999.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    val mins = recordingSeconds / 60
                    val secs = recordingSeconds % 60
                    Text(
                        text = String.format(Locale.US, "REC • %02d:%02d", mins, secs),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = NeonDanger
                    )
                }
            } else if (selectedFilter != CameraFilterPreset.ORIGINAL) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .border(1.dp, selectedFilter.glowAccent.copy(alpha = 0.8f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Filter: ${selectedFilter.displayName}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = selectedFilter.glowAccent
                    )
                }
            }
        }

        // Bottom Filter Carousel + Gallery / Shutter / Photo-Video Deck
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f), Color.Black.copy(alpha = 0.92f))
                    )
                )
                .navigationBarsPadding()
                .padding(top = 18.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FilterCarouselRow(
                selectedFilter = selectedFilter,
                onSelectFilter = { selectedFilter = it }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Gallery Picker (Zero storage permissions via Android Photo Picker)
                Surface(
                    onClick = {
                        val visualType = if (destination == CaptureDestination.REELS) {
                            ActivityResultContracts.PickVisualMedia.VideoOnly
                        } else {
                            ActivityResultContracts.PickVisualMedia.ImageAndVideo
                        }
                        galleryPicker.launch(PickVisualMediaRequest(visualType))
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("create_gallery_button"),
                    shape = RoundedCornerShape(16.dp),
                    color = GlassSurface.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = "Pick from Gallery",
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Text("Gallery", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                    }
                }

                // Pro Neon Shutter / Video Record Button
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = CircleShape,
                            ambientColor = if (isVideoMode) NeonMagenta else NeonCyan,
                            spotColor = NeonOrange
                        )
                        .clip(CircleShape)
                        .border(
                            width = 3.dp,
                            brush = Brush.linearGradient(
                                listOf(Color(0xFFFF6B00), Color(0xFFFF007F), Color(0xFF00F5FF))
                            ),
                            shape = CircleShape
                        )
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(
                            if (isRecording) NeonDanger
                            else if (isVideoMode) NeonMagenta
                            else Color.White
                        )
                        .clickable(enabled = hasCameraPermission) {
                            if (isVideoMode) toggleVideoRecording() else takePhoto()
                        }
                        .testTag("camera_shutter_button"),
                    contentAlignment = Alignment.Center
                ) {
                    if (isRecording) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Stop recording",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    } else if (isVideoMode) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = "Record video",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // Photo / Video Capture Mode Switch
                Surface(
                    onClick = {
                        if (!isRecording) {
                            isVideoMode = !isVideoMode
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("capture_mode_toggle"),
                    shape = RoundedCornerShape(16.dp),
                    color = GlassSurface.copy(alpha = 0.86f),
                    border = BorderStroke(
                        1.dp,
                        if (isVideoMode) NeonMagenta.copy(alpha = 0.75f) else NeonOrange.copy(alpha = 0.75f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isVideoMode) Icons.Rounded.Videocam else Icons.Rounded.CameraAlt,
                            contentDescription = "Switch Photo or Video mode",
                            tint = if (isVideoMode) NeonMagenta else NeonOrange,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isVideoMode) "Video" else "Photo",
                            color = TextPrimary,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterCarouselRow(
    selectedFilter: CameraFilterPreset,
    onSelectFilter: (CameraFilterPreset) -> Unit
) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(CameraFilterPreset.entries, key = { it.name }) { preset ->
            val selected = preset == selectedFilter
            Column(
                modifier = Modifier
                    .width(74.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (selected) Color.White.copy(alpha = 0.14f)
                        else Color.Black.copy(alpha = 0.42f)
                    )
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) preset.glowAccent else GlassBorderLight,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clickable { onSelectFilter(preset) }
                    .padding(vertical = 8.dp, horizontal = 4.dp)
                    .testTag("filter_chip_${preset.name}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    preset.glowAccent,
                                    if (preset.overlayTint == Color.Transparent) Color(0xFF7C3AED) else preset.overlayTint,
                                    Color(0xFF161326)
                                )
                            )
                        )
                        .border(1.2.dp, Color.White.copy(alpha = if (selected) 0.85f else 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = preset.displayName,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (selected) preset.glowAccent else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun CaptureReviewComposer(
    mediaUri: Uri,
    isVideo: Boolean,
    selectedFilter: CameraFilterPreset,
    onSelectFilter: (CameraFilterPreset) -> Unit,
    destination: CaptureDestination,
    onSelectDestination: (CaptureDestination) -> Unit,
    caption: String,
    onCaptionChange: (String) -> Unit,
    isBusy: Boolean,
    onDiscard: () -> Unit,
    onPublish: () -> Unit
) {
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CosmicBgTop)
    ) {
        if (isVideo) {
            val player = remember(mediaUri) {
                ExoPlayer.Builder(context).build().apply {
                    repeatMode = Player.REPEAT_MODE_ONE
                    setMediaItem(MediaItem.fromUri(mediaUri))
                    prepare()
                    playWhenReady = true
                }
            }
            DisposableEffect(player) {
                onDispose { player.release() }
            }
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        this.player = player
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    }
                }
            )
            if (selectedFilter.overlayAlpha > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(selectedFilter.overlayTint.copy(alpha = selectedFilter.overlayAlpha))
                )
            }
        } else {
            AsyncImage(
                model = mediaUri,
                contentDescription = "Captured preview",
                contentScale = ContentScale.Crop,
                colorFilter = selectedFilter.toComposeColorFilter(),
                modifier = Modifier.fillMaxSize()
            )
            if (selectedFilter.overlayAlpha > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(selectedFilter.overlayTint.copy(alpha = selectedFilter.overlayAlpha))
                )
            }
        }

        // Top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onDiscard,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("review_discard_button"),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, GlassBorderLight),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.Black.copy(alpha = 0.58f)
                )
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.size(6.dp))
                Text("Retake", color = Color.White)
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.62f))
                    .border(1.dp, selectedFilter.glowAccent, RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = selectedFilter.displayName,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = selectedFilter.glowAccent
                )
            }
        }

        // Bottom Filter Tweak + Destination + Caption + Publish Deck
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.86f), Color.Black.copy(alpha = 0.96f))
                    )
                )
                .navigationBarsPadding()
                .padding(top = 16.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FilterCarouselRow(
                selectedFilter = selectedFilter,
                onSelectFilter = onSelectFilter
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CaptureDestination.entries.forEach { dest ->
                    val enabledForMedia = dest != CaptureDestination.REELS || isVideo
                    val selected = destination == dest && enabledForMedia
                    OutlinedButton(
                        enabled = enabledForMedia,
                        onClick = { onSelectDestination(dest) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("review_dest_${dest.name.lowercase()}"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.2.dp,
                            if (selected) NeonCyan else GlassBorderLight
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (selected) NeonCyan.copy(alpha = 0.18f) else GlassSurface.copy(alpha = 0.6f)
                        )
                    ) {
                        Text(
                            text = dest.label,
                            color = if (selected) NeonCyan else TextSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            OutlinedTextField(
                value = caption,
                onValueChange = onCaptionChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("create_caption_input"),
                placeholder = { Text("Write a caption for ${destination.label}...", color = TextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeonMagenta,
                    unfocusedBorderColor = GlassBorderLight,
                    focusedContainerColor = GlassSurface.copy(alpha = 0.8f),
                    unfocusedContainerColor = GlassSurface.copy(alpha = 0.6f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            Button(
                enabled = !isBusy,
                onClick = onPublish,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .heightIn(min = 54.dp)
                    .testTag("publish_creation_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .background(XfloxPrimaryButtonGradient, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = Color.White)
                            val targetLabel = if (destination == CaptureDestination.REELS && !isVideo) {
                                "Feed"
                            } else {
                                destination.label
                            }
                            Text(
                                text = "Publish to $targetLabel",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
