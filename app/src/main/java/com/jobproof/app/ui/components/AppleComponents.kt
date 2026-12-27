package com.jobproof.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobproof.app.data.PhotoTag
import com.jobproof.app.ui.theme.JPTheme

enum class AppTab(val label: String, val icon: ImageVector) {
  JOBS("Jobs", Icons.Rounded.FolderCopy),
  TEMPLATES("Templates", Icons.Rounded.ViewAgenda),
  SETTINGS("Settings", Icons.Rounded.Settings)
}

fun templateIconFor(iconName: String): ImageVector = when (iconName) {
  "cleaning" -> Icons.Rounded.CleaningServices
  "home" -> Icons.Rounded.Home
  "repair" -> Icons.Rounded.Build
  "car" -> Icons.Rounded.DirectionsCar
  "leaf" -> Icons.Rounded.Eco
  "camera" -> Icons.Rounded.PhotoCamera
  else -> Icons.Rounded.AutoAwesome
}

fun tagColorFor(tag: PhotoTag, colors: com.jobproof.app.ui.theme.JobProofColors): Color = when (tag) {
  PhotoTag.BEFORE -> colors.beforeColor
  PhotoTag.AFTER -> colors.afterColor
  PhotoTag.ISSUE -> colors.issueColor
  PhotoTag.NOTE -> colors.detailColor
}

/**
 * Floating translucent pill dock inspired by Apple's Liquid Glass tab bar,
 * paired with an ergonomic circular quick-create button on the right.
 */
@Composable
fun FloatingGlassTabBar(
  selectedTab: AppTab,
  onSelectTab: (AppTab) -> Unit,
  onNewJob: () -> Unit,
  modifier: Modifier = Modifier
) {
  val colors = JPTheme.colors
  val haptic = LocalHapticFeedback.current
  val tabs = AppTab.entries
  val selectedIndex = tabs.indexOf(selectedTab)

  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 20.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Surface(
      modifier = Modifier
        .weight(1f)
        .height(62.dp)
        .shadow(
          elevation = if (colors.isDark) 18.dp else 14.dp,
          shape = CircleShape,
          ambientColor = Color.Black.copy(alpha = 0.25f),
          spotColor = Color.Black.copy(alpha = 0.22f)
        ),
      shape = CircleShape,
      color = colors.glassFill,
      border = BorderStroke(0.75.dp, colors.glassBorder)
    ) {
      BoxWithConstraints(
        modifier = Modifier
          .fillMaxWidth()
          .padding(5.dp)
      ) {
        val slotWidth = maxWidth / tabs.size
        val pillOffset by animateDpAsState(
          targetValue = slotWidth * selectedIndex,
          animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
          ),
          label = "tabPillOffset"
        )

        Box(
          modifier = Modifier
            .offset(x = pillOffset)
            .width(slotWidth)
            .fillMaxHeight()
            .clip(CircleShape)
            .background(
              if (colors.isDark) Color.White.copy(alpha = 0.14f)
              else Color.Black.copy(alpha = 0.065f)
            )
        )

        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
          tabs.forEach { tab ->
            val selected = tab == selectedTab
            val tint by animateColorAsState(
              targetValue = if (selected) colors.accent else colors.labelSecondary,
              label = "tabTint"
            )
            Column(
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(CircleShape)
                .clickable(
                  interactionSource = remember { MutableInteractionSource() },
                  indication = null
                ) {
                  if (!selected) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onSelectTab(tab)
                },
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center
            ) {
              Icon(
                imageVector = tab.icon,
                contentDescription = tab.label,
                tint = tint,
                modifier = Modifier.size(21.dp)
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = tab.label,
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                  fontSize = 10.5.sp
                ),
                color = tint,
                maxLines = 1
              )
            }
          }
        }
      }
    }

    // Detached circular + button (Apple iOS 26 search/action pattern)
    Surface(
      modifier = Modifier
        .size(62.dp)
        .shadow(
          elevation = 14.dp,
          shape = CircleShape,
          ambientColor = colors.accent.copy(alpha = 0.35f),
          spotColor = colors.accent.copy(alpha = 0.45f)
        ),
      shape = CircleShape,
      color = colors.accent,
      onClick = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onNewJob()
      }
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Rounded.Add,
          contentDescription = "New Job",
          tint = Color.White,
          modifier = Modifier.size(28.dp)
        )
      }
    }
  }
}

