package com.jobproof.app.ui.components

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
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
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private enum class MarkupTool(val label: String, val icon: ImageVector) {
  NONE("View", Icons.Rounded.Brush),
  PEN("Pen", Icons.Rounded.Brush),
  ARROW("Arrow", Icons.Rounded.NorthEast),
  CIRCLE("Circle", Icons.Rounded.RadioButtonUnchecked),
  BLUR("Blur", Icons.Rounded.BlurOn)
}

private data class MarkupOp(
  val tool: MarkupTool,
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
  var activeTool by remember { mutableStateOf(MarkupTool.NONE) }
  var drawColor by remember { mutableStateOf(Color(0xFFFF3B30)) }
  var showDeleteConfirm by remember { mutableStateOf(false) }
  var isSaving by remember { mutableStateOf(false) }
  var canvasSize by remember { mutableStateOf(IntSize.Zero) }

  val ops = remember(photo.id) { mutableStateListOf<MarkupOp>() }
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
      // Top Bar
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
        if (ops.isNotEmpty()) {
          IconButton(onClick = { ops.removeAt(ops.lastIndex) }) {
            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = Color.White)
          }
        }
        IconButton(onClick = { showDeleteConfirm = true }) {
          Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = Color(0xFFFF453A))
        }
        Box(
          modifier = Modifier
            .clip(CircleShape)
            .background(colors.accent)
            .clickable(enabled = !isSaving) {
              isSaving = true
              scope.launch {
                val base = fullBitmap
                val merged = if (ops.isNotEmpty() && base != null && canvasSize.width > 0 && canvasSize.height > 0) {
                  withContext(Dispatchers.Default) {
                    renderMarkupOntoBitmap(base, ops.toList(), canvasSize)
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
            .padding(horizontal = 15.dp, vertical = 8.dp)
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Save", style = MaterialTheme.typography.labelLarge, color = Color.White)
          }
        }
        Spacer(modifier = Modifier.width(8.dp))
      }

      // Photo + Interactive Markup Canvas
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
      ) {
        val bmp = fullBitmap
        if (bmp != null) {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .onSizeChanged { canvasSize = it }
              .then(
                if (activeTool != MarkupTool.NONE) {
                  Modifier.pointerInput(activeTool, drawColor) {
                    detectDragGestures(
                      onDragStart = { start -> activePoints = listOf(start) },
                      onDrag = { change, _ ->
                        change.consume()
                        activePoints = when (activeTool) {
                          MarkupTool.ARROW, MarkupTool.CIRCLE, MarkupTool.BLUR ->
                            listOf(activePoints.firstOrNull() ?: change.position, change.position)
                          else -> activePoints + change.position
                        }
                      },
                      onDragEnd = {
                        if (activePoints.size >= 2) {
                          ops.add(MarkupOp(activeTool, activePoints, drawColor))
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
              ops.forEach { drawMarkupPreview(it) }
              if (activePoints.size >= 2 && activeTool != MarkupTool.NONE) {
                drawMarkupPreview(MarkupOp(activeTool, activePoints, drawColor))
              }
            }
          }
        }
      }

      // Bottom Inspector Card
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = Color(0xFF1C1C1E)
      ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
          // Tools Row: Pen / Arrow / Circle / Blur
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            listOf(MarkupTool.PEN, MarkupTool.ARROW, MarkupTool.CIRCLE, MarkupTool.BLUR).forEach { tool ->
              val selected = activeTool == tool
              Box(
                modifier = Modifier
                  .clip(CircleShape)
                  .background(if (selected) colors.accent else Color(0xFF2C2C2E))
                  .clickable { activeTool = if (selected) MarkupTool.NONE else tool }
                  .padding(horizontal = 12.dp, vertical = 8.dp)
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(tool.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                  Spacer(modifier = Modifier.width(5.dp))
                  Text(
                    text = tool.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                  )
                }
              }
            }
          }

          if (activeTool != MarkupTool.NONE && activeTool != MarkupTool.BLUR) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              Text(
                text = "Color",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.6f)
              )
              listOf(Color(0xFFFF3B30), Color(0xFFFFCC00), Color(0xFF34C759), Color(0xFF0A84FF)).forEach { swatch ->
                Box(
                  modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(swatch)
                    .then(
                      if (drawColor == swatch) Modifier.border(2.dp, Color.White, CircleShape)
                      else Modifier
                    )
                    .clickable { drawColor = swatch }
                )
              }
            }
          } else if (activeTool == MarkupTool.BLUR) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "Drag a box over a face or license plate to hide it permanently.",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.65f)
            )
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

