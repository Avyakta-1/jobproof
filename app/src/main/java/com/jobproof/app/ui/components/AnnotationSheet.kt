package com.jobproof.app.ui.components

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.jobproof.app.data.FormatUtils
import com.jobproof.app.data.PhotoItem
import com.jobproof.app.data.PhotoStorage
import com.jobproof.app.data.PhotoTag
import com.jobproof.app.ui.theme.JPTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min

private data class DrawStroke(
  val points: List<Offset>,
  val color: Color
)

@Composable
fun PhotoDetailEditorOverlay(
  photo: PhotoItem,
  rooms: List<String>,
  photoStorage: PhotoStorage,
  onSave: (updated: PhotoItem, editedBitmap: Bitmap?) -> Unit,
  onDelete: () -> Unit,
  onDismiss: () -> Unit
) {
  val colors = JPTheme.colors
  val scope = rememberCoroutineScope()

  var fullBitmap by remember(photo.id) { mutableStateOf<Bitmap?>(null) }
  var caption by remember(photo.id) { mutableStateOf(photo.caption) }
  var selectedTag by remember(photo.id) { mutableStateOf(photo.tag) }
  var selectedRoom by remember(photo.id) { mutableStateOf(photo.room) }
  var drawMode by remember { mutableStateOf(false) }
  var drawColor by remember { mutableStateOf(Color(0xFFFF3B30)) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var isSaving by remember { mutableStateOf(false) }
  var canvasSize by remember { mutableStateOf(IntSize.Zero) }

  val strokes = remember(photo.id) { mutableStateListOf<DrawStroke>() }
  var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }

  LaunchedEffect(photo.id) {
    fullBitmap = withContext(Dispatchers.IO) {
      photoStorage.loadFullBitmap(photo.filePath, maxEdge = 1600)
    }
  }

  Surface(
    modifier = Modifier.fillMaxSize(),
    color = Color(0xFF0A0A0C)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .imePadding()
    ) {
      // Top bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(onClick = onDismiss) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = selectedRoom,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White
          )
          Text(
            text = FormatUtils.dateTimeStamp(photo.capturedAt),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.65f)
          )
        }
        IconButton(onClick = { showDeleteConfirm = true }) {
          Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = Color(0xFFFF453A))
        }
        Spacer(modifier = Modifier.width(4.dp))
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(colors.accent)
            .clickable(enabled = !isSaving) {
              isSaving = true
              scope.launch {
                val base = fullBitmap
                val merged = if (strokes.isNotEmpty() && base != null && canvasSize.width > 0 && canvasSize.height > 0) {
                  withContext(Dispatchers.Default) {
                    renderStrokesOntoBitmap(base, strokes.toList(), canvasSize)
                  }
                } else null
                onSave(
                  photo.copy(
                    caption = caption.trim(),
                    tag = selectedTag,
                    room = selectedRoom
                  ),
                  merged
                )
              }
            }
            .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Save", style = MaterialTheme.typography.labelLarge, color = Color.White)
          }
        }
        Spacer(modifier = Modifier.width(8.dp))
      }

      // Photo + Finger Draw Surface
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
      ) {
        val bmp = fullBitmap
        if (bmp != null) {
          val ratio = bmp.width.toFloat() / bmp.height.toFloat()
          Box(
            modifier = Modifier
              .fillMaxSize()
              .onSizeChanged { canvasSize = it }
              .then(
                if (drawMode) {
                  Modifier.pointerInput(drawColor) {
                    detectDragGestures(
                      onDragStart = { start -> activePoints = listOf(start) },
                      onDrag = { change, _ ->
                        change.consume()
                        activePoints = activePoints + change.position
                      },
                      onDragEnd = {
                        if (activePoints.size > 1) {
                          strokes.add(DrawStroke(activePoints, drawColor))
                        }
                        activePoints = emptyList()
                      },
                      onDragCancel = { activePoints = emptyList() }
                    )
                  }
                } else Modifier
              ),
            contentAlignment = Alignment.Center
          ) {
            Image(
              bitmap = bmp.asImageBitmap(),
              contentDescription = photo.caption,
              modifier = Modifier.fillMaxSize()
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
              fun drawPathFor(pts: List<Offset>, color: Color) {
                if (pts.size < 2) return
                val path = Path().apply {
                  moveTo(pts.first().x, pts.first().y)
                  pts.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(
                  path = path,
                  color = color,
                  style = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
              }
              strokes.forEach { drawPathFor(it.points, it.color) }
              drawPathFor(activePoints, drawColor)
            }
          }
          // Keep lint quiet if ratio unused
          if (ratio < 0f) Spacer(Modifier.size(0.dp))
        }
      }

      // Bottom inspector card
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = Color(0xFF1C1C1E)
      ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
          // Markup controls row
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            Box(
              modifier = Modifier
                .clip(CircleShape)
                .background(if (drawMode) colors.accent else Color(0xFF2C2C2E))
                .clickable { drawMode = !drawMode }
                .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Brush, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (drawMode) "Drawing On" else "Mark Up Photo",
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White
                )
              }
            }
            if (drawMode) {
              listOf(Color(0xFFFF3B30), Color(0xFFFFCC00), Color(0xFF34C759)).forEach { swatch ->
                Box(
                  modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(swatch)
                    .clickable { drawColor = swatch }
                    .then(
                      if (drawColor == swatch) Modifier.padding(2.dp) else Modifier
                    )
                ) {
                  if (drawColor == swatch) {
                    Box(
                      modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Color.Transparent)
                        .padding(4.dp)
                    ) {
                      Icon(Icons.Rounded.Check, null, tint = Color.Black.copy(alpha = 0.7f))
                    }
                  }
                }
              }
            }
            Spacer(modifier = Modifier.weight(1f))
            if (strokes.isNotEmpty()) {
              IconButton(onClick = { strokes.removeAt(strokes.lastIndex) }) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo stroke", tint = Color.White)
              }
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          // Tag chips
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            PhotoTag.entries.forEach { tag ->
              val active = selectedTag == tag
              val tagColor = tagColorFor(tag, colors)
              Box(
                modifier = Modifier
                  .clip(CircleShape)
                  .background(if (active) tagColor else Color(0xFF2C2C2E))
                  .clickable { selectedTag = tag }
                  .padding(horizontal = 14.dp, vertical = 7.dp)
              ) {
                Text(
                  text = tag.label,
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                  color = Color.White
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(10.dp))

          // Room chips
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            rooms.forEach { room ->
              val active = selectedRoom == room
              Box(
                modifier = Modifier
                  .clip(CircleShape)
                  .background(if (active) colors.accent else Color(0xFF2C2C2E))
                  .clickable { selectedRoom = room }
                  .padding(horizontal = 12.dp, vertical = 6.dp)
              ) {
                Text(
                  text = room,
                  style = MaterialTheme.typography.labelSmall,
                  color = if (active) Color.White else Color.White.copy(alpha = 0.78f)
                )
              }
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          OutlinedTextField(
            value = caption,
            onValueChange = { caption = it },
            placeholder = { Text("Add a short note (e.g., Scratched sink fixed)") },
            singleLine = false,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedTextColor = Color.White,
              unfocusedTextColor = Color.White,
              focusedContainerColor = Color(0xFF2C2C2E),
              unfocusedContainerColor = Color(0xFF2C2C2E),
              focusedBorderColor = colors.accent,
              unfocusedBorderColor = Color.Transparent,
              focusedPlaceholderColor = Color.White.copy(alpha = 0.45f),
              unfocusedPlaceholderColor = Color.White.copy(alpha = 0.45f)
            )
          )
        }
      }
    }
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      title = { Text("Delete Photo?") },
      text = { Text("This photo will be removed from this job on your phone.") },
      confirmButton = {
        TextButton(onClick = {
          showDeleteConfirm = false
          onDelete()
        }) {
          Text("Delete", color = Color(0xFFFF453A))
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
      }
    )
  }
}

