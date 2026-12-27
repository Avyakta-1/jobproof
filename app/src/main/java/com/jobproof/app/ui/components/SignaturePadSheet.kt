package com.jobproof.app.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.jobproof.app.ui.theme.JPTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignaturePadSheet(
  title: String,
  initialName: String,
  nameLabel: String,
  onDismiss: () -> Unit,
  onSave: (signerName: String, bitmap: Bitmap) -> Unit,
  onClearExisting: (() -> Unit)? = null
) {
  val colors = JPTheme.colors
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var signerName by remember { mutableStateOf(initialName) }
  val strokes = remember { mutableStateListOf<List<Offset>>() }
  var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }
  var padSize by remember { mutableStateOf(IntSize.Zero) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = colors.background,
    dragHandle = {
      Box(
        modifier = Modifier
          .padding(top = 10.dp, bottom = 6.dp)
          .width(38.dp)
          .height(5.dp)
          .clip(CircleShape)
          .background(colors.labelTertiary.copy(alpha = 0.45f))
      )
    }
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.headlineMedium,
          color = colors.labelPrimary
        )
        Text(
          text = "Cancel",
          style = MaterialTheme.typography.labelLarge,
          color = colors.accent,
          modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onDismiss)
            .padding(horizontal = 8.dp, vertical = 6.dp)
        )
      }

      Spacer(modifier = Modifier.height(14.dp))

      OutlinedTextField(
        value = signerName,
        onValueChange = { signerName = it },
        label = { Text(nameLabel) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedTextColor = colors.labelPrimary,
          unfocusedTextColor = colors.labelPrimary,
          focusedContainerColor = colors.surface,
          unfocusedContainerColor = colors.surface,
          focusedBorderColor = colors.accent,
          unfocusedBorderColor = colors.separator
        ),
        modifier = Modifier.fillMaxWidth()
      )

      Spacer(modifier = Modifier.height(14.dp))

      // Crisp white paper canvas for clean PDF signatures
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .height(210.dp),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(0.8.dp, colors.separator)
      ) {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { padSize = it }
            .pointerInput(Unit) {
              detectDragGestures(
                onDragStart = { start -> currentStroke = listOf(start) },
                onDrag = { change, _ ->
                  change.consume()
                  currentStroke = currentStroke + change.position
                },
                onDragEnd = {
                  if (currentStroke.size > 1) strokes.add(currentStroke)
                  currentStroke = emptyList()
                },
                onDragCancel = { currentStroke = emptyList() }
              )
            }
        ) {
          if (strokes.isEmpty() && currentStroke.isEmpty()) {
            Text(
              text = "Sign here with your finger",
              style = MaterialTheme.typography.bodyLarge,
              color = Color(0xFFB5B5BC),
              modifier = Modifier.align(Alignment.Center)
            )
          }

          // Subtle baseline
          Box(
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .fillMaxWidth()
              .padding(horizontal = 24.dp, vertical = 42.dp)
              .height(1.dp)
              .background(Color(0xFFE5E5EA))
          )

          Canvas(modifier = Modifier.fillMaxSize()) {
            fun drawLine(pts: List<Offset>) {
              if (pts.size < 2) return
              val path = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                pts.drop(1).forEach { lineTo(it.x, it.y) }
              }
              drawPath(
                path = path,
                color = Color(0xFF111114),
                style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
              )
            }
            strokes.forEach { drawLine(it) }
            drawLine(currentStroke)
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
          Text(
            text = "Clear",
            style = MaterialTheme.typography.labelLarge,
            color = if (strokes.isNotEmpty()) colors.destructive else colors.labelTertiary,
            modifier = Modifier
              .clickable(enabled = strokes.isNotEmpty()) { strokes.clear() }
              .padding(vertical = 4.dp)
          )
          if (onClearExisting != null) {
            Text(
              text = "Remove Saved",
              style = MaterialTheme.typography.labelLarge,
              color = colors.destructive,
              modifier = Modifier
                .clickable(onClick = onClearExisting)
                .padding(vertical = 4.dp)
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))

      val canSave = strokes.isNotEmpty() && padSize.width > 0 && padSize.height > 0
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp),
        shape = CircleShape,
        color = if (canSave) colors.accent else colors.surfaceSubtle,
        onClick = {
          if (!canSave) return@Surface
          val bmp = renderSignatureBitmap(strokes.toList(), padSize)
          onSave(signerName.trim(), bmp)
        }
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = "Save Signature",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (canSave) Color.White else colors.labelTertiary
          )
        }
      }
    }
  }
}

private fun renderSignatureBitmap(strokes: List<List<Offset>>, size: IntSize): Bitmap {
  val outW = 900
  val outH = (outW.toFloat() * size.height.toFloat() / size.width.toFloat()).toInt().coerceAtLeast(240)
  val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
  val canvas = android.graphics.Canvas(bmp)
  canvas.drawColor(AndroidColor.TRANSPARENT)

  val sx = outW.toFloat() / size.width.toFloat()
  val sy = outH.toFloat() / size.height.toFloat()

  val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    color = AndroidColor.rgb(17, 17, 20)
    style = Paint.Style.STROKE
    strokeWidth = 7f * sx
    strokeCap = Paint.Cap.ROUND
    strokeJoin = Paint.Join.ROUND
  }

  strokes.forEach { pts ->
    if (pts.size < 2) return@forEach
    val path = android.graphics.Path()
    path.moveTo(pts.first().x * sx, pts.first().y * sy)
    pts.drop(1).forEach { path.lineTo(it.x * sx, it.y * sy) }
    canvas.drawPath(path, paint)
  }
  return bmp
}