private fun DrawScope.drawMarkupPreview(op: MarkupOp) {
  val pts = op.points
  if (pts.size < 2) return
  when (op.tool) {
    MarkupTool.PEN -> {
      val path = Path().apply {
        moveTo(pts.first().x, pts.first().y)
        pts.drop(1).forEach { lineTo(it.x, it.y) }
      }
      drawPath(
        path = path,
        color = op.color,
        style = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
      )
    }
    MarkupTool.ARROW -> {
      val start = pts.first()
      val end = pts.last()
      drawLine(op.color, start, end, strokeWidth = 10f, cap = StrokeCap.Round)
      val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
      val headLen = 36f
      val left = Offset(
        (end.x - headLen * cos(angle - Math.PI / 6)).toFloat(),
        (end.y - headLen * sin(angle - Math.PI / 6)).toFloat()
      )
      val right = Offset(
        (end.x - headLen * cos(angle + Math.PI / 6)).toFloat(),
        (end.y - headLen * sin(angle + Math.PI / 6)).toFloat()
      )
      drawLine(op.color, end, left, strokeWidth = 10f, cap = StrokeCap.Round)
      drawLine(op.color, end, right, strokeWidth = 10f, cap = StrokeCap.Round)
    }
    MarkupTool.CIRCLE -> {
      val start = pts.first()
      val end = pts.last()
      val left = min(start.x, end.x)
      val top = min(start.y, end.y)
      val w = abs(end.x - start.x)
      val h = abs(end.y - start.y)
      drawOval(
        color = op.color,
        topLeft = Offset(left, top),
        size = Size(w, h),
        style = Stroke(width = 9f)
      )
    }
    MarkupTool.BLUR -> {
      val start = pts.first()
      val end = pts.last()
      val left = min(start.x, end.x)
      val top = min(start.y, end.y)
      val w = abs(end.x - start.x)
      val h = abs(end.y - start.y)
      drawRect(
        color = Color.Black.copy(alpha = 0.45f),
        topLeft = Offset(left, top),
        size = Size(w, h)
      )
      drawRect(
        color = Color.White.copy(alpha = 0.9f),
        topLeft = Offset(left, top),
        size = Size(w, h),
        style = Stroke(width = 3f)
      )
    }
    MarkupTool.NONE -> Unit
  }
}

private fun renderMarkupOntoBitmap(
  base: Bitmap,
  ops: List<MarkupOp>,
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

  fun toImgX(vx: Float) = ((vx - offsetX) / scale).coerceIn(0f, copy.width.toFloat())
  fun toImgY(vy: Float) = ((vy - offsetY) / scale).coerceIn(0f, copy.height.toFloat())

  ops.forEach { op ->
    if (op.points.size < 2) return@forEach
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = op.color.toArgb()
      style = Paint.Style.STROKE
      strokeWidth = 9f / scale
      strokeCap = Paint.Cap.ROUND
      strokeJoin = Paint.Join.ROUND
    }
    when (op.tool) {
      MarkupTool.PEN -> {
        val path = android.graphics.Path()
        val p0 = op.points.first()
        path.moveTo(toImgX(p0.x), toImgY(p0.y))
        op.points.drop(1).forEach { pt -> path.lineTo(toImgX(pt.x), toImgY(pt.y)) }
        canvas.drawPath(path, paint)
      }
      MarkupTool.ARROW -> {
        val sx = toImgX(op.points.first().x)
        val sy = toImgY(op.points.first().y)
        val ex = toImgX(op.points.last().x)
        val ey = toImgY(op.points.last().y)
        canvas.drawLine(sx, sy, ex, ey, paint)
        val angle = atan2((ey - sy).toDouble(), (ex - sx).toDouble())
        val headLen = 36f / scale
        canvas.drawLine(
          ex, ey,
          (ex - headLen * cos(angle - Math.PI / 6)).toFloat(),
          (ey - headLen * sin(angle - Math.PI / 6)).toFloat(),
          paint
        )
        canvas.drawLine(
          ex, ey,
          (ex - headLen * cos(angle + Math.PI / 6)).toFloat(),
          (ey - headLen * sin(angle + Math.PI / 6)).toFloat(),
          paint
        )
      }
      MarkupTool.CIRCLE -> {
        val l = min(toImgX(op.points.first().x), toImgX(op.points.last().x))
        val t = min(toImgY(op.points.first().y), toImgY(op.points.last().y))
        val r = max(toImgX(op.points.first().x), toImgX(op.points.last().x))
        val b = max(toImgY(op.points.first().y), toImgY(op.points.last().y))
        canvas.drawOval(l, t, r, b, paint)
      }
      MarkupTool.BLUR -> {
        val l = min(toImgX(op.points.first().x), toImgX(op.points.last().x)).toInt()
        val t = min(toImgY(op.points.first().y), toImgY(op.points.last().y)).toInt()
        val r = max(toImgX(op.points.first().x), toImgX(op.points.last().x)).toInt()
        val b = max(toImgY(op.points.first().y), toImgY(op.points.last().y)).toInt()
        val w = (r - l).coerceAtLeast(1)
        val h = (b - t).coerceAtLeast(1)
        if (w >= 4 && h >= 4) {
          val region = Bitmap.createBitmap(copy, l.coerceIn(0, copy.width - 1), t.coerceIn(0, copy.height - 1), min(w, copy.width - l.coerceIn(0, copy.width - 1)), min(h, copy.height - t.coerceIn(0, copy.height - 1)))
          val pixelW = max(3, region.width / 22)
          val pixelH = max(3, region.height / 22)
          val tiny = Bitmap.createScaledBitmap(region, pixelW, pixelH, true)
          val pixelated = Bitmap.createScaledBitmap(tiny, region.width, region.height, false)
          val noFilter = Paint().apply { isFilterBitmap = false }
          canvas.drawBitmap(pixelated, Rect(0, 0, pixelated.width, pixelated.height), Rect(l, t, l + region.width, t + region.height), noFilter)
          pixelated.recycle()
          tiny.recycle()
          region.recycle()
        }
      }
      MarkupTool.NONE -> Unit
    }
  }
  return copy
}