private fun renderStrokesOntoBitmap(
  base: Bitmap,
  strokes: List<DrawStroke>,
  viewSize: IntSize
): Bitmap {
  val copy = base.copy(Bitmap.Config.ARGB_8888, true)
  val canvas = android.graphics.Canvas(copy)

  val scale = min(
    viewSize.width.toFloat() / copy.width.toFloat(),
    viewSize.height.toFloat() / copy.height.toFloat()
  )
  val drawnW = copy.width * scale
  val drawnH = copy.height * scale
  val offsetX = (viewSize.width - drawnW) / 2f
  val offsetY = (viewSize.height - drawnH) / 2f

  strokes.forEach { stroke ->
    if (stroke.points.size < 2) return@forEach
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = stroke.color.toArgb()
      style = Paint.Style.STROKE
      strokeWidth = 9f / scale
      strokeCap = Paint.Cap.ROUND
      strokeJoin = Paint.Join.ROUND
    }
    val path = android.graphics.Path()
    val p0 = stroke.points.first()
    path.moveTo((p0.x - offsetX) / scale, (p0.y - offsetY) / scale)
    stroke.points.drop(1).forEach { pt ->
      path.lineTo((pt.x - offsetX) / scale, (pt.y - offsetY) / scale)
    }
    canvas.drawPath(path, paint)
  }
  return copy
}
