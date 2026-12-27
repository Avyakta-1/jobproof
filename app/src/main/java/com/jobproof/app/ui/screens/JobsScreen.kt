package com.jobproof.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobproof.app.data.FormatUtils
import com.jobproof.app.data.Job
import com.jobproof.app.data.JobStatus
import com.jobproof.app.data.JobTemplate
import com.jobproof.app.data.PhotoItem
import com.jobproof.app.data.PhotoStorage
import com.jobproof.app.data.PhotoTag
import com.jobproof.app.ui.components.EmptyStateView
import com.jobproof.app.ui.components.InsetGroupedCard
import com.jobproof.app.ui.components.LocalThumbnail
import com.jobproof.app.ui.components.SectionHeader
import com.jobproof.app.ui.components.templateIconFor
import com.jobproof.app.ui.theme.JPTheme

@Composable
fun JobsScreen(
  jobs: List<Job>,
  photosByJob: Map<String, List<PhotoItem>>,
  templates: List<JobTemplate>,
  photoStorage: PhotoStorage,
  showBackupReminder: Boolean,
  onBackupNow: () -> Unit,
  onDismissBackupReminder: () -> Unit,
  onOpenJob: (Job) -> Unit,
  onQuickStartTemplate: (JobTemplate) -> Unit,
  onNewJob: () -> Unit
) {
  val colors = JPTheme.colors
  var query by remember { mutableStateOf("") }

  val filteredJobs = remember(jobs, query) {
    val q = query.trim().lowercase()
    if (q.isEmpty()) jobs
    else jobs.filter {
      it.title.lowercase().contains(q) ||
        it.clientName.lowercase().contains(q) ||
        it.address.lowercase().contains(q)
    }
  }

  val totalPhotos = remember(photosByJob) { photosByJob.values.sumOf { it.size } }
  val readyCount = remember(jobs) { jobs.count { it.status == JobStatus.READY || it.status == JobStatus.SENT } }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.background)
      .statusBarsPadding(),
    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    // Large Title Header
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = "JobProof",
          style = MaterialTheme.typography.displayLarge,
          color = colors.labelPrimary
        )
        Surface(
          shape = CircleShape,
          color = colors.accentSoft
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Rounded.Lock,
              contentDescription = null,
              tint = colors.accent,
              modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Offline · Free",
              style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
              color = colors.accent
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = "Turn job photos into clean PDF reports in seconds.",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.labelSecondary
      )
    }

    // Apple-style Search Bar
    item {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
        border = BorderStroke(0.5.dp, colors.separator)
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 13.dp, vertical = 11.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = colors.labelSecondary,
            modifier = Modifier.size(19.dp)
          )
          Spacer(modifier = Modifier.width(9.dp))
          Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
              Text(
                text = "Search jobs, clients, or addresses",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                color = colors.labelTertiary
              )
            }
            BasicTextField(
              value = query,
              onValueChange = { query = it },
              singleLine = true,
              textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 15.sp,
                color = colors.labelPrimary
              ),
              cursorBrush = SolidColor(colors.accent),
              modifier = Modifier.fillMaxWidth()
            )
          }
          if (query.isNotEmpty()) {
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Clear",
              tint = colors.labelSecondary,
              modifier = Modifier
                .size(18.dp)
                .clickable { query = "" }
            )
          }
        }
      }
    }

    // Calm Backup Reminder Banner (when 2+ jobs & no backup in 30 days)
    if (showBackupReminder) {
      item {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = colors.accentSoft,
          border = BorderStroke(0.5.dp, colors.accent.copy(alpha = 0.3f))
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Rounded.Archive,
              contentDescription = null,
              tint = colors.accent,
              modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Save a backup?",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                color = colors.labelPrimary
              )
              Text(
                text = "Keep a .zip copy in Drive or Files in case you switch phones.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.labelSecondary
              )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = "Backup",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = colors.accent,
              modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onBackupNow)
                .padding(horizontal = 8.dp, vertical = 5.dp)
            )
            Icon(
              imageVector = Icons.Rounded.Close,
              contentDescription = "Dismiss",
              tint = colors.labelSecondary,
              modifier = Modifier
                .size(18.dp)
                .clickable(onClick = onDismissBackupReminder)
            )
          }
        }
      }
    }

    // Summary Glance Strip
    if (jobs.isNotEmpty()) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          StatPillCard(
            value = jobs.size.toString(),
            label = if (jobs.size == 1) "Job" else "Jobs",
            modifier = Modifier.weight(1f)
          )
          StatPillCard(
            value = totalPhotos.toString(),
            label = if (totalPhotos == 1) "Photo" else "Photos",
            modifier = Modifier.weight(1f)
          )
          StatPillCard(
            value = readyCount.toString(),
            label = "Sent / Ready",
            modifier = Modifier.weight(1f)
          )
        }
      }
    }

    // Quick Start Templates
    item {
      Column {
        SectionHeader("Quick Start")
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
          templates.take(5).forEach { template ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = colors.surface,
              border = BorderStroke(0.5.dp, colors.separator),
              onClick = { onQuickStartTemplate(template) }
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = templateIconFor(template.iconName),
                  contentDescription = null,
                  tint = colors.accent,
                  modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                  text = template.name,
                  style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                  color = colors.labelPrimary,
                  maxLines = 1
                )
              }
            }
          }
        }
      }
    }

    // Jobs List
    if (filteredJobs.isEmpty()) {
      item {
        InsetGroupedCard {
          if (jobs.isEmpty()) {
            EmptyStateView(
              icon = Icons.Rounded.AddAPhoto,
              title = "No jobs yet",
              message = "Start a job, snap Before & After photos, and export a neat PDF in under a minute.",
              actionLabel = "Create First Job",
              onAction = onNewJob
            )
          } else {
            EmptyStateView(
              icon = Icons.Rounded.Search,
              title = "No matches",
              message = "Nothing matches \"$query\" on this phone."
            )
          }
        }
      }
    } else {
      item {
        SectionHeader(
          text = if (query.isBlank()) "Recent Jobs" else "Results (${filteredJobs.size})"
        )
      }
      items(filteredJobs, key = { it.id }) { job ->
        val jobPhotos = photosByJob[job.id].orEmpty()
        JobRowCard(
          job = job,
          photos = jobPhotos,
          photoStorage = photoStorage,
          onClick = { onOpenJob(job) }
        )
      }
    }
  }
}