@Composable
fun InsetGroupedCard(
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit
) {
  val colors = JPTheme.colors
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = colors.surface,
    border = BorderStroke(0.5.dp, colors.separator)
  ) {
    Column(content = content)
  }
}

@Composable
fun SectionHeader(
  text: String,
  modifier: Modifier = Modifier,
  trailing: (@Composable () -> Unit)? = null
) {
  val colors = JPTheme.colors
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 4.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = text.uppercase(),
      style = MaterialTheme.typography.labelSmall.copy(
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.6.sp
      ),
      color = colors.labelSecondary
    )
    trailing?.invoke()
  }
}

@Composable
fun HairlineDivider(indentStartDp: Int = 16) {
  HorizontalDivider(
    modifier = Modifier.padding(start = indentStartDp.dp),
    thickness = 0.5.dp,
    color = JPTheme.colors.separator
  )
}

@Composable
fun AppleSettingsRow(
  icon: ImageVector,
  iconBg: Color,
  title: String,
  subtitle: String? = null,
  value: String? = null,
  showChevron: Boolean = false,
  destructive: Boolean = false,
  onClick: (() -> Unit)? = null
) {
  val colors = JPTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(32.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(iconBg),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(18.dp)
      )
    }
    Spacer(modifier = Modifier.width(13.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        color = if (destructive) colors.destructive else colors.labelPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
          color = colors.labelSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis
        )
      }
    }
    if (!value.isNullOrBlank()) {
      Text(
        text = value,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.labelSecondary,
        modifier = Modifier.padding(end = if (showChevron) 4.dp else 0.dp)
      )
    }
    if (showChevron) {
      Icon(
        imageVector = Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = colors.labelTertiary,
        modifier = Modifier.size(20.dp)
      )
    }
  }
}

@Composable
fun <T> AppleSegmentedControl(
  items: List<T>,
  selected: T,
  label: (T) -> String,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier
) {
  val colors = JPTheme.colors
  val haptic = LocalHapticFeedback.current
  val index = items.indexOf(selected).coerceAtLeast(0)

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .height(38.dp)
      .clip(RoundedCornerShape(11.dp))
      .background(colors.surfaceSubtle)
      .padding(3.dp)
  ) {
    val segWidth = maxWidth / items.size
    val offset by animateDpAsState(
      targetValue = segWidth * index,
      animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
      label = "segmentOffset"
    )
    Box(
      modifier = Modifier
        .offset(x = offset)
        .width(segWidth)
        .fillMaxHeight()
        .shadow(if (colors.isDark) 0.dp else 2.dp, RoundedCornerShape(8.5.dp))
        .clip(RoundedCornerShape(8.5.dp))
        .background(if (colors.isDark) colors.surfaceElevated else Color.White)
    )
    Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
      items.forEach { item ->
        val active = item == selected
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null
            ) {
              if (!active) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onSelect(item)
            },
          contentAlignment = Alignment.Center
        ) {
          Text(
            text = label(item),
            style = MaterialTheme.typography.labelMedium.copy(
              fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
              fontSize = 13.sp
            ),
            color = if (active) colors.labelPrimary else colors.labelSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
        }
      }
    }
  }
}

@Composable
fun TagPill(
  text: String,
  color: Color,
  modifier: Modifier = Modifier
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(99.dp))
      .background(color)
      .padding(horizontal = 8.dp, vertical = 3.dp)
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall.copy(
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.4.sp
      ),
      color = Color.White,
      maxLines = 1
    )
  }
}

@Composable
fun EmptyStateView(
  icon: ImageVector,
  title: String,
  message: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val colors = JPTheme.colors
  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 32.dp, vertical = 40.dp),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Box(
      modifier = Modifier
        .size(64.dp)
        .clip(RoundedCornerShape(20.dp))
        .background(colors.accentSoft),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = colors.accent,
        modifier = Modifier.size(30.dp)
      )
    }
    Spacer(modifier = Modifier.height(16.dp))
    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge,
      color = colors.labelPrimary,
      textAlign = TextAlign.Center
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      color = colors.labelSecondary,
      textAlign = TextAlign.Center
    )
    if (actionLabel != null && onAction != null) {
      Spacer(modifier = Modifier.height(20.dp))
      Box(
        modifier = Modifier
          .clip(CircleShape)
          .background(colors.accent)
          .clickable(onClick = onAction)
          .padding(horizontal = 24.dp, vertical = 12.dp)
      ) {
        Text(
          text = actionLabel,
          style = MaterialTheme.typography.labelLarge,
          color = Color.White
        )
      }
    }
  }
}
