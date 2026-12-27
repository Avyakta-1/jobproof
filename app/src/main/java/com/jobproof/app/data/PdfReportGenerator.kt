package com.jobproof.app.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream

data class PdfExportOptions(
  val layout: PdfLayout = PdfLayout.BEFORE_AFTER,
  val quality: PdfQuality = PdfQuality.STANDARD,
  val paperSize: PaperSize = PaperSize.A4,
  val includeCoverPage: Boolean = true,
  val burnTimestamp: Boolean = true,
  val includeLocation: Boolean = true,
  val showFooterCredit: Boolean = true
)

class PdfReportGenerator(private val photoStorage: PhotoStorage) {

  private val pageMargin = 38f
  private val footerHeight = 30f

  private val accentColor = Color.rgb(10, 132, 255)
  private val inkPrimary = Color.rgb(18, 18, 22)
  private val inkSecondary = Color.rgb(99, 99, 106)
  private val inkMuted = Color.rgb(142, 142, 147)
  private val borderColor = Color.rgb(224, 226, 232)
  private val cardBg = Color.rgb(245, 246, 249)
  private val beforeBg = Color.rgb(224, 122, 0)
  private val afterBg = Color.rgb(30, 158, 73)
  private val issueBg = Color.rgb(217, 45, 32)
  private val detailBg = Color.rgb(10, 132, 255)

  fun generateReport(
    job: Job,
    photos: List<PhotoItem>,
    profile: BusinessProfile,
    options: PdfExportOptions
  ): File {
    val fileName = "${FormatUtils.safeFileName(job.title)}_${options.layout.name.lowercase()}.pdf"
    val outFile = File(photoStorage.exportsDir(), fileName)

    // Pass 1: Fast dry-run count to compute exact totalPages for "Page X of Y" audit footers
    val totalPages = renderDocument(
      job = job,
      photos = photos,
      profile = profile,
      options = options,
      totalPagesKnown = 0,
      pdf = null
    )

    // Pass 2: Full vector + image PDF render
    val pdf = PdfDocument()
    renderDocument(
      job = job,
      photos = photos,
      profile = profile,
      options = options,
      totalPagesKnown = totalPages,
      pdf = pdf
    )

    FileOutputStream(outFile).use { pdf.writeTo(it) }
    pdf.close()
    return outFile
  }

  private fun renderDocument(
    job: Job,
    photos: List<PhotoItem>,
    profile: BusinessProfile,
    options: PdfExportOptions,
    totalPagesKnown: Int,
    pdf: PdfDocument?
  ): Int {
    val pageW = options.paperSize.widthPt
    val pageH = options.paperSize.heightPt
    val contentW = pageW - pageMargin * 2
    val maxY = pageH - pageMargin - footerHeight

    val state = Pager(pdf, pageW, pageH, job, profile, options, totalPagesKnown)

    if (options.includeCoverPage) {
      state.startNewPage(isCover = true)
      if (state.canvas != null) {
        drawExecutiveCoverPage(state.canvas!!, pageW, pageH, contentW, job, photos, profile, options)
      }
      state.startNewPage(isCover = false)
    } else {
      state.startNewPage(isCover = false)
      state.y = drawCompactHeader(state.canvas, contentW, pageW, job, photos, profile, options)
    }

    when (options.layout) {
      PdfLayout.BEFORE_AFTER -> renderBeforeAfter(state, contentW, maxY, job, photos, options)
      PdfLayout.ROOM_GRID -> renderRoomGrid(state, contentW, maxY, job, photos, options)
      PdfLayout.PUNCH_LIST -> renderPunchList(state, contentW, maxY, job, photos, options)
    }

    drawSignatureBlockIfPresent(state, contentW, maxY, job)
    state.finishCurrentPage()
    return state.pageNumber
  }

