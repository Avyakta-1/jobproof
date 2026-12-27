package com.jobproof.app.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import java.io.File
import java.io.FileOutputStream

/**
 * Renders a crisp side-by-side Before / After PNG card (ideal for WhatsApp, SMS & Instagram)
 * completely offline without any watermark or third-party SDK.
 */
class BeforeAfterImageRenderer(private val photoStorage: PhotoStorage) {

  fun renderPairCard(
    job: Job,
    pair: BeforeAfterPair,
    profile: BusinessProfile,
    includeTimestamp: Boolean = true
  ): File {
    val width = 1600
    val height = 1040
    val pad = 42f
    val headerH = 128f
    val footerH = 74f
    val gap = 22f
    val panelW = (width - pad * 2f - gap) / 2f
    val panelTop = headerH
    val panelH = height - headerH - footerH

    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(Color.rgb(245, 246, 250))

    // Header
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(17, 17, 20)
      textSize = 44f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    canvas.drawText(pair.room, pad, 62f, titlePaint)

    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(99, 99, 106)
      textSize = 26f
    }
    val subtitle = buildList {
      add(job.title)
      if (job.address.isNotBlank()) add(job.address)
    }.joinToString("  ·  ")
    canvas.drawText(elide(subtitle, width - pad * 2f - 280f, subPaint), pad, 102f, subPaint)

    val condition = job.roomConditions[pair.room]
    if (condition != null) {
      val badgeColor = conditionColor(condition)
      val bPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 22f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
      val tw = bPaint.measureText(condition.shortLabel)
      val rect = RectF(width - pad - tw - 44f, 40f, width - pad, 86f)
      canvas.drawRoundRect(rect, 23f, 23f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeColor })
      canvas.drawText(condition.shortLabel, rect.left + 22f, rect.top + 31f, bPaint)
    }

    // Left (Before) & Right (After)
    drawPanel(
      canvas = canvas,
      rect = RectF(pad, panelTop, pad + panelW, panelTop + panelH),
      photo = pair.before,
      badgeText = "BEFORE",
      badgeColor = Color.rgb(255, 149, 0),
      includeTimestamp = includeTimestamp
    )
    drawPanel(
      canvas = canvas,
      rect = RectF(pad + panelW + gap, panelTop, pad + panelW * 2f + gap, panelTop + panelH),
      photo = pair.after,
      badgeText = "AFTER",
      badgeColor = Color.rgb(52, 199, 89),
      includeTimestamp = includeTimestamp
    )

    // Footer
    val footLeftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(99, 99, 106)
      textSize = 23f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val leftLabel = profile.businessName.ifBlank {
      if (profile.showFooterCredit) "Made with JobProof · Free & Offline" else job.title
    }
    canvas.drawText(leftLabel, pad, height - 28f, footLeftPaint)

    val footRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.rgb(142, 142, 147)
      textSize = 22f
      textAlign = Paint.Align.RIGHT
    }
    canvas.drawText(FormatUtils.shortDate(System.currentTimeMillis()), width - pad, height - 28f, footRightPaint)

    val fileName = "${FormatUtils.safeFileName("${job.title}_${pair.room}")}_before_after.png"
    val outFile = File(photoStorage.exportsDir(), fileName)
    FileOutputStream(outFile).use { out ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
    }
    bitmap.recycle()
    return outFile
  }

  private fun drawPanel(
    canvas: Canvas,
    rect: RectF,
    photo: PhotoItem?,
    badgeText: String,
    badgeColor: Int,
    includeTimestamp: Boolean
  ) {
    val clip = Path().apply { addRoundRect(rect, 28f, 28f, Path.Direction.CW) }
    val raw = photo?.let { photoStorage.loadFullBitmap(it.filePath, maxEdge = 1200) }
    if (raw != null) {
      canvas.save()
      canvas.clipPath(clip)
      val cropped = PhotoStorage.centerCropToRect(raw, rect.width(), rect.height())
      canvas.drawBitmap(cropped, null, rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
      if (cropped !== raw) cropped.recycle()
      raw.recycle()

      if (includeTimestamp && photo != null) {
        val barH = 54f
        canvas.drawRect(
          rect.left, rect.bottom - barH, rect.right, rect.bottom,
          Paint().apply { color = Color.argb(145, 0, 0, 0) }
        )
        val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE
          textSize = 21f
          typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        canvas.drawText(FormatUtils.compactStamp(photo.capturedAt), rect.left + 20f, rect.bottom - 19f, stampPaint)
      }
      canvas.restore()
    } else {
      canvas.drawRoundRect(rect, 28f, 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(229, 231, 235) })
      val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(120, 120, 128)
        textSize = 28f
        textAlign = Paint.Align.CENTER
      }
      canvas.drawText("No $badgeText photo", rect.centerX(), rect.centerY() + 10f, emptyPaint)
    }

    canvas.drawRoundRect(rect, 28f, 28f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.argb(32, 0, 0, 0)
      style = Paint.Style.STROKE
      strokeWidth = 2f
    })

    // Pill badge
    val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 21f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val tw = bp.measureText(badgeText)
    val pill = RectF(rect.left + 20f, rect.top + 20f, rect.left + 20f + tw + 34f, rect.top + 62f)
    canvas.drawRoundRect(pill, 21f, 21f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeColor })
    canvas.drawText(badgeText, pill.left + 17f, pill.top + 28.5f, bp)
  }

  private fun conditionColor(c: RoomCondition): Int = when (c) {
    RoomCondition.GOOD -> Color.rgb(30, 158, 73)
    RoomCondition.FAIR -> Color.rgb(224, 122, 0)
    RoomCondition.ISSUE -> Color.rgb(217, 45, 32)
    RoomCondition.FIXED -> Color.rgb(10, 132, 255)
  }

  private fun elide(text: String, maxW: Float, paint: Paint): String {
    if (paint.measureText(text) <= maxW) return text
    var t = text
    while (t.isNotEmpty() && paint.measureText("$t…") > maxW) t = t.dropLast(1)
    return "$t…"
  }
}
