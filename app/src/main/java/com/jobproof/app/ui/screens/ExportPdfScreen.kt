package com.jobproof.app.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobproof.app.data.BusinessProfile
import com.jobproof.app.data.FormatUtils
import com.jobproof.app.data.Job
import com.jobproof.app.data.PaperSize
import com.jobproof.app.data.PdfExportOptions
import com.jobproof.app.data.PdfLayout
import com.jobproof.app.data.PdfQuality
import com.jobproof.app.data.PdfReportGenerator
import com.jobproof.app.data.PhotoItem
import com.jobproof.app.data.PhotoStorage
import com.jobproof.app.ui.components.AppleSegmentedControl
import com.jobproof.app.ui.components.HairlineDivider
import com.jobproof.app.ui.components.InsetGroupedCard
import com.jobproof.app.ui.components.SectionHeader
import com.jobproof.app.ui.components.SignaturePadSheet
import com.jobproof.app.ui.theme.JPTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ExportPdfScreen(
  job: Job,
  photos: List<PhotoItem>,
  profile: BusinessProfile,
  photoStorage: PhotoStorage,
  pdfGenerator: PdfReportGenerator,
  onBack: () -> Unit,
  onSaveSignature: (role: String, signerName: String, bitmap: Bitmap) -> Unit,
  onRemoveSignature: (role: String) -> Unit,
  onSharePdf: (File) -> Unit,
  onSavePdf: (File) -> Unit
) {
  val colors = JPTheme.colors
  val scope = rememberCoroutineScope()

  var layout by remember { mutableStateOf(PdfLayout.BEFORE_AFTER) }
  var quality by remember { mutableStateOf(profile.qualityEnum) }
  var paperSize by remember { mutableStateOf(profile.paperSizeEnum) }
  var includeCoverPage by remember { mutableStateOf(true) }
  var burnTimestamp by remember { mutableStateOf(profile.burnTimestampOnExport) }
  var includeLocation by remember { mutableStateOf(profile.includeLocationInReport) }
  var showFooter by remember { mutableStateOf(profile.showFooterCredit) }
  var activeSignatureRole by remember { mutableStateOf<String?>(null) }

  var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var previewFileSize by remember { mutableStateOf<Long?>(null) }
  var previewPageCount by remember { mutableStateOf(1) }
  var isRendering by remember { mutableStateOf(false) }
  var lastPdfFile by remember { mutableStateOf<File?>(null) }

  val options = remember(layout, quality, paperSize, includeCoverPage, burnTimestamp, includeLocation, showFooter) {
    PdfExportOptions(
      layout = layout,
      quality = quality,
      paperSize = paperSize,
      includeCoverPage = includeCoverPage,
      burnTimestamp = burnTimestamp,
      includeLocation = includeLocation,
      showFooterCredit = showFooter
    )
  }

  LaunchedEffect(options, photos, profile, job.providerSignaturePath, job.clientSignaturePath, job.roomConditions, job.signedAt) {
    isRendering = true
    val result = withContext(Dispatchers.IO) {
      runCatching {
        val file = pdfGenerator.generateReport(job, photos, profile, options)
        val (bmp, pages) = renderFirstPagePreview(file)
        Triple(file, bmp, pages)
      }.getOrNull()
    }
    if (result != null) {
      lastPdfFile = result.first
      previewFileSize = result.first.length()
      previewBitmap = result.second
      previewPageCount = result.third
    }
    isRendering = false
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.background)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
      ) {
        IconButton(onClick = onBack) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            tint = colors.accent
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Export PDF",
            style = MaterialTheme.typography.titleLarge,
            color = colors.labelPrimary
          )
          val sizeLabel = previewFileSize?.let { FormatUtils.formatBytes(it) }
            ?: "~${FormatUtils.formatBytes(FormatUtils.estimatePdfBytes(photos.size, quality))}"
          Text(
            text = "$previewPageCount ${if (previewPageCount == 1) "page" else "pages"} · $sizeLabel",
            style = MaterialTheme.typography.labelSmall,
            color = colors.labelSecondary
          )
        }
      }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
      ) {
        // Real Live PDF Page 1 Preview
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
          ) {
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(paperSize.widthPt.toFloat() / paperSize.heightPt.toFloat())
                .shadow(
                  elevation = 16.dp,
                  shape = RoundedCornerShape(10.dp),
                  ambientColor = Color.Black.copy(alpha = 0.22f)
                ),
              shape = RoundedCornerShape(10.dp),
              color = Color.White,
              border = BorderStroke(0.5.dp, colors.separator)
            ) {
              Box(contentAlignment = Alignment.Center) {
                val bmp = previewBitmap
                if (bmp != null) {
                  Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "PDF Page 1 Preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                  )
                }
                if (isRendering) {
                  Box(
                    modifier = Modifier
                      .fillMaxSize()
                      .background(Color.White.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                  ) {
                    CircularProgressIndicator(
                      color = colors.accent,
                      strokeWidth = 2.5.dp,
                      modifier = Modifier.size(28.dp)
                    )
                  }
                }
              }
            }
          }
        }

        // Layout chooser
        item {
          Column {
            SectionHeader("Report Layout")
            InsetGroupedCard {
              PdfLayout.entries.forEachIndexed { idx, item ->
                val selected = layout == item
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clickable { layout = item }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = item.title,
                      style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                      ),
                      color = colors.labelPrimary
                    )
                    Text(
                      text = item.subtitle,
                      style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                      color = colors.labelSecondary
                    )
                  }
                  if (selected) {
                    Icon(
                      imageVector = Icons.Rounded.CheckCircle,
                      contentDescription = null,
                      tint = colors.accent,
                      modifier = Modifier.size(22.dp)
                    )
                  }
                }
                if (idx < PdfLayout.entries.lastIndex) HairlineDivider(16)
              }
            }
          }
        }

        // Paper & Quality
        item {
          Column {
            SectionHeader("Paper & File Size")
            AppleSegmentedControl(
              items = PaperSize.entries,
              selected = paperSize,
              label = { it.label },
              onSelect = { paperSize = it }
            )
            Spacer(modifier = Modifier.height(10.dp))
            AppleSegmentedControl(
              items = PdfQuality.entries,
              selected = quality,
              label = { it.label },
              onSelect = { quality = it }
            )
          }
        }

        // Sign-Off & Signatures
        item {
          Column {
            SectionHeader("Signatures (Optional)")
            InsetGroupedCard {
              SignatureRow(
                title = "Your Signature",
                signerName = job.providerSignerName.ifBlank { profile.businessName },
                signed = !job.providerSignaturePath.isNullOrBlank(),
                onClick = { activeSignatureRole = "provider" }
              )
              HairlineDivider(16)
              SignatureRow(
                title = "Client / Tenant Signature",
                signerName = job.clientSignerName.ifBlank { job.clientName },
                signed = !job.clientSignaturePath.isNullOrBlank(),
                onClick = { activeSignatureRole = "client" }
              )
            }
          }
        }

        // Report options
        item {
          Column {
            SectionHeader("Include in Report")
            InsetGroupedCard {
              ToggleRow(
                title = "Executive cover page",
                subtitle = "Hero photo, scorecard & color-coded room overview",
                checked = includeCoverPage,
                onCheckedChange = { includeCoverPage = it }
              )
              HairlineDivider(16)
              ToggleRow(
                title = "Date & time stamp on photos",
                checked = burnTimestamp,
                onCheckedChange = { burnTimestamp = it }
              )
              HairlineDivider(16)
              ToggleRow(
                title = "GPS location (if saved)",
                checked = includeLocation,
                onCheckedChange = { includeLocation = it }
              )
              HairlineDivider(16)
              ToggleRow(
                title = "Subtle \"Made with JobProof\" footer",
                subtitle = "Helps others discover this free app",
                checked = showFooter,
                onCheckedChange = { showFooter = it }
              )
            }
          }
        }
      }
    }

    // Bottom Share / Save Bar
    Surface(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 18.dp, vertical = 12.dp)
        .shadow(14.dp, CircleShape),
      shape = CircleShape,
      color = colors.glassFill,
      border = BorderStroke(0.75.dp, colors.glassBorder)
    ) {
      Row(
        modifier = Modifier.padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        Surface(
          modifier = Modifier
            .weight(1f)
            .height(48.dp),
          shape = CircleShape,
          color = colors.accent,
          onClick = {
            scope.launch {
              val file = lastPdfFile ?: withContext(Dispatchers.IO) {
                pdfGenerator.generateReport(job, photos, profile, options)
              }
              onSharePdf(file)
            }
          }
        ) {
          Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Rounded.Share, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Share PDF", style = MaterialTheme.typography.labelLarge, color = Color.White)
          }
        }

        Surface(
          modifier = Modifier.height(48.dp),
          shape = CircleShape,
          color = colors.surfaceElevated,
          border = BorderStroke(0.5.dp, colors.separator),
          onClick = {
            scope.launch {
              val file = lastPdfFile ?: withContext(Dispatchers.IO) {
                pdfGenerator.generateReport(job, photos, profile, options)
              }
              onSavePdf(file)
            }
          }
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Rounded.SaveAlt, null, tint = colors.labelPrimary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Save", style = MaterialTheme.typography.labelLarge, color = colors.labelPrimary)
          }
        }
      }
    }
  }

  val sigRole = activeSignatureRole
  if (sigRole != null) {
    val isProvider = sigRole == "provider"
    SignaturePadSheet(
      title = if (isProvider) "Your Signature" else "Client / Tenant Signature",
      initialName = if (isProvider) {
        job.providerSignerName.ifBlank { profile.businessName }
      } else {
        job.clientSignerName.ifBlank { job.clientName }
      },
      nameLabel = if (isProvider) "Your name" else "Client or tenant name",
      photoStorage = photoStorage,
      onDismiss = { activeSignatureRole = null },
      onSave = { name, bmp ->
        onSaveSignature(sigRole, name, bmp)
        activeSignatureRole = null
      },
      onClearExisting = if (
        (isProvider && !job.providerSignaturePath.isNullOrBlank()) ||
        (!isProvider && !job.clientSignaturePath.isNullOrBlank())
      ) {
        {
          onRemoveSignature(sigRole)
          activeSignatureRole = null
        }
      } else null
    )
  }
}

