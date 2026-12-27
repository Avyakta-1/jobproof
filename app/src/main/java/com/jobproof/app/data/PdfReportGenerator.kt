package com.jobproof.app.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream

data class PdfExportOptions(
  val layout: PdfLayout = PdfLayout.BEFORE_AFTER,
  val quality: PdfQuality = PdfQuality.STANDARD,
  val paperSize: PaperSize = PaperSize.A4,
  val burnTimestamp: Boolean = true,
  val includeLocation: Boolean = true,
  val showFooterCredit: Boolean = true
)

class PdfReportGenerator(private val photoStorage: PhotoStorage) {

  private val pageMargin = 36f
  private val footerHeight = 28f

  private val accentColor = Color.rgb(10, 132, 255)
  private val inkPrimary = Color.rgb(18, 18, 22)
  private val inkSecondary = Color.rgb(108, 108, 114)
  private val borderColor = Color.rgb(225, 227, 232)
  private val cardBg = Color.rgb(245, 246, 249)
  private val beforeBg = Color.rgb(255, 149, 0)
  private val afterBg = Color.rgb(52, 199, 89)
  private val issueBg = Color.rgb(255, 59, 48)
  private val detailBg = Color.rgb(10, 132, 255)

  fun generateReport(
    job: Job,
    photos: List<PhotoItem>,
    profile: BusinessProfile,
    options: PdfExportOptions
  ): File {
    val fileName = "${FormatUtils.safeFileName(job.title)}_${options.layout.name.lowercase()}.pdf"
    val outFile = File(photoStorage.exportsDir(), fileName)

    val pdf = PdfDocument()
    val pageW = options.paperSize.widthPt
    val pageH = options.paperSize.heightPt
    val contentW = pageW - pageMargin * 2
    val maxY = pageH - pageMargin - footerHeight

    val state = Pager(pdf, pageW, pageH, job, profile, options)
    state.startNewPage()
    state.y = drawReportHeader(state.canvas, contentW, pageW, job, photos, profile, options)

    when (options.layout) {
      PdfLayout.BEFORE_AFTER -> renderBeforeAfter(state, contentW, maxY, job, photos, options)
      PdfLayout.ROOM_GRID -> renderRoomGrid(state, contentW, maxY, job, photos, options)
      PdfLayout.PUNCH_LIST -> renderPunchList(state, contentW, maxY, job, photos, options)
    }

    drawSignatureBlockIfPresent(state, contentW, maxY, job)
    state.finishCurrentPage()
    FileOutputStream(outFile).use { pdf.writeTo(it) }
    pdf.close()
    return outFile
  }

  private fun renderBeforeAfter(
    pager: Pager,
    contentW: Float,
    maxY: Float,
    job: Job,
    photos: List<PhotoItem>,
    options: PdfExportOptions
  ) {
    val pairs = FormatUtils.buildBeforeAfterPairs(job.rooms, photos)
    val others = photos.filter { it.tag == PhotoTag.ISSUE || it.tag == PhotoTag.NOTE }

    if (pairs.isEmpty() && others.isEmpty()) {
      drawEmptyNotice(pager.canvas, pager.y, contentW)
      return
    }

    val colGap = 12f
    val colW = (contentW - colGap) / 2f
    val imgH = colW * 0.72f
    val blockH = 22f + imgH + 34f + 16f

    var lastRoom = ""
    for (pair in pairs) {
      val needsRoomHeader = pair.room != lastRoom
      val extraHeader = if (needsRoomHeader) 26f else 0f
      if (pager.y + extraHeader + blockH > maxY) {
        pager.startNewPage()
      }
      if (pair.room != lastRoom || pager.y <= pageMargin + 38f) {
        pager.y = drawSectionLabel(pager.canvas, pair.room, pager.y, contentW, job.roomConditions[pair.room])
        lastRoom = pair.room
      }

      drawPhotoSlot(
        canvas = pager.canvas,
        rect = RectF(pageMargin, pager.y, pageMargin + colW, pager.y + imgH),
        photo = pair.before,
        placeholderLabel = "No Before photo",
        badgeTag = PhotoTag.BEFORE,
        options = options
      )
      drawPhotoSlot(
        canvas = pager.canvas,
        rect = RectF(pageMargin + colW + colGap, pager.y, pageMargin + contentW, pager.y + imgH),
        photo = pair.after,
        placeholderLabel = "No After photo",
        badgeTag = PhotoTag.AFTER,
        options = options
      )

      val capY = pager.y + imgH + 13f
      drawCaptionUnder(pager.canvas, pair.before, pageMargin, capY, colW)
      drawCaptionUnder(pager.canvas, pair.after, pageMargin + colW + colGap, capY, colW)
      pager.y += imgH + 46f
    }

    if (others.isNotEmpty()) {
      if (pager.y + 40f + imgH > maxY) pager.startNewPage()
      pager.y = drawSectionLabel(pager.canvas, "Issues & Additional Details", pager.y, contentW)
      drawTwoColumnGrid(pager, contentW, maxY, others, options)
    }
  }

