package com.jobproof.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobproof.app.data.JobTemplate
import com.jobproof.app.ui.components.HairlineDivider
import com.jobproof.app.ui.components.InsetGroupedCard
import com.jobproof.app.ui.components.SectionHeader
import com.jobproof.app.ui.components.templateIconFor
import com.jobproof.app.ui.theme.JPTheme

@Composable
fun TemplatesScreen(
  builtInTemplates: List<JobTemplate>,
  customTemplates: List<JobTemplate>,
  onUseTemplate: (JobTemplate) -> Unit,
  onCreateTemplate: (name: String, subtitle: String, rooms: List<String>) -> Unit,
  onDeleteTemplate: (JobTemplate) -> Unit
) {
  val colors = JPTheme.colors
  var showCreateDialog by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.background)
      .statusBarsPadding(),
    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
      ) {
        Text(
          text = "Templates",
          style = MaterialTheme.typography.displayLarge,
          color = colors.labelPrimary
        )
        Surface(
          shape = CircleShape,
          color = colors.accentSoft,
          onClick = { showCreateDialog = true }
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(Icons.Rounded.Add, null, tint = colors.accent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "Custom",
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = colors.accent
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = "Reusable room lists so every job starts in one tap.",
        style = MaterialTheme.typography.bodyMedium,
        color = colors.labelSecondary
      )
    }

    if (customTemplates.isNotEmpty()) {
      item {
        Column {
          SectionHeader("Your Templates")
          InsetGroupedCard {
            customTemplates.forEachIndexed { idx, tpl ->
              TemplateRow(
                template = tpl,
                onClick = { onUseTemplate(tpl) },
                onDelete = { onDeleteTemplate(tpl) }
              )
              if (idx < customTemplates.lastIndex) HairlineDivider(60)
            }
          }
        }
      }
    }

    item {
      Column {
        SectionHeader("Built-In Checklists")
        InsetGroupedCard {
          builtInTemplates.forEachIndexed { idx, tpl ->
            TemplateRow(
              template = tpl,
              onClick = { onUseTemplate(tpl) },
              onDelete = null
            )
            if (idx < builtInTemplates.lastIndex) HairlineDivider(60)
          }
        }
      }
    }
  }

  if (showCreateDialog) {
    CreateTemplateDialog(
      onDismiss = { showCreateDialog = false },
      onCreate = { name, rooms ->
        onCreateTemplate(name, "Custom checklist", rooms)
        showCreateDialog = false
      }
    )
  }
}

@Composable
private fun TemplateRow(
  template: JobTemplate,
  onClick: () -> Unit,
  onDelete: (() -> Unit)?
) {
  val colors = JPTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically
  ) {
    Box(
      modifier = Modifier
        .size(38.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(colors.accentSoft),
      contentAlignment = Alignment.Center
    ) {
      Icon(
        imageVector = templateIconFor(template.iconName),
        contentDescription = null,
        tint = colors.accent,
        modifier = Modifier.size(20.dp)
      )
    }
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = template.name,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
        color = colors.labelPrimary
      )
      Text(
        text = template.rooms.joinToString(" · "),
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
        color = colors.labelSecondary,
        maxLines = 2
      )
    }
    if (onDelete != null) {
      IconButton(onClick = onDelete) {
        Icon(
          Icons.Rounded.DeleteOutline,
          contentDescription = "Delete template",
          tint = colors.destructive,
          modifier = Modifier.size(20.dp)
        )
      }
    } else {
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
private fun CreateTemplateDialog(
  onDismiss: () -> Unit,
  onCreate: (name: String, rooms: List<String>) -> Unit
) {
  var name by remember { mutableStateOf("") }
  var roomsText by remember { mutableStateOf("Front Area, Main Work, Final Check") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("New Template") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Template name") },
          placeholder = { Text("e.g., Pool Service") },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
          value = roomsText,
          onValueChange = { roomsText = it },
          label = { Text("Sections (comma separated)") },
          maxLines = 3,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth()
        )
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          val cleanedName = name.trim()
          val rooms = roomsText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
          if (cleanedName.isNotEmpty()) {
            onCreate(cleanedName, rooms.ifEmpty { listOf("General") })
          }
        }
      ) {
        Text("Create", fontWeight = FontWeight.SemiBold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    }
  )
}