  private fun drawExecutiveCoverPage(
    canvas: Canvas,
    pageW: Int,
    pageH: Int,
    contentW: Float,
    job: Job,
    photos: List<PhotoItem>,
    profile: BusinessProfile,
    options: PdfExportOptions
  ) {
    // Crisp top accent ribbon
    canvas.drawRect(0f, 0f, pageW.toFloat(), 7f, Paint().apply { color = accentColor })

    var y = pageMargin + 10f

    // Brand Row: Logo + Business Name + Date (cleanly baseline-aligned)
    var textStart = pageMargin
    val logoSize = 40f
    val logoBmp = profile.logoPath?.let { path ->
      val f = File(path)
      if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
    }
    if (logoBmp != null) {
      val dst = RectF(pageMargin, y, pageMargin + logoSize, y + logoSize)
      canvas.save()
      canvas.clipPath(Path().apply { addRoundRect(dst, 10f, 10f, Path.Direction.CW) })
      val cropped = PhotoStorage.centerCropToRect(logoBmp, dst.width(), dst.height())
      canvas.drawBitmap(cropped, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
      if (cropped !== logoBmp) cropped.recycle()
      logoBmp.recycle()
      canvas.restore()
      textStart += logoSize + 12f
    }

    val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accentColor
      textSize = 11.5f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val subBrandText = profile.contactLine.ifBlank { "Offline Inspection Report" }
    canvas.drawText(
      profile.businessName.ifBlank { "JOBPROOF" }.uppercase(),
      textStart,
      y + 15f,
      brandPaint
    )
    canvas.drawText(
      subBrandText,
      textStart,
      y + 29f,
      Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkMuted; textSize = 8.4f }
    )

    val rightMetaTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = inkSecondary
      textSize = 8.8f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      textAlign = Paint.Align.RIGHT
    }
    val rightMetaDate = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = inkMuted
      textSize = 8.4f
      textAlign = Paint.Align.RIGHT
    }
    canvas.drawText(options.layout.title.uppercase(), pageW - pageMargin, y + 15f, rightMetaTitle)
    canvas.drawText(FormatUtils.shortDate(System.currentTimeMillis()), pageW - pageMargin, y + 29f, rightMetaDate)

    y += 58f

    // Report Type Kicker + Large Title
    val kickerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = inkMuted
      textSize = 9.5f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    canvas.drawText("PHOTO PROOF & INSPECTION REPORT", pageMargin, y, kickerPaint)
    y += 30f

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = inkPrimary
      textSize = 27f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val titleLines = wrapLines(job.title, contentW, 2, titlePaint)
    titleLines.forEachIndexed { idx, line ->
      canvas.drawText(line, pageMargin, y + idx * 31f, titlePaint)
    }
    y += titleLines.size * 31f + 10f

    // Hero Photo: smart framing so portrait photos aren't awkwardly zoomed/cropped!
    val heroPhoto = photos.lastOrNull { it.tag == PhotoTag.AFTER } ?: photos.lastOrNull()
    val heroH = 228f
    if (heroPhoto != null) {
      val heroRect = RectF(pageMargin, y, pageMargin + contentW, y + heroH)
      val raw = photoStorage.loadFullBitmap(heroPhoto.filePath, maxEdge = options.quality.maxEdgePx)
      if (raw != null) {
        val imgRatio = raw.width.toFloat() / raw.height.toFloat()
        val boxRatio = heroRect.width() / heroRect.height()
        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(heroRect, 12f, 12f, Path.Direction.CW) })
        if (imgRatio < boxRatio * 0.62f) {
          // Tall portrait shot: show full photo centered inside a subtle soft frame (no heavy crop!)
          canvas.drawColor(Color.rgb(241, 243, 247))
          val fitScale = minOf((heroRect.width() - 24f) / raw.width.toFloat(), (heroRect.height() - 16f) / raw.height.toFloat())
          val dw = raw.width * fitScale
          val dh = raw.height * fitScale
          val left = heroRect.centerX() - dw / 2f
          val top = heroRect.centerY() - dh / 2f
          val innerDst = RectF(left, top, left + dw, top + dh)
          canvas.save()
          canvas.clipPath(Path().apply { addRoundRect(innerDst, 8f, 8f, Path.Direction.CW) })
          canvas.drawBitmap(raw, null, innerDst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
          canvas.restore()
          canvas.drawRoundRect(innerDst, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = Color.argb(30, 0, 0, 0)
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
          })
        } else {
          val cropped = PhotoStorage.centerCropToRect(raw, heroRect.width(), heroRect.height())
          canvas.drawBitmap(cropped, null, heroRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
          if (cropped !== raw) cropped.recycle()
        }
        raw.recycle()
        canvas.restore()
      }
      canvas.drawRoundRect(heroRect, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = borderColor
        style = Paint.Style.STROKE
        strokeWidth = 0.7f
      })
      y += heroH + 18f
    }

    // Executive Metadata Grid Card
    val metaRows = buildList {
      if (job.clientName.isNotBlank()) add("Client / Tenant" to job.clientName)
      if (job.address.isNotBlank()) add("Site Address" to job.address)
      add("Job Date" to FormatUtils.shortDate(job.createdAt))
      add("Report Generated" to FormatUtils.dateTimeStamp(System.currentTimeMillis()))
      if (job.signedAt != null && (!job.providerSignaturePath.isNullOrBlank() || !job.clientSignaturePath.isNullOrBlank())) {
        add("Sign-Off Date" to FormatUtils.shortDate(job.signedAt))
      }
    }
    val metaCardH = 18f + metaRows.size * 17f
    val metaRect = RectF(pageMargin, y, pageMargin + contentW, y + metaCardH)
    canvas.drawRoundRect(metaRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg })
    canvas.drawRoundRect(metaRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = borderColor
      style = Paint.Style.STROKE
      strokeWidth = 0.7f
    })

    val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = inkSecondary
      textSize = 9f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = inkPrimary
      textSize = 9.5f
    }
    metaRows.forEachIndexed { idx, (k, v) ->
      val ry = y + 22f + idx * 17f
      canvas.drawText(k, pageMargin + 14f, ry, keyPaint)
      drawSingleLineElided(canvas, v, pageMargin + 118f, ry, contentW - 134f, valPaint)
    }
    y += metaCardH + 16f

    // At-a-Glance Scorecard Matrix (4 crisp KPI boxes)
    val kpiGap = 10f
    val kpiW = (contentW - kpiGap * 3f) / 4f
    val kpiH = 54f
    val kpis = listOf(
      Triple(photos.size.toString(), "TOTAL PHOTOS", inkPrimary),
      Triple(
        "${photos.count { it.tag == PhotoTag.BEFORE }} / ${photos.count { it.tag == PhotoTag.AFTER }}",
        "BEFORE / AFTER",
        afterBg
      ),
      Triple(photos.count { it.tag == PhotoTag.ISSUE }.toString(), "ISSUES", issueBg),
      Triple(job.rooms.size.toString(), "SECTIONS", accentColor)
    )
    kpis.forEachIndexed { idx, (num, label, kpiColor) ->
      val left = pageMargin + idx * (kpiW + kpiGap)
      val r = RectF(left, y, left + kpiW, y + kpiH)
      canvas.drawRoundRect(r, 9f, 9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = Color.WHITE })
      canvas.drawRoundRect(r, 9f, 9f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = borderColor
        style = Paint.Style.STROKE
        strokeWidth = 0.8f
      })
      val nPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = kpiColor
        textSize = 18f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
      }
      val lPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = inkMuted
        textSize = 6.8f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
      }
      canvas.drawText(num, r.centerX(), r.top + 28f, nPaint)
      canvas.drawText(label, r.centerX(), r.top + 43f, lPaint)
    }
    y += kpiH + 18f

    // Room Summary Table (color-coded badges, sorted with ISSUE rooms first!)
    val orderedRooms = job.rooms.sortedBy {
      when (job.roomConditions[it]) {
        RoomCondition.ISSUE -> 0
        RoomCondition.FAIR -> 1
        RoomCondition.FIXED -> 2
        RoomCondition.GOOD -> 3
        null -> 4
      }
    }
    val roomLimitY = pageH - pageMargin - footerHeight - 16f
    if (orderedRooms.isNotEmpty() && y + 40f < roomLimitY) {
      val hdrPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkPrimary
        textSize = 10f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
      canvas.drawText("SECTION OVERVIEW", pageMargin, y + 6f, hdrPaint)
      y += 14f

      for (room in orderedRooms) {
        if (y + 22f > roomLimitY) break
        val rowCount = photos.count { it.room == room }
        val cond = job.roomConditions[room]
        canvas.drawLine(pageMargin, y, pageMargin + contentW, y, Paint().apply { color = borderColor; strokeWidth = 0.5f })

        val rNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = if (rowCount > 0 || cond != null) inkPrimary else inkMuted
          textSize = 9.2f
        }
        val rCntPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = if (rowCount > 0) inkSecondary else inkMuted
          textSize = 8.6f
          textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(room, pageMargin + 4f, y + 14.5f, rNamePaint)

        val rightEdge = if (cond != null) pageMargin + contentW - 62f else pageMargin + contentW - 4f
        val countText = if (rowCount == 0) "—" else "$rowCount ${if (rowCount == 1) "photo" else "photos"}"
        canvas.drawText(countText, rightEdge, y + 14.5f, rCntPaint)

        if (cond != null) {
          drawStatusPill(canvas, pageMargin + contentW - 52f, y + 4f, 48f, cond.shortLabel, conditionColor(cond))
        }
        y += 22f
      }
      canvas.drawLine(pageMargin, y, pageMargin + contentW, y, Paint().apply { color = borderColor; strokeWidth = 0.5f })
    }

    if (job.notes.isNotBlank() && y + 36f < roomLimitY) {
      y += 12f
      val noteLabel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkSecondary
        textSize = 8.2f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
      val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkPrimary
        textSize = 9.2f
      }
      canvas.drawText("SUMMARY NOTES", pageMargin, y + 6f, noteLabel)
      drawWrappedText(canvas, job.notes, pageMargin, y + 20f, contentW, 12.5f, 3, notePaint)
    }
  }

  private fun drawCompactHeader(
    canvas: Canvas?,
    contentW: Float,
    pageW: Int,
    job: Job,
    photos: List<PhotoItem>,
    profile: BusinessProfile,
    options: PdfExportOptions
  ): Float {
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
    val hasLogo = !profile.logoPath.isNullOrBlank() && File(profile.logoPath).exists()
    val cardH = 16f + lines.size * 15f
    val totalH = (if (hasLogo) 46f else 36f) + (if (job.title.length > 36) 52f else 32f) + cardH + 14f +
      (if (job.notes.isNotBlank()) 28f else 0f) + 18f
    if (canvas == null) return pageMargin + totalH

    var y = pageMargin
    var textStart = pageMargin
    if (hasLogo) {
      val logoBmp = BitmapFactory.decodeFile(File(profile.logoPath).absolutePath)
      if (logoBmp != null) {
        val dst = RectF(pageMargin, y, pageMargin + 38f, y + 38f)
        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(dst, 8f, 8f, Path.Direction.CW) })
        val cropped = PhotoStorage.centerCropToRect(logoBmp, dst.width(), dst.height())
        canvas.drawBitmap(cropped, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        if (cropped !== logoBmp) cropped.recycle()
        logoBmp.recycle()
        canvas.restore()
        textStart += 48f
      }
    }

    val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accentColor
      textSize = 9.5f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    canvas.drawText(profile.businessName.ifBlank { "JOBPROOF REPORT" }.uppercase(), textStart, y + 14f, brandPaint)
    if (profile.contactLine.isNotBlank()) {
      canvas.drawText(profile.contactLine, textStart, y + 27f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkSecondary; textSize = 8.5f })
    }
    val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkSecondary; textSize = 9f; textAlign = Paint.Align.RIGHT }
    canvas.drawText(FormatUtils.shortDate(System.currentTimeMillis()), pageW - pageMargin, y + 14f, rightPaint)
    canvas.drawText(options.layout.title, pageW - pageMargin, y + 27f, rightPaint)

    y += if (hasLogo) 46f else 36f
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkPrimary; textSize = 22f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
    drawWrappedText(canvas, job.title, pageMargin, y + 18f, contentW, 24f, 2, titlePaint)
    y += if (job.title.length > 36) 52f else 32f

    val cardRect = RectF(pageMargin, y, pageMargin + contentW, y + cardH)
    canvas.drawRoundRect(cardRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg })
    canvas.drawRoundRect(cardRect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderColor; style = Paint.Style.STROKE; strokeWidth = 0.7f })

    var ly = y + 20f
    val kp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkSecondary; textSize = 9f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
    val vp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkPrimary; textSize = 9.5f }
    for ((k, v) in lines) {
      canvas.drawText(k, pageMargin + 14f, ly, kp)
      drawSingleLineElided(canvas, v, pageMargin + 84f, ly, contentW - 100f, vp)
      ly += 15f
    }
    y += cardH + 14f
    if (job.notes.isNotBlank()) {
      drawWrappedText(canvas, job.notes, pageMargin, y + 6f, contentW, 13f, 3, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkSecondary; textSize = 9.5f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC) })
      y += 28f
    }
    canvas.drawLine(pageMargin, y, pageMargin + contentW, y, Paint().apply { color = borderColor; strokeWidth = 0.8f })
    return y + 18f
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
      pager.canvas?.let { drawEmptyNotice(it, pager.y, contentW) }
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
        pager.startNewPage(isCover = false)
      }
      if (pair.room != lastRoom || pager.y <= pageMargin + 38f) {
        pager.y = drawSectionLabel(pager.canvas, pair.room, pager.y, contentW, job.roomConditions[pair.room])
        lastRoom = pair.room
      }

      pager.canvas?.let { c ->
        drawPhotoSlot(c, RectF(pageMargin, pager.y, pageMargin + colW, pager.y + imgH), pair.before, "No Before photo", PhotoTag.BEFORE, options)
        drawPhotoSlot(c, RectF(pageMargin + colW + colGap, pager.y, pageMargin + contentW, pager.y + imgH), pair.after, "No After photo", PhotoTag.AFTER, options)
        val capY = pager.y + imgH + 13f
        drawCaptionUnder(c, pair.before, pageMargin, capY, colW)
        drawCaptionUnder(c, pair.after, pageMargin + colW + colGap, capY, colW)
      }
      pager.y += imgH + 46f
    }

    if (others.isNotEmpty()) {
      if (pager.y + 40f + imgH > maxY) pager.startNewPage(isCover = false)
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
      pager.canvas?.let { drawEmptyNotice(it, pager.y, contentW) }
      return
    }
    val orderedRooms = buildList {
      addAll(job.rooms)
      photos.map { it.room }.forEach { if (it !in this) add(it) }
    }

    for (room in orderedRooms) {
      val roomPhotos = photos.filter { it.room == room }
      if (roomPhotos.isEmpty()) continue
      if (pager.y + 190f > maxY) pager.startNewPage(isCover = false)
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
      if (pager.y + rowH > maxY) pager.startNewPage(isCover = false)
      pager.canvas?.let { c ->
        row.forEachIndexed { idx, photo ->
          val left = if (idx == 0) pageMargin else pageMargin + colW + colGap
          drawPhotoSlot(c, RectF(left, pager.y, left + colW, pager.y + imgH), photo, "", photo.tag, options)
          drawCaptionUnder(c, photo, left, pager.y + imgH + 13f, colW)
        }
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
      pager.canvas?.let { drawEmptyNotice(it, pager.y, contentW) }
      return
    }
    // Sort critical issues to the very top (industry best practice)
    val ordered = photos.sortedWith(
      compareBy<PhotoItem>({
        when (it.tag) {
          PhotoTag.ISSUE -> 0
          PhotoTag.BEFORE -> 1
          PhotoTag.AFTER -> 2
          PhotoTag.NOTE -> 3
        }
      }, { it.room }, { it.capturedAt })
    )
    val rowH = 88f
    val thumbW = 92f
    val thumbH = 68f

    ordered.forEachIndexed { index, photo ->
      if (pager.y + rowH > maxY) pager.startNewPage(isCover = false)
      pager.canvas?.let { c ->
        val rowRect = RectF(pageMargin, pager.y, pageMargin + contentW, pager.y + rowH - 8f)
        c.drawRoundRect(rowRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg })
        c.drawRoundRect(rowRect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderColor; style = Paint.Style.STROKE; strokeWidth = 0.7f })

        val thumbRect = RectF(rowRect.left + 8f, rowRect.top + 6f, rowRect.left + 8f + thumbW, rowRect.top + 6f + thumbH)
        // Skip burned mini-timestamp inside small Issue List thumbnail to avoid duplicate clutter
        drawPhotoSlot(c, thumbRect, photo, "", null, options.copy(burnTimestamp = false))

        val textLeft = thumbRect.right + 12f
        val textMaxW = rowRect.right - textLeft - 74f
        c.drawText("#${index + 1}  ·  ${photo.room}", textLeft, rowRect.top + 21f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = inkSecondary; textSize = 8.5f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        })
        // Right-aligned status badge with crisp uniform margin on every single row!
        drawTagBadgeRightAligned(c, rowRect.right - 12f, rowRect.top + 10f, photo.tag)

        val noteText = photo.caption.trim()
        if (noteText.isNotEmpty()) {
          drawWrappedText(
            c, noteText, textLeft, rowRect.top + 39f, textMaxW, 13f, 2,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkPrimary; textSize = 10.2f }
          )
        } else {
          c.drawText(
            "Photo documentation",
            textLeft,
            rowRect.top + 40f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
              color = inkMuted
              textSize = 9.6f
              typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
            }
          )
        }

        val meta = buildList {
          add(FormatUtils.dateTimeStamp(photo.capturedAt))
          if (options.includeLocation) {
            FormatUtils.formatCoords(photo.latitude, photo.longitude)?.let { add("GPS $it") }
          }
        }.joinToString("  ·  ")
        c.drawText(meta, textLeft, rowRect.bottom - 11f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkSecondary; textSize = 8.1f })
      }
      pager.y += rowH
    }
  }

  private fun drawSectionLabel(
    canvas: Canvas?,
    title: String,
    y: Float,
    contentW: Float,
    condition: RoomCondition? = null
  ): Float {
    if (canvas != null) {
      val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkPrimary
        textSize = 12f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
      canvas.drawText(title, pageMargin, y + 10f, paint)
      if (condition != null) {
        drawStatusPill(canvas, pageMargin + contentW - 50f, y - 1f, 50f, condition.shortLabel, conditionColor(condition))
      }
      canvas.drawLine(pageMargin, y + 15f, pageMargin + contentW, y + 15f, Paint().apply { color = borderColor; strokeWidth = 0.6f })
    }
    return y + 23f
  }

  private fun drawStatusPill(canvas: Canvas, left: Float, top: Float, width: Float, text: String, bg: Int) {
    val pill = RectF(left, top, left + width, top + 13.5f)
    canvas.drawRoundRect(pill, 6.7f, 6.7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg })
    val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 6.6f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
    }
    canvas.drawText(text, pill.centerX(), pill.top + 9.2f, tp)
  }

  private fun conditionColor(c: RoomCondition): Int = when (c) {
    RoomCondition.GOOD -> afterBg
    RoomCondition.FAIR -> beforeBg
    RoomCondition.ISSUE -> issueBg
    RoomCondition.FIXED -> detailBg
  }

  private fun drawSignatureBlockIfPresent(pager: Pager, contentW: Float, maxY: Float, job: Job) {
    val hasProvider = !job.providerSignaturePath.isNullOrBlank() && File(job.providerSignaturePath).exists()
    val hasClient = !job.clientSignaturePath.isNullOrBlank() && File(job.clientSignaturePath).exists()
    if (!hasProvider && !hasClient) return

    val blockH = 112f
    if (pager.y + blockH > maxY) pager.startNewPage(isCover = false)
    pager.y = drawSectionLabel(pager.canvas, "Sign-Off & Approval", pager.y + 4f, contentW)

    val colGap = 18f
    val colW = (contentW - colGap) / 2f
    pager.canvas?.let { c ->
      drawSingleSignatureBox(c, RectF(pageMargin, pager.y, pageMargin + colW, pager.y + 76f), "Completed By", job.providerSignerName, job.providerSignaturePath, job.signedAt)
      drawSingleSignatureBox(c, RectF(pageMargin + colW + colGap, pager.y, pageMargin + contentW, pager.y + 76f), "Client / Tenant", job.clientSignerName, job.clientSignaturePath, job.signedAt)
    }
    pager.y += 86f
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
    canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderColor; style = Paint.Style.STROKE; strokeWidth = 0.7f })

    canvas.drawText(roleLabel.uppercase(), rect.left + 10f, rect.top + 13f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = inkSecondary; textSize = 7.2f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    })

    val sigBmp = sigPath?.let { p ->
      val f = File(p)
      if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
    }
    if (sigBmp != null) {
      // Preserve signature aspect ratio cleanly inside the signature box!
      val availW = rect.width() - 24f
      val availH = rect.height() - 38f
      val ratio = minOf(availW / sigBmp.width.toFloat(), availH / sigBmp.height.toFloat())
      val dw = sigBmp.width * ratio
      val dh = sigBmp.height * ratio
      val dstLeft = rect.left + 12f + (availW - dw) / 2f
      val dstTop = rect.top + 17f + (availH - dh) / 2f
      canvas.drawBitmap(sigBmp, null, RectF(dstLeft, dstTop, dstLeft + dw, dstTop + dh), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
      sigBmp.recycle()
    }

    canvas.drawLine(rect.left + 10f, rect.bottom - 18f, rect.right - 10f, rect.bottom - 18f, Paint().apply { color = borderColor; strokeWidth = 0.6f })
    val label = buildList {
      if (signerName.isNotBlank()) add(signerName)
      if (sigBmp != null && signedAt != null) add(FormatUtils.shortDate(signedAt))
    }.joinToString(" · ").ifBlank { if (sigBmp != null) "Signed" else "Not signed" }
    drawSingleLineElided(canvas, label, rect.left + 10f, rect.bottom - 6.5f, rect.width() - 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkPrimary; textSize = 8f })
  }

  private fun drawPhotoSlot(
    canvas: Canvas,
    rect: RectF,
    photo: PhotoItem?,
    placeholderLabel: String,
    badgeTag: PhotoTag?,
    options: PdfExportOptions
  ) {
    val path = Path().apply { addRoundRect(rect, 8f, 8f, Path.Direction.CW) }
    if (photo == null) {
      canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg })
      canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderColor; style = Paint.Style.STROKE; strokeWidth = 0.8f })
      canvas.drawText(placeholderLabel, rect.centerX(), rect.centerY() + 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkSecondary; textSize = 9.5f; textAlign = Paint.Align.CENTER })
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

      if (options.burnTimestamp) {
        val barH = 16f
        canvas.drawRect(rect.left, rect.bottom - barH, rect.right, rect.bottom, Paint().apply { color = Color.argb(145, 0, 0, 0) })
        val stamp = buildString {
          append(FormatUtils.compactStamp(photo.capturedAt))
          if (options.includeLocation) {
            FormatUtils.formatCoords(photo.latitude, photo.longitude)?.let { append("  ·  $it") }
          }
        }
        drawSingleLineElided(canvas, stamp, rect.left + 6f, rect.bottom - 5.2f, rect.width() - 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE; textSize = 6.8f; typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        })
      }
      canvas.restore()
    } else {
      canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg })
    }
    canvas.drawRoundRect(rect, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderColor; style = Paint.Style.STROKE; strokeWidth = 0.6f })
    if (badgeTag != null) drawTagBadge(canvas, rect.left + 7f, rect.top + 7f, badgeTag)
  }

  private fun drawTagBadgeRightAligned(canvas: Canvas, rightX: Float, y: Float, tag: PhotoTag) {
    val bg = when (tag) {
      PhotoTag.BEFORE -> beforeBg
      PhotoTag.AFTER -> afterBg
      PhotoTag.ISSUE -> issueBg
      PhotoTag.NOTE -> detailBg
    }
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE; textSize = 6.6f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val tw = textPaint.measureText(tag.shortLabel)
    val width = maxOf(44f, tw + 14f)
    val pill = RectF(rightX - width, y, rightX, y + 14f)
    canvas.drawRoundRect(pill, 7f, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg })
    textPaint.textAlign = Paint.Align.CENTER
    canvas.drawText(tag.shortLabel, pill.centerX(), y + 9.4f, textPaint)
  }

  private fun drawTagBadge(canvas: Canvas, x: Float, y: Float, tag: PhotoTag) {
    val bg = when (tag) {
      PhotoTag.BEFORE -> beforeBg
      PhotoTag.AFTER -> afterBg
      PhotoTag.ISSUE -> issueBg
      PhotoTag.NOTE -> detailBg
    }
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE; textSize = 6.6f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val tw = textPaint.measureText(tag.shortLabel)
    val pill = RectF(x, y, x + tw + 11f, y + 14f)
    canvas.drawRoundRect(pill, 7f, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bg })
    canvas.drawText(tag.shortLabel, x + 5.5f, y + 9.4f, textPaint)
  }

  private fun drawCaptionUnder(canvas: Canvas, photo: PhotoItem?, x: Float, y: Float, maxW: Float) {
    if (photo == null) return
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = if (photo.caption.isBlank()) inkSecondary else inkPrimary
      textSize = 8.4f
    }
    drawWrappedText(canvas, photo.caption.ifBlank { FormatUtils.dateTimeStamp(photo.capturedAt) }, x, y, maxW, 10.5f, 2, paint)
  }

  private fun drawEmptyNotice(canvas: Canvas, y: Float, contentW: Float) {
    canvas.drawText("No photos added to this job yet.", pageMargin + contentW / 2f, y + 40f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = inkSecondary; textSize = 11f; textAlign = Paint.Align.CENTER
    })
  }

  private fun drawSingleLineElided(canvas: Canvas, text: String, x: Float, y: Float, maxW: Float, paint: Paint) {
    if (paint.measureText(text) <= maxW) {
      canvas.drawText(text, x, y, paint)
      return
    }
    var trimmed = text
    while (trimmed.isNotEmpty() && paint.measureText("$trimmed…") > maxW) trimmed = trimmed.dropLast(1)
    canvas.drawText("$trimmed…", x, y, paint)
  }

  private fun wrapLines(text: String, maxW: Float, maxLines: Int, paint: Paint): List<String> {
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
    return lines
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
    val lines = wrapLines(text, maxW, maxLines, paint)
    val wordCount = text.split(Regex("\\s+")).filter { it.isNotBlank() }.joinToString(" ").length
    val joinedLen = lines.joinToString(" ").length
    lines.forEachIndexed { i, line ->
      val finalLine = if (i == maxLines - 1 && wordCount > joinedLen && !line.endsWith("…")) "$line…" else line
      canvas.drawText(finalLine, x, startY + i * lineHeight, paint)
    }
  }

  private inner class Pager(
    private val pdf: PdfDocument?,
    private val pageW: Int,
    private val pageH: Int,
    private val job: Job,
    private val profile: BusinessProfile,
    private val options: PdfExportOptions,
    private val totalPagesKnown: Int
  ) {
    var pageNumber = 0
    private var currentPage: PdfDocument.Page? = null
    var canvas: Canvas? = null
    var y: Float = pageMargin

    fun startNewPage(isCover: Boolean) {
      finishCurrentPage()
      pageNumber++
      if (pdf != null) {
        val info = PdfDocument.PageInfo.Builder(pageW, pageH, pageNumber).create()
        val page = pdf.startPage(info)
        currentPage = page
        val c = page.canvas
        canvas = c
        c.drawColor(Color.WHITE)
        if (!isCover && pageNumber > 1) {
          c.drawText(job.title, pageMargin, pageMargin - 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkSecondary; textSize = 8.4f })
          val rightHdr = FormatUtils.shortDate(job.createdAt)
          c.drawText(rightHdr, pageW - pageMargin, pageMargin - 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkMuted; textSize = 8.2f; textAlign = Paint.Align.RIGHT })
          c.drawLine(pageMargin, pageMargin - 5f, pageW - pageMargin, pageMargin - 5f, Paint().apply { color = borderColor; strokeWidth = 0.5f })
          y = pageMargin + 12f
        } else {
          y = pageMargin
        }
      } else {
        y = if (!isCover && pageNumber > 1) pageMargin + 12f else pageMargin
      }
    }

    fun finishCurrentPage() {
      val page = currentPage ?: return
      val c = canvas ?: return
      val fy = pageH - pageMargin + 10f
      c.drawLine(pageMargin, fy - 14f, pageW - pageMargin, fy - 14f, Paint().apply { color = borderColor; strokeWidth = 0.5f })
      val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inkSecondary; textSize = 7.8f }
      val leftText = if (options.showFooterCredit) {
        "Made with JobProof  ·  Free & Offline"
      } else {
        profile.businessName.ifBlank { job.title }
      }
      c.drawText(leftText, pageMargin, fy, footerPaint)
      footerPaint.textAlign = Paint.Align.RIGHT
      val pageText = if (totalPagesKnown > 0) "Page $pageNumber of $totalPagesKnown" else "Page $pageNumber"
      c.drawText(pageText, pageW - pageMargin, fy, footerPaint)
      pdf?.finishPage(page)
      currentPage = null
      canvas = null
    }
  }
}