  private fun renderRoomGrid(
    pager: Pager,
    contentW: Float,
    maxY: Float,
    job: Job,
    photos: List<PhotoItem>,
    options: PdfExportOptions
  ) {
    if (photos.isEmpty()) {
      drawEmptyNotice(pager.canvas, pager.y, contentW)
      return
    }
    val orderedRooms = buildList {
      addAll(job.rooms)
      photos.map { it.room }.forEach { if (it !in this) add(it) }
    }

    for (room in orderedRooms) {
      val roomPhotos = photos.filter { it.room == room }
      if (roomPhotos.isEmpty()) continue
      if (pager.y + 190f > maxY) pager.startNewPage()
      pager.y = drawSectionLabel(pager.canvas, "$room (${roomPhotos.size})", pager.y, contentW, job.roomConditions[room])
      drawTwoColumnGrid(pager, contentW, maxY, roomPhotos, options)
    }
  }

  private fun drawTwoColumnGrid(
    pager: Pager,
    contentW: Float,
    maxY: Float,
    items: List<PhotoItem>,
    options: PdfExportOptions
  ) {
    val colGap = 12f
    val colW = (contentW - colGap) / 2f
    val imgH = colW * 0.72f
    val rowH = imgH + 44f

    items.chunked(2).forEach { row ->
      if (pager.y + rowH > maxY) pager.startNewPage()
      row.forEachIndexed { idx, photo ->
        val left = if (idx == 0) pageMargin else pageMargin + colW + colGap
        drawPhotoSlot(
          canvas = pager.canvas,
          rect = RectF(left, pager.y, left + colW, pager.y + imgH),
          photo = photo,
          placeholderLabel = "",
          badgeTag = photo.tag,
          options = options
        )
        drawCaptionUnder(pager.canvas, photo, left, pager.y + imgH + 13f, colW)
      }
      pager.y += rowH
    }
  }

  private fun renderPunchList(
    pager: Pager,
    contentW: Float,
    maxY: Float,
    job: Job,
    photos: List<PhotoItem>,
    options: PdfExportOptions
  ) {
    if (photos.isEmpty()) {
      drawEmptyNotice(pager.canvas, pager.y, contentW)
      return
    }
    val ordered = photos.sortedWith(
      compareBy<PhotoItem>({ if (it.tag == PhotoTag.ISSUE) 0 else 1 }, { it.room }, { it.capturedAt })
    )
    val rowH = 88f
    val thumbW = 92f
    val thumbH = 68f

    ordered.forEachIndexed { index, photo ->
      if (pager.y + rowH > maxY) pager.startNewPage()
      val rowRect = RectF(pageMargin, pager.y, pageMargin + contentW, pager.y + rowH - 8f)
      val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg }
      pager.canvas.drawRoundRect(rowRect, 8f, 8f, bgPaint)

      val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = borderColor
        style = Paint.Style.STROKE
        strokeWidth = 0.7f
      }
      pager.canvas.drawRoundRect(rowRect, 8f, 8f, borderPaint)

      val thumbRect = RectF(
        rowRect.left + 8f,
        rowRect.top + 6f,
        rowRect.left + 8f + thumbW,
        rowRect.top + 6f + thumbH
      )
      drawPhotoSlot(
        canvas = pager.canvas,
        rect = thumbRect,
        photo = photo,
        placeholderLabel = "",
        badgeTag = null,
        options = options
      )

