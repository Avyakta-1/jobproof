package com.jobproof.app.ui.components

import android.graphics.Bitmap
import android.view.MotionEvent
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jobproof.app.data.PhotoItem
import com.jobproof.app.data.PhotoStorage
import com.jobproof.app.data.PhotoTag
import com.jobproof.app.ui.theme.JPTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Apple-inspired offline CameraX viewfinder with an optional translucent
 * "Ghost" Before-photo overlay so After shots match the exact same angle.
 */
@Composable
fun GhostCameraScreen(
  room: String,
  tag: PhotoTag,
  ghostPhoto: PhotoItem?,
  photoStorage: PhotoStorage,
  onPhotoCaptured: (File) -> Unit,
  onUseSystemCamera: () -> Unit,
  onError: (String) -> Unit,
  onDismiss: () -> Unit
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val colors = JPTheme.colors

  var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
  var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_AUTO) }
  var showGrid by remember { mutableStateOf(true) }
  var showGhost by remember(ghostPhoto?.id) { mutableStateOf(ghostPhoto != null) }
  var ghostOpacity by remember { mutableFloatStateOf(0.38f) }
  var isCapturing by remember { mutableStateOf(false) }
  var flashPulse by remember { mutableStateOf(false) }
  var ghostBitmap by remember(ghostPhoto?.id) { mutableStateOf<Bitmap?>(null) }

  val imageCapture = remember {
    ImageCapture.Builder()
      .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
      .setFlashMode(ImageCapture.FLASH_MODE_AUTO)
      .build()
  }

  val previewView = remember {
    PreviewView(context).apply {
      scaleType = PreviewView.ScaleType.FILL_CENTER
      implementationMode = PreviewView.ImplementationMode.COMPATIBLE
    }
  }

  LaunchedEffect(ghostPhoto?.id) {
    ghostBitmap = ghostPhoto?.let { ref ->
      withContext(Dispatchers.IO) {
        photoStorage.loadFullBitmap(ref.filePath, maxEdge = 1280)
      }
    }
  }

  LaunchedEffect(flashMode) {
    imageCapture.flashMode = flashMode
  }

  DisposableEffect(lensFacing, lifecycleOwner) {
    val providerFuture = ProcessCameraProvider.getInstance(context)
    val mainExecutor = ContextCompat.getMainExecutor(context)
    var cameraProviderRef: ProcessCameraProvider? = null

    providerFuture.addListener({
      try {
        val provider = providerFuture.get()
        cameraProviderRef = provider
        val preview = Preview.Builder().build().also {
          it.surfaceProvider = previewView.surfaceProvider
        }
        val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
        provider.unbindAll()
        val camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)

        // Tap-to-focus like Apple Camera
        previewView.setOnTouchListener { v, event ->
          if (event.action == MotionEvent.ACTION_UP) {
            val factory = previewView.meteringPointFactory
            val point = factory.createPoint(event.x, event.y)
            val action = FocusMeteringAction.Builder(point).build()
            runCatching { camera.cameraControl.startFocusAndMetering(action) }
            v.performClick()
          }
          true
        }
      } catch (_: Exception) {
        onError("Camera unavailable — opening system camera instead.")
        onUseSystemCamera()
      }
    }, mainExecutor)

    onDispose {
      runCatching { cameraProviderRef?.unbindAll() }
    }
  }

  val shutterScale by animateFloatAsState(
    targetValue = if (isCapturing) 0.88f else 1f,
    animationSpec = tween(100),
    label = "shutterScale"
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color.Black)
  ) {
    // Live camera feed
    AndroidView(
      factory = { previewView },
      modifier = Modifier.fillMaxSize()
    )

    // Translucent Ghost "Before" photo overlay for exact angle matching
    val refBmp = ghostBitmap
    if (showGhost && refBmp != null && !refBmp.isRecycled) {
      Image(
        bitmap = refBmp.asImageBitmap(),
        contentDescription = "Before reference overlay",
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxSize()
          .alpha(ghostOpacity)
      )
    }

    // Subtle 3x3 Rule-of-Thirds alignment grid
    if (showGrid) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val gridColor = Color.White.copy(alpha = 0.28f)
        val w = size.width
        val h = size.height
        drawLine(gridColor, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = 1f)
        drawLine(gridColor, Offset(2f * w / 3f, 0f), Offset(2f * w / 3f, h), strokeWidth = 1f)
        drawLine(gridColor, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 1f)
        drawLine(gridColor, Offset(0f, 2f * h / 3f), Offset(w, 2f * h / 3f), strokeWidth = 1f)
      }
    }

    // Brief white shutter flash
    AnimatedVisibility(
      visible = flashPulse,
      enter = fadeIn(tween(40)),
      exit = fadeOut(tween(150))
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color.White.copy(alpha = 0.72f))
      )
    }

    // Top Glass Bar
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent))
        )
        .statusBarsPadding()
        .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        IconButton(onClick = onDismiss) {
          Icon(Icons.Rounded.Close, contentDescription = "Close camera", tint = Color.White)
        }

        // Room + Tag badge
        Surface(
          shape = CircleShape,
          color = Color.Black.copy(alpha = 0.52f)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
          ) {
            Text(
              text = room,
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = Color.White
            )
            TagPill(text = tag.shortLabel, color = tagColorFor(tag, colors))
          }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = {
            flashMode = when (flashMode) {
              ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
              ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
              else -> ImageCapture.FLASH_MODE_AUTO
            }
          }) {
            val icon = when (flashMode) {
              ImageCapture.FLASH_MODE_ON -> Icons.Rounded.FlashOn
              ImageCapture.FLASH_MODE_OFF -> Icons.Rounded.FlashOff
              else -> Icons.Rounded.FlashAuto
            }
            Icon(icon, contentDescription = "Flash mode", tint = Color.White)
          }
          IconButton(onClick = onUseSystemCamera) {
            Icon(
              Icons.AutoMirrored.Rounded.OpenInNew,
              contentDescription = "Use system camera",
              tint = Color.White.copy(alpha = 0.85f),
              modifier = Modifier.size(20.dp)
            )
          }
        }
      }
    }

    // Bottom Controls Dock
    Column(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .background(
          Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)))
        )
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 18.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      // Ghost Overlay Opacity Bar (only shown when a Before photo exists!)
      if (refBmp != null) {
        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color.Black.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Row(
              modifier = Modifier
                .clip(CircleShape)
                .background(if (showGhost) colors.accent else Color.White.copy(alpha = 0.16f))
                .clickable {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  showGhost = !showGhost
                }
                .padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(Icons.Rounded.Layers, null, tint = Color.White, modifier = Modifier.size(15.dp))
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = if (showGhost) "Ghost On" else "Ghost Off",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White
              )
            }
            Slider(
              value = ghostOpacity,
              onValueChange = {
                ghostOpacity = it
                if (!showGhost && it > 0.05f) showGhost = true
              },
              valueRange = 0.08f..0.75f,
              modifier = Modifier.weight(1f),
              colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = colors.accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
              )
            )
            Text(
              text = "${(ghostOpacity * 100).toInt()}%",
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
              color = Color.White.copy(alpha = 0.85f),
              modifier = Modifier.width(34.dp)
            )
          }
        }
        Spacer(modifier = Modifier.height(16.dp))
      }

      // Main Shutter Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
      ) {
        // Grid Toggle
        Surface(
          modifier = Modifier.size(48.dp),
          shape = CircleShape,
          color = if (showGrid) colors.accent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.16f),
          onClick = { showGrid = !showGrid }
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.GridOn, contentDescription = "Toggle grid", tint = Color.White, modifier = Modifier.size(21.dp))
          }
        }

        // Apple-style Shutter Ring
        Box(
          modifier = Modifier
            .size(78.dp)
            .scale(shutterScale)
            .border(4.dp, Color.White, CircleShape)
            .padding(6.dp)
            .clip(CircleShape)
            .background(Color.White)
            .clickable(enabled = !isCapturing) {
              isCapturing = true
              haptic.performHapticFeedback(HapticFeedbackType.LongPress)
              val outFile = photoStorage.createTempCameraFile()
              val outOpts = ImageCapture.OutputFileOptions.Builder(outFile).build()
              imageCapture.takePicture(
                outOpts,
                ContextCompat.getMainExecutor(context),
                object : ImageCapture.OnImageSavedCallback {
                  override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    scope.launch {
                      flashPulse = true
                      delay(120)
                      flashPulse = false
                      isCapturing = false
                      onPhotoCaptured(outFile)
                    }
                  }

                  override fun onError(exception: ImageCaptureException) {
                    outFile.delete()
                    isCapturing = false
                    onError("Could not take photo. Please try again.")
                  }
                }
              )
            },
          contentAlignment = Alignment.Center
        ) {
          if (isCapturing) {
            CircularProgressIndicator(
              color = Color.Black,
              strokeWidth = 2.5.dp,
              modifier = Modifier.size(24.dp)
            )
          }
        }

        // Flip Camera
        Surface(
          modifier = Modifier.size(48.dp),
          shape = CircleShape,
          color = Color.White.copy(alpha = 0.16f),
          onClick = {
            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
              CameraSelector.LENS_FACING_FRONT
            } else {
              CameraSelector.LENS_FACING_BACK
            }
          }
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Cameraswitch, contentDescription = "Switch camera", tint = Color.White, modifier = Modifier.size(22.dp))
          }
        }
      }
    }
  }
}
