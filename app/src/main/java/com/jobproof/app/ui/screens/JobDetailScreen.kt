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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobproof.app.data.FormatUtils
import com.jobproof.app.data.Job
import com.jobproof.app.data.PhotoItem
import com.jobproof.app.data.PhotoStorage
import com.jobproof.app.data.PhotoTag
import com.jobproof.app.data.RoomCondition
import com.jobproof.app.data.BeforeAfterPair
import com.jobproof.app.ui.components.AppleSegmentedControl
import com.jobproof.app.ui.components.BeforeAfterPairCard
import com.jobproof.app.ui.components.EmptyStateView
import com.jobproof.app.ui.components.InsetGroupedCard
import com.jobproof.app.ui.components.PhotoGridCard
import com.jobproof.app.ui.components.tagColorFor
import com.jobproof.app.ui.theme.JPTheme

private enum class JobViewMode(val label: String) {
  PAIRS("Before & After"),
  ALL("All Photos")
}

@Composable
fun JobDetailScreen(
  job: Job,
  photos: List<PhotoItem>,
  photoStorage: PhotoStorage,
  onBack: () -> Unit,
  onEditJob: () -> Unit,
  onDeleteJob: () -> Unit,
  onCapturePhoto: (room: String, tag: PhotoTag, ghostRef: PhotoItem?) -> Unit,
  onPickGallery: (room: String, tag: PhotoTag) -> Unit,
  onOpenPhoto: (PhotoItem) -> Unit,
  onSharePairImage: (BeforeAfterPair) -> Unit,
  onSetRoomCondition: (room: String, condition: RoomCondition?) -> Unit,
  onOpenExport: () -> Unit
) {
  val colors = JPTheme.colors
  var selectedRoom by remember(job.id) { mutableStateOf("All") }
  var captureRoom by remember(job.id) { mutableStateOf(job.rooms.firstOrNull() ?: "General") }
  var captureTag by remember(job.id) { mutableStateOf(PhotoTag.BEFORE) }
  var viewMode by remember(job.id) { mutableStateOf(JobViewMode.PAIRS) }
  var menuExpanded by remember { mutableStateOf(false) }
  var showDeleteDialog by remember { mutableStateOf(false) }

  val filteredPhotos = remember(photos, selectedRoom) {
    if (selectedRoom == "All") photos else photos.filter { it.room == selectedRoom }
  }
  val pairs = remember(job.rooms, filteredPhotos) {
    FormatUtils.buildBeforeAfterPairs(
      if (selectedRoom == "All") job.rooms else listOf(selectedRoom),
      filteredPhotos
    )
  }
  val otherPhotos = remember(filteredPhotos) {
    filteredPhotos.filter { it.tag == PhotoTag.ISSUE || it.tag == PhotoTag.NOTE }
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
      // Top navigation bar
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
            text = job.title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.labelPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          val sub = buildList {
            if (job.clientName.isNotBlank()) add(job.clientName)
            add("${photos.size} ${if (photos.size == 1) "photo" else "photos"}")
          }.joinToString(" · ")
          Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall,
            color = colors.labelSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
        // Export PDF shortcut pill
        Surface(
          shape = CircleShape,
          color = colors.accent,
          onClick = onOpenExport
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Rounded.PictureAsPdf,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = "PDF",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = Color.White
            )
          }
        }
        Box {
          IconButton(onClick = { menuExpanded = true }) {
            Icon(Icons.Rounded.MoreHoriz, contentDescription = "More", tint = colors.labelPrimary)
          }
          DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false }
          ) {
            DropdownMenuItem(
              text = { Text("Edit Job Details") },
              leadingIcon = { Icon(Icons.Rounded.Edit, null) },
              onClick = {
                menuExpanded = false
                onEditJob()
              }
            )
            DropdownMenuItem(
              text = { Text("Delete Job", color = colors.destructive) },
              leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = colors.destructive) },
              onClick = {
                menuExpanded = false
                showDeleteDialog = true
              }
            )
          }
        }
      }

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 152.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        // Optional address/notes header card
        if (job.address.isNotBlank() || job.notes.isNotBlank()) {
          item {
            InsetGroupedCard {
              Column(modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp)) {
                if (job.address.isNotBlank()) {
                  Text(
                    text = job.address,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = colors.labelPrimary
                  )
                }
                if (job.notes.isNotBlank()) {
                  if (job.address.isNotBlank()) Spacer(modifier = Modifier.height(3.dp))
                  Text(
                    text = job.notes,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                    color = colors.labelSecondary
                  )
                }
              }
            }
          }
        }

        // Room Filter Pills
        item {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            val allRooms = listOf("All") + job.rooms
            allRooms.forEach { room ->
              val active = selectedRoom == room
              val count = if (room == "All") photos.size else photos.count { it.room == room }
              Surface(
                shape = CircleShape,
                color = if (active) colors.labelPrimary else colors.surface,
                border = if (active) null else BorderStroke(0.5.dp, colors.separator),
                onClick = {
                  selectedRoom = room
                  if (room != "All") captureRoom = room
                }
              ) {
                Text(
                  text = "$room ($count)",
                  style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                  color = if (active) colors.background else colors.labelPrimary,
                  modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                )
              }
            }
          }
        }

        // Segmented Control
        item {
          AppleSegmentedControl(
            items = JobViewMode.entries,
            selected = viewMode,
            label = { it.label },
            onSelect = { viewMode = it }
          )
        }

        // Room Condition Rating (shown when a specific room is selected!)
        if (selectedRoom != "All") {
          item {
            val activeCondition = job.roomConditions[selectedRoom]
            InsetGroupedCard {
              Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                Text(
                  text = "$selectedRoom condition (optional)",
                  style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = colors.labelSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                  RoomCondition.entries.forEach { cond ->
                    val selected = activeCondition == cond
                    val cColor = when (cond) {
                      RoomCondition.GOOD -> colors.afterColor
                      RoomCondition.FAIR -> colors.beforeColor
                      RoomCondition.ISSUE -> colors.issueColor
                      RoomCondition.FIXED -> colors.detailColor
                    }
                    Box(
                      modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (selected) cColor else colors.surfaceSubtle)
                        .clickable { onSetRoomCondition(selectedRoom, if (selected) null else cond) }
                        .padding(vertical = 7.dp),
                      contentAlignment = Alignment.Center
                    ) {
                      Text(
                        text = cond.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                          fontWeight = FontWeight.SemiBold,
                          fontSize = 11.5.sp
                        ),
                        color = if (selected) Color.White else colors.labelSecondary,
                        maxLines = 1
                      )
                    }
                  }
                }
              }
            }
          }
        }

        if (filteredPhotos.isEmpty()) {
          item {
            InsetGroupedCard {
              EmptyStateView(
                icon = Icons.Rounded.CameraAlt,
                title = "Ready to capture",
                message = "Pick Before, After, or Issue below and tap Camera or Gallery. Everything stays offline."
              )
            }
          }
        } else if (viewMode == JobViewMode.PAIRS) {
          items(pairs.withIndex().toList(), key = { (idx, p) -> "${p.room}_$idx" }) { (_, pair) ->
            BeforeAfterPairCard(
              pair = pair,
              roomCondition = job.roomConditions[pair.room],
              photoStorage = photoStorage,
              onPhotoClick = onOpenPhoto,
              onAddMissing = { room, tag ->
                captureRoom = room
                captureTag = tag
                val ghostRef = if (tag == PhotoTag.AFTER) pair.before else null
                onCapturePhoto(room, tag, ghostRef)
              },
              onSharePairImage = { onSharePairImage(pair) }
            )
          }
          if (otherPhotos.isNotEmpty()) {
            item {
              Text(
                text = "ISSUES & DETAILS",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.labelSecondary,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp)
              )
            }
            items(otherPhotos.chunked(2)) { rowItems ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
              ) {
                rowItems.forEach { photo ->
                  PhotoGridCard(
                    photo = photo,
                    photoStorage = photoStorage,
                    onClick = { onOpenPhoto(photo) },
                    modifier = Modifier.weight(1f)
                  )
                }
                if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
              }
            }
          }
        } else {
          items(filteredPhotos.chunked(2)) { rowItems ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
              rowItems.forEach { photo ->
                PhotoGridCard(
                  photo = photo,
                  photoStorage = photoStorage,
                  onClick = { onOpenPhoto(photo) },
                  modifier = Modifier.weight(1f)
                )
              }
              if (rowItems.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }
    }

    // Floating Glass Capture Dock at Bottom
    Surface(
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 12.dp)
        .shadow(
          elevation = if (colors.isDark) 20.dp else 14.dp,
          shape = RoundedCornerShape(26.dp),
          ambientColor = Color.Black.copy(alpha = 0.25f)
        ),
      shape = RoundedCornerShape(26.dp),
      color = colors.glassFill,
      border = BorderStroke(0.75.dp, colors.glassBorder)
    ) {
      Column(modifier = Modifier.padding(12.dp)) {
        // Quick tag selector
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
          PhotoTag.entries.forEach { tag ->
            val active = captureTag == tag
            val tagColor = tagColorFor(tag, colors)
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(CircleShape)
                .background(
                  if (active) tagColor else colors.surfaceSubtle
                )
                .clickable { captureTag = tag }
                .padding(vertical = 6.dp),
              contentAlignment = Alignment.Center
            ) {
              Text(
                text = tag.label,
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 11.5.sp
                ),
                color = if (active) Color.White else colors.labelSecondary,
                maxLines = 1
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
          Surface(
            modifier = Modifier
              .weight(1f)
              .height(48.dp),
            shape = CircleShape,
            color = colors.accent,
            onClick = {
              val ghostRef = if (captureTag == PhotoTag.AFTER) {
                pairs.lastOrNull { it.room == captureRoom && it.before != null && it.after == null }?.before
                  ?: photos.lastOrNull { it.room == captureRoom && it.tag == PhotoTag.BEFORE }
              } else null
              onCapturePhoto(captureRoom, captureTag, ghostRef)
            }
          ) {
            Row(
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Rounded.CameraAlt,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(19.dp)
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Take ${captureTag.label}",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 1
              )
            }
          }

          Surface(
            modifier = Modifier.height(48.dp),
            shape = CircleShape,
            color = colors.surfaceElevated,
            border = BorderStroke(0.5.dp, colors.separator),
            onClick = { onPickGallery(captureRoom, captureTag) }
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 18.dp),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically
            ) {
              Icon(
                imageVector = Icons.Rounded.PhotoLibrary,
                contentDescription = "Add from Gallery",
                tint = colors.labelPrimary,
                modifier = Modifier.size(19.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Gallery",
                style = MaterialTheme.typography.labelLarge,
                color = colors.labelPrimary
              )
            }
          }
        }
      }
    }
  }

  if (showDeleteDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      title = { Text("Delete \"${job.title}\"?") },
      text = { Text("All ${photos.size} photos in this job will be permanently removed from your phone.") },
      confirmButton = {
        TextButton(onClick = {
          showDeleteDialog = false
          onDeleteJob()
        }) {
          Text("Delete", color = colors.destructive)
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
      }
    )
  }
}
