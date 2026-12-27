package com.jobproof.app.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobproof.app.data.BeforeAfterPair
import com.jobproof.app.data.FormatUtils
import com.jobproof.app.data.PhotoItem
import com.jobproof.app.data.PhotoStorage
import com.jobproof.app.data.PhotoTag
import com.jobproof.app.data.RoomCondition
import com.jobproof.app.ui.theme.JPTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun LocalThumbnail(
  path: String?,
  photoStorage: PhotoStorage,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  contentScale: ContentScale = ContentScale.Crop
) {
  val colors = JPTheme.colors
  var bitmap by remember(path) { mutableStateOf<Bitmap?>(null) }

  LaunchedEffect(path) {
    if (path.isNullOrBlank()) {
      bitmap = null
    } else {
      bitmap = withContext(Dispatchers.IO) { photoStorage.loadThumbnail(path) }
    }
  }

  val loaded = bitmap
  if (loaded != null && !loaded.isRecycled) {
    Image(
      bitmap = loaded.asImageBitmap(),
      contentDescription = contentDescription,
      contentScale = contentScale,
      modifier = modifier
    )
  } else {
    Box(
      modifier = modifier.background(colors.surfaceSubtle),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = Icons.Rounded.Image,
        contentDescription = null,
        tint = colors.labelTertiary,
        modifier = Modifier.size(22.dp)
      )
    }
  }
}

@Composable
fun PhotoGridCard(
  photo: PhotoItem,
  photoStorage: PhotoStorage,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val colors = JPTheme.colors
  Surface(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(16.dp),
    color = colors.surface,
    border = BorderStroke(0.5.dp, colors.separator)
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(1.12f)
      ) {
        LocalThumbnail(
          path = photo.thumbPath,
          photoStorage = photoStorage,
          contentDescription = photo.caption.ifBlank { photo.room },
          modifier = Modifier.fillMaxSize()
        )
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .align(Alignment.BottomCenter)
            .background(
              Brush.verticalGradient(
                listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
              )
            )
        )
        TagPill(
          text = photo.tag.shortLabel,
          color = tagColorFor(photo.tag, colors),
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(8.dp)
        )
        Text(
          text = FormatUtils.compactStamp(photo.capturedAt),
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
          color = Color.White.copy(alpha = 0.92f),
          modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(horizontal = 8.dp, vertical = 6.dp),
          maxLines = 1
        )
      }
      Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
        Text(
          text = photo.room,
          style = MaterialTheme.typography.labelSmall,
          color = colors.labelSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Text(
          text = photo.caption.ifBlank { "Tap to add note or markup" },
          style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
          color = if (photo.caption.isBlank()) colors.labelTertiary else colors.labelPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
  }
}

@Composable
fun BeforeAfterPairCard(
  pair: BeforeAfterPair,
  roomCondition: RoomCondition? = null,
  photoStorage: PhotoStorage,
  onPhotoClick: (PhotoItem) -> Unit,
  onAddMissing: (room: String, tag: PhotoTag) -> Unit,
  onSharePairImage: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val colors = JPTheme.colors
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = colors.surface,
    border = BorderStroke(0.5.dp, colors.separator)
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          Text(
            text = pair.room,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = colors.labelPrimary
          )
          if (roomCondition != null) {
            val cColor = when (roomCondition) {
              RoomCondition.GOOD -> colors.afterColor
              RoomCondition.FAIR -> colors.beforeColor
              RoomCondition.ISSUE -> colors.issueColor
              RoomCondition.FIXED -> colors.detailColor
            }
            TagPill(text = roomCondition.shortLabel, color = cColor)
          }
        }
        if (onSharePairImage != null && (pair.before != null || pair.after != null)) {
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(99.dp))
              .background(colors.accentSoft)
              .clickable(onClick = onSharePairImage)
              .padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Icon(
              imageVector = Icons.Rounded.IosShare,
              contentDescription = "Share pair image",
              tint = colors.accent,
              modifier = Modifier.size(13.dp)
            )
            Text(
              text = "Share",
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.5.sp
              ),
              color = colors.accent
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        PairSlot(
          photo = pair.before,
          tag = PhotoTag.BEFORE,
          photoStorage = photoStorage,
          modifier = Modifier.weight(1f),
          onClick = {
            if (pair.before != null) onPhotoClick(pair.before)
            else onAddMissing(pair.room, PhotoTag.BEFORE)
          }
        )
        PairSlot(
          photo = pair.after,
          tag = PhotoTag.AFTER,
          photoStorage = photoStorage,
          modifier = Modifier.weight(1f),
          onClick = {
            if (pair.after != null) onPhotoClick(pair.after)
            else onAddMissing(pair.room, PhotoTag.AFTER)
          }
        )
      }
    }
  }
}

@Composable
private fun PairSlot(
  photo: PhotoItem?,
  tag: PhotoTag,
  photoStorage: PhotoStorage,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val colors = JPTheme.colors
  Box(
    modifier = modifier
      .aspectRatio(1.08f)
      .clip(RoundedCornerShape(12.dp))
      .background(colors.surfaceSubtle)
      .clickable(onClick = onClick)
  ) {
    if (photo != null) {
      LocalThumbnail(
        path = photo.thumbPath,
        photoStorage = photoStorage,
        contentDescription = "${tag.label} photo",
        modifier = Modifier.fillMaxSize()
      )
      if (photo.caption.isNotBlank()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.BottomCenter)
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 7.dp, vertical = 4.dp)
        ) {
          Text(
            text = photo.caption,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    } else {
      Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
      ) {
        Icon(
          imageVector = Icons.Rounded.AddAPhoto,
          contentDescription = null,
          tint = colors.labelTertiary,
          modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Add ${tag.label}",
          style = MaterialTheme.typography.labelSmall,
          color = colors.labelSecondary
        )
      }
    }
    TagPill(
      text = tag.shortLabel,
      color = tagColorFor(tag, colors),
      modifier = Modifier
        .align(Alignment.TopStart)
        .padding(6.dp)
    )
  }
}