@Composable
private fun SignatureRow(
  title: String,
  signerName: String,
  signed: Boolean,
  onClick: () -> Unit
) {
  val colors = JPTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Icon(
      imageVector = if (signed) Icons.Rounded.CheckCircle else Icons.Rounded.Draw,
      contentDescription = null,
      tint = if (signed) colors.afterColor else colors.accent,
      modifier = Modifier.size(21.dp)
    )
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
        color = colors.labelPrimary
      )
      Text(
        text = if (signed) {
          if (signerName.isNotBlank()) "Signed by $signerName · Tap to re-sign" else "Signed · Tap to re-sign"
        } else "Tap to sign on screen",
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
        color = if (signed) colors.afterColor else colors.labelSecondary
      )
    }
  }
}

@Composable
private fun ToggleRow(
  title: String,
  subtitle: String? = null,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit
) {
  val colors = JPTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onCheckedChange(!checked) }
      .padding(horizontal = 16.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
        color = colors.labelPrimary
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
          color = colors.labelSecondary
        )
      }
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = colors.accent
      )
    )
  }
}

private fun renderFirstPagePreview(file: File): Pair<Bitmap?, Int> {
  val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
  return fd.use {
    val renderer = PdfRenderer(it)
    renderer.use { pdf ->
      val count = pdf.pageCount
      if (count <= 0) return@use null to 0
      val page = pdf.openPage(0)
      page.use { p ->
        val scale = 2
        val bmp = Bitmap.createBitmap(p.width * scale, p.height * scale, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.WHITE)
        p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        bmp to count
      }
    }
  }
}