      val textLeft = thumbRect.right + 12f
      val textMaxW = rowRect.right - textLeft - 12f

      val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkSecondary
        textSize = 8.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
      pager.canvas.drawText("#${index + 1}  ·  ${photo.room}", textLeft, rowRect.top + 20f, numPaint)

      drawTagBadge(
        canvas = pager.canvas,
        x = rowRect.right - 64f,
        y = rowRect.top + 10f,
        tag = photo.tag
      )

      val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkPrimary
        textSize = 10.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }
      val text = photo.caption.ifBlank { "No note added" }
      drawWrappedText(pager.canvas, text, textLeft, rowRect.top + 38f, textMaxW, 13f, 2, captionPaint)

      val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkSecondary
        textSize = 8f
      }
      val meta = buildList {
        add(FormatUtils.dateTimeStamp(photo.capturedAt))
        if (options.includeLocation) {
          FormatUtils.formatCoords(photo.latitude, photo.longitude)?.let { add("GPS $it") }
        }
      }.joinToString("  ·  ")
      pager.canvas.drawText(meta, textLeft, rowRect.bottom - 10f, metaPaint)

      pager.y += rowH
    }
  }

  private fun drawReportHeader(
    canvas: Canvas,
    contentW: Float,
    pageW: Int,
    job: Job,
    photos: List<PhotoItem>,
    profile: BusinessProfile,
    options: PdfExportOptions
  ): Float {
    var y = pageMargin

    // Brand bar
    val logoSize = 38f
    var textStart = pageMargin
    val logoBmp = profile.logoPath?.let { path ->
      val f = File(path)
      if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
    }
    if (logoBmp != null) {
      val dst = RectF(pageMargin, y, pageMargin + logoSize, y + logoSize)
      canvas.save()
      canvas.clipPath(android.graphics.Path().apply { addRoundRect(dst, 8f, 8f, android.graphics.Path.Direction.CW) })
      val cropped = PhotoStorage.centerCropToRect(logoBmp, dst.width(), dst.height())
      canvas.drawBitmap(cropped, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
      if (cropped !== logoBmp) cropped.recycle()
      logoBmp.recycle()
      canvas.restore()
      textStart += logoSize + 10f
    }

    val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accentColor
      textSize = 9.5f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val brandText = profile.businessName.ifBlank { "PHOTO PROOF REPORT" }.uppercase()
    canvas.drawText(brandText, textStart, y + 14f, brandPaint)

    if (profile.contactLine.isNotBlank()) {
      val contactPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkSecondary
        textSize = 8.5f
      }
      canvas.drawText(profile.contactLine, textStart, y + 27f, contactPaint)
    }

    val dateRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = inkSecondary
      textSize = 9f
      textAlign = Paint.Align.RIGHT
    }
    canvas.drawText(FormatUtils.shortDate(System.currentTimeMillis()), pageW - pageMargin, y + 14f, dateRightPaint)
    canvas.drawText(options.layout.title, pageW - pageMargin, y + 27f, dateRightPaint)

    y += if (logoBmp != null) 46f else 36f

    // Title
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = inkPrimary
      textSize = 22f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    drawWrappedText(canvas, job.title, pageMargin, y + 18f, contentW, 24f, 2, titlePaint)
    y += if (job.title.length > 36) 52f else 32f

    // Metadata summary card
    val lines = buildList {
      if (job.clientName.isNotBlank()) add("Client" to job.clientName)
      if (job.address.isNotBlank()) add("Location" to job.address)
      add("Date" to FormatUtils.shortDate(job.createdAt))
      val counts = "${photos.size} photos · " +
        "${photos.count { it.tag == PhotoTag.BEFORE }} before · " +
        "${photos.count { it.tag == PhotoTag.AFTER }} after" +
        photos.count { it.tag == PhotoTag.ISSUE }.takeIf { it > 0 }?.let { " · $it issues" }.orEmpty()
      add("Summary" to counts)
    }
    val cardH = 16f + lines.size * 15f
    val cardRect = RectF(pageMargin, y, pageMargin + contentW, y + cardH)
    canvas.drawRoundRect(cardRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg })
    canvas.drawRoundRect(cardRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = borderColor
      style = Paint.Style.STROKE
      strokeWidth = 0.7f
    })

    var ly = y + 20f
    val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = inkSecondary
      textSize = 9f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = inkPrimary
      textSize = 9.5f
    }
    for ((k, v) in lines) {
      canvas.drawText(k, pageMargin + 14f, ly, keyPaint)
      drawSingleLineElided(canvas, v, pageMargin + 84f, ly, contentW - 100f, valPaint)
      ly += 15f
    }
    y += cardH + 14f

    if (job.notes.isNotBlank()) {
      val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkSecondary
        textSize = 9.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
      }
      drawWrappedText(canvas, job.notes, pageMargin, y + 6f, contentW, 13f, 3, notePaint)
      y += 28f
    }

    // Hairline divider
    canvas.drawLine(
      pageMargin, y, pageMargin + contentW, y,
      Paint().apply { color = borderColor; strokeWidth = 0.8f }
    )
    return y + 18f
  }

  private fun drawSectionLabel(
    canvas: Canvas,
    title: String,
    y: Float,
    contentW: Float,
    condition: RoomCondition? = null
  ): Float {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = inkPrimary
      textSize = 12f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    canvas.drawText(title, pageMargin, y + 10f, paint)
    if (condition != null) {
      val bg = when (condition) {
        RoomCondition.GOOD -> afterBg
        RoomCondition.FAIR -> beforeBg
        RoomCondition.ISSUE -> issueBg
        RoomCondition.FIXED -> detailBg
      }
      val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 6.8f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
      val tw = tp.measureText(condition.shortLabel)
      val right = pageMargin + contentW
      val pill = RectF(right - tw - 14f, y - 1f, right, y + 12.5f)
      canvas.drawRoundRect(pill, 6.7f, 6.7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg })
      canvas.drawText(condition.shortLabel, pill.left + 7f, pill.top + 9.2f, tp)
    }
    canvas.drawLine(
      pageMargin, y + 15f, pageMargin + contentW, y + 15f,
      Paint().apply { color = borderColor; strokeWidth = 0.6f }
    )
    return y + 23f
  }

  private fun drawSignatureBlockIfPresent(
    pager: Pager,
    contentW: Float,
    maxY: Float,
    job: Job
  ) {
    val hasProvider = !job.providerSignaturePath.isNullOrBlank() && File(job.providerSignaturePath).exists()
    val hasClient = !job.clientSignaturePath.isNullOrBlank() && File(job.clientSignaturePath).exists()
    if (!hasProvider && !hasClient) return

    val blockH = 108f
    if (pager.y + blockH > maxY) pager.startNewPage()
    pager.y = drawSectionLabel(pager.canvas, "Sign-Off & Approval", pager.y + 4f, contentW)

    val colGap = 18f
    val colW = (contentW - colGap) / 2f
    drawSingleSignatureBox(
      canvas = pager.canvas,
      rect = RectF(pageMargin, pager.y, pageMargin + colW, pager.y + 72f),
      roleLabel = "Completed By",
      signerName = job.providerSignerName,
      sigPath = job.providerSignaturePath,
      signedAt = job.signedAt
    )
    drawSingleSignatureBox(
      canvas = pager.canvas,
      rect = RectF(pageMargin + colW + colGap, pager.y, pageMargin + contentW, pager.y + 72f),
      roleLabel = "Client / Tenant",
      signerName = job.clientSignerName,
      sigPath = job.clientSignaturePath,
      signedAt = job.signedAt
    )
    pager.y += 84f
  }

  private fun drawSingleSignatureBox(
    canvas: Canvas,
    rect: RectF,
    roleLabel: String,
    signerName: String,
    sigPath: String?,
    signedAt: Long?
  ) {
    canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg })
    canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = borderColor
      style = Paint.Style.STROKE
      strokeWidth = 0.7f
    })

    val rolePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = inkSecondary
      textSize = 7.5f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    canvas.drawText(roleLabel.uppercase(), rect.left + 10f, rect.top + 13f, rolePaint)

    val sigBmp = sigPath?.let { p ->
      val f = File(p)
      if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
    }
    if (sigBmp != null) {
      val dst = RectF(rect.left + 10f, rect.top + 16f, rect.right - 10f, rect.bottom - 20f)
      canvas.drawBitmap(sigBmp, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
      sigBmp.recycle()
    }

    canvas.drawLine(
      rect.left + 10f, rect.bottom - 18f, rect.right - 10f, rect.bottom - 18f,
      Paint().apply { color = borderColor; strokeWidth = 0.6f }
    )

    val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = inkPrimary
      textSize = 8f
    }
    val label = buildList {
      if (signerName.isNotBlank()) add(signerName)
      if (sigBmp != null && signedAt != null) add(FormatUtils.shortDate(signedAt))
    }.joinToString(" · ").ifBlank { if (sigBmp != null) "Signed" else "Not signed" }
    drawSingleLineElided(canvas, label, rect.left + 10f, rect.bottom - 7f, rect.width() - 20f, namePaint)
  }

  private fun drawPhotoSlot(
    canvas: Canvas,
    rect: RectF,
    photo: PhotoItem?,
    placeholderLabel: String,
    badgeTag: PhotoTag?,
    options: PdfExportOptions
  ) {
    val path = android.graphics.Path().apply { addRoundRect(rect, 8f, 8f, android.graphics.Path.Direction.CW) }
    if (photo == null) {
      canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg })
      canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = borderColor
        style = Paint.Style.STROKE
        strokeWidth = 0.8f
      })
      val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkSecondary
        textSize = 9.5f
        textAlign = Paint.Align.CENTER
      }
      canvas.drawText(placeholderLabel, rect.centerX(), rect.centerY() + 3f, p)
      if (badgeTag != null) drawTagBadge(canvas, rect.left + 8f, rect.top + 8f, badgeTag)
      return
    }

    val raw = photoStorage.loadFullBitmap(photo.filePath, maxEdge = options.quality.maxEdgePx)
    if (raw != null) {
      canvas.save()
      canvas.clipPath(path)
      val cropped = PhotoStorage.centerCropToRect(raw, rect.width(), rect.height())
      canvas.drawBitmap(cropped, null, rect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
      if (cropped !== raw) cropped.recycle()
      raw.recycle()

      // Optional burned timestamp bar
      if (options.burnTimestamp) {
        val barH = 16f
        canvas.drawRect(
          rect.left, rect.bottom - barH, rect.right, rect.bottom,
          Paint().apply { color = Color.argb(145, 0, 0, 0) }
        )
        val stamp = buildString {
          append(FormatUtils.compactStamp(photo.capturedAt))
          if (options.includeLocation) {
            FormatUtils.formatCoords(photo.latitude, photo.longitude)?.let { append("  ·  $it") }
          }
        }
        val stampPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE
          textSize = 6.8f
          typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        drawSingleLineElided(canvas, stamp, rect.left + 6f, rect.bottom - 5.2f, rect.width() - 12f, stampPaint)
      }
      canvas.restore()
    } else {
      canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg })
    }

    canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = borderColor
      style = Paint.Style.STROKE
      strokeWidth = 0.6f
    })

    if (badgeTag != null) drawTagBadge(canvas, rect.left + 7f, rect.top + 7f, badgeTag)
  }

  private fun drawTagBadge(canvas: Canvas, x: Float, y: Float, tag: PhotoTag) {
    val bg = when (tag) {
      PhotoTag.BEFORE -> beforeBg
      PhotoTag.AFTER -> afterBg
      PhotoTag.ISSUE -> issueBg
      PhotoTag.NOTE -> detailBg
    }
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 6.8f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val tw = textPaint.measureText(tag.shortLabel)
    val pill = RectF(x, y, x + tw + 11f, y + 14f)
    canvas.drawRoundRect(pill, 7f, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg })
    canvas.drawText(tag.shortLabel, x + 5.5f, y + 9.6f, textPaint)
  }

  private fun drawCaptionUnder(canvas: Canvas, photo: PhotoItem?, x: Float, y: Float, maxW: Float) {
    if (photo == null) return
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = if (photo.caption.isBlank()) inkSecondary else inkPrimary
      textSize = 8.4f
    }
    val cap = photo.caption.ifBlank { FormatUtils.dateTimeStamp(photo.capturedAt) }
    drawWrappedText(canvas, cap, x, y, maxW, 10.5f, 2, paint)
  }

  private fun drawEmptyNotice(canvas: Canvas, y: Float, contentW: Float) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = inkSecondary
      textSize = 11f
      textAlign = Paint.Align.CENTER
    }
    canvas.drawText("No photos added to this job yet.", pageMargin + contentW / 2f, y + 40f, paint)
  }

  private fun drawSingleLineElided(canvas: Canvas, text: String, x: Float, y: Float, maxW: Float, paint: Paint) {
    if (paint.measureText(text) <= maxW) {
      canvas.drawText(text, x, y, paint)
      return
    }
    var trimmed = text
    while (trimmed.isNotEmpty() && paint.measureText("$trimmed…") > maxW) {
      trimmed = trimmed.dropLast(1)
    }
    canvas.drawText("$trimmed…", x, y, paint)
  }

  private fun drawWrappedText(
    canvas: Canvas,
    text: String,
    x: Float,
    startY: Float,
    maxW: Float,
    lineHeight: Float,
    maxLines: Int,
    paint: Paint
  ) {
    val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
    val lines = mutableListOf<String>()
    var current = ""
    for (word in words) {
      val candidate = if (current.isEmpty()) word else "$current $word"
      if (paint.measureText(candidate) <= maxW) {
        current = candidate
      } else {
        if (current.isNotEmpty()) lines.add(current)
        current = word
        if (lines.size == maxLines - 1) break
      }
    }
    if (current.isNotEmpty() && lines.size < maxLines) lines.add(current)

    lines.forEachIndexed { i, line ->
      val isLastAndTruncated = i == maxLines - 1 && words.joinToString(" ").length > lines.joinToString(" ").length
      val finalLine = if (isLastAndTruncated && !line.endsWith("…")) "$line…" else line
      canvas.drawText(finalLine, x, startY + i * lineHeight, paint)
    }
  }

  private inner class Pager(
    private val pdf: PdfDocument,
    private val pageW: Int,
    private val pageH: Int,
    private val job: Job,
    private val profile: BusinessProfile,
    private val options: PdfExportOptions
  ) {
    private var pageNumber = 0
    private var currentPage: PdfDocument.Page? = null
    lateinit var canvas: Canvas
    var y: Float = pageMargin

    fun startNewPage() {
      finishCurrentPage()
      pageNumber++
      val info = PdfDocument.PageInfo.Builder(pageW, pageH, pageNumber).create()
      val page = pdf.startPage(info)
      currentPage = page
      canvas = page.canvas
      canvas.drawColor(Color.WHITE)

      if (pageNumber > 1) {
        val hdrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = inkSecondary
          textSize = 8.5f
        }
        canvas.drawText(job.title, pageMargin, pageMargin - 10f, hdrPaint)
        canvas.drawLine(
          pageMargin, pageMargin - 4f, pageW - pageMargin, pageMargin - 4f,
          Paint().apply { color = borderColor; strokeWidth = 0.5f }
        )
        y = pageMargin + 12f
      } else {
        y = pageMargin
      }
    }

    fun finishCurrentPage() {
      val page = currentPage ?: return
      val fy = pageH - pageMargin + 8f
      canvas.drawLine(
        pageMargin, fy - 14f, pageW - pageMargin, fy - 14f,
        Paint().apply { color = borderColor; strokeWidth = 0.5f }
      )
      val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkSecondary
        textSize = 8f
      }
      val leftText = if (options.showFooterCredit) {
        "Made with JobProof  ·  Free & Offline"
      } else {
        profile.businessName.ifBlank { job.title }
      }
      canvas.drawText(leftText, pageMargin, fy, footerPaint)
      footerPaint.textAlign = Paint.Align.RIGHT
      canvas.drawText("Page $pageNumber", pageW - pageMargin, fy, footerPaint)
      pdf.finishPage(page)
      currentPage = null
    }
  }
}