@Composable
private fun StatPillCard(
  value: String,
  label: String,
  modifier: Modifier = Modifier
) {
  val colors = JPTheme.colors
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = colors.surface,
    border = BorderStroke(0.5.dp, colors.separator)
  ) {
    Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp)) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge.copy(
          fontSize = 22.sp,
          fontWeight = FontWeight.Bold
        ),
        color = colors.labelPrimary
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = colors.labelSecondary,
        maxLines = 1
      )
    }
  }
}

@Composable
private fun JobRowCard(
  job: Job,
  photos: List<PhotoItem>,
  photoStorage: PhotoStorage,
  onClick: () -> Unit
) {
  val colors = JPTheme.colors
  val cover = photos.lastOrNull()
  val beforeCount = photos.count { it.tag == PhotoTag.BEFORE }
  val afterCount = photos.count { it.tag == PhotoTag.AFTER }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(18.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(18.dp),
    color = colors.surface,
    border = BorderStroke(0.5.dp, colors.separator)
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(13.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      if (cover != null) {
        LocalThumbnail(
          path = cover.thumbPath,
          photoStorage = photoStorage,
          contentDescription = job.title,
          modifier = Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(13.dp))
        )
      } else {
        Box(
          modifier = Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(colors.accentSoft),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Rounded.PictureAsPdf,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(26.dp)
          )
        }
      }

      Spacer(modifier = Modifier.width(13.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = job.title,
          style = MaterialTheme.typography.titleMedium,
          color = colors.labelPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        val subtitle = buildList {
          if (job.clientName.isNotBlank()) add(job.clientName)
          if (job.address.isNotBlank()) add(job.address)
          if (isEmpty()) add(FormatUtils.shortDate(job.updatedAt))
        }.joinToString(" · ")
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
          color = colors.labelSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Text(
            text = "${photos.size} ${if (photos.size == 1) "photo" else "photos"}",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = colors.labelPrimary
          )
          if (beforeCount > 0 || afterCount > 0) {
            Text(
              text = "$beforeCount before · $afterCount after",
              style = MaterialTheme.typography.labelSmall,
              color = colors.labelSecondary
            )
          }
          if (job.status == JobStatus.SENT) {
            Box(
              modifier = Modifier
                .clip(CircleShape)
                .background(colors.afterColor.copy(alpha = 0.14f))
                .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
              Text(
                text = "Sent",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontSize = 10.sp,
                  fontWeight = FontWeight.SemiBold
                ),
                color = colors.afterColor
              )
            }
          }
        }
      }

      Icon(
        imageVector = Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = colors.labelTertiary,
        modifier = Modifier.size(20.dp)
      )
    }
  }
}
