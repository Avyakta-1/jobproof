package com.jobproof.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jobproof.app.data.Job
import com.jobproof.app.data.JobTemplate
import com.jobproof.app.ui.components.SectionHeader
import com.jobproof.app.ui.components.templateIconFor
import com.jobproof.app.ui.theme.JPTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewJobSheet(
  templates: List<JobTemplate>,
  initialTemplate: JobTemplate? = null,
  existingJob: Job? = null,
  onDismiss: () -> Unit,
  onSave: (title: String, client: String, address: String, notes: String, templateId: String, rooms: List<String>) -> Unit
) {
  val colors = JPTheme.colors
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var selectedTemplate by remember { mutableStateOf(initialTemplate ?: templates.firstOrNull()) }
  var title by remember { mutableStateOf(existingJob?.title ?: "") }
  var client by remember { mutableStateOf(existingJob?.clientName ?: "") }
  var address by remember { mutableStateOf(existingJob?.address ?: "") }
  var notes by remember { mutableStateOf(existingJob?.notes ?: "") }
  var newRoomText by remember { mutableStateOf("") }

  val rooms = remember {
    mutableStateListOf<String>().apply {
      addAll(existingJob?.rooms ?: selectedTemplate?.rooms ?: listOf("General"))
    }
  }

  val fieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = colors.labelPrimary,
    unfocusedTextColor = colors.labelPrimary,
    focusedContainerColor = colors.surface,
    unfocusedContainerColor = colors.surface,
    focusedBorderColor = colors.accent,
    unfocusedBorderColor = colors.separator
  )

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
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .imePadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp)
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = if (existingJob == null) "New Job" else "Edit Job",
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

      if (existingJob == null && templates.isNotEmpty()) {
        Spacer(modifier = Modifier.height(14.dp))
        SectionHeader("Template")
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          templates.forEach { tpl ->
            val active = selectedTemplate?.id == tpl.id
            Surface(
              shape = RoundedCornerShape(13.dp),
              color = if (active) colors.accent else colors.surface,
              border = if (active) null else BorderStroke(0.5.dp, colors.separator),
              onClick = {
                selectedTemplate = tpl
                rooms.clear()
                rooms.addAll(tpl.rooms)
                if (title.isBlank()) title = tpl.name
              }
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = templateIconFor(tpl.iconName),
                  contentDescription = null,
                  tint = if (active) Color.White else colors.accent,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = tpl.name,
                  style = MaterialTheme.typography.labelMedium,
                  color = if (active) Color.White else colors.labelPrimary
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
      SectionHeader("Job Details")

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Job title") },
        placeholder = { Text("e.g., Apt 4B Move-Out Clean") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = fieldColors,
        modifier = Modifier.fillMaxWidth()
      )
      Spacer(modifier = Modifier.height(10.dp))
      OutlinedTextField(
        value = client,
        onValueChange = { client = it },
        label = { Text("Client / Tenant (optional)") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = fieldColors,
        modifier = Modifier.fillMaxWidth()
      )
      Spacer(modifier = Modifier.height(10.dp))
      OutlinedTextField(
        value = address,
        onValueChange = { address = it },
        label = { Text("Address / Location (optional)") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = fieldColors,
        modifier = Modifier.fillMaxWidth()
      )
      Spacer(modifier = Modifier.height(10.dp))
      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text("Summary note (optional)") },
        placeholder = { Text("Appears at top of the PDF report") },
        maxLines = 3,
        shape = RoundedCornerShape(14.dp),
        colors = fieldColors,
        modifier = Modifier.fillMaxWidth()
      )

      Spacer(modifier = Modifier.height(16.dp))
      SectionHeader("Rooms / Sections")

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        rooms.forEach { room ->
          Surface(
            shape = CircleShape,
            color = colors.surface,
            border = BorderStroke(0.5.dp, colors.separator)
          ) {
            Row(
              modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Text(
                text = room,
                style = MaterialTheme.typography.labelMedium,
                color = colors.labelPrimary
              )
              if (rooms.size > 1) {
                Spacer(modifier = Modifier.width(5.dp))
                Icon(
                  imageVector = Icons.Rounded.Close,
                  contentDescription = "Remove $room",
                  tint = colors.labelTertiary,
                  modifier = Modifier
                    .size(15.dp)
                    .clickable { rooms.remove(room) }
                )
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
      ) {
        OutlinedTextField(
          value = newRoomText,
          onValueChange = { newRoomText = it },
          placeholder = { Text("Add room or section") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          colors = fieldColors,
          modifier = Modifier.weight(1f)
        )
        Surface(
          modifier = Modifier.size(52.dp),
          shape = RoundedCornerShape(14.dp),
          color = colors.accent,
          onClick = {
            val cleaned = newRoomText.trim()
            if (cleaned.isNotEmpty() && cleaned !in rooms) {
              rooms.add(cleaned)
              newRoomText = ""
            }
          }
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Add, contentDescription = "Add room", tint = Color.White)
          }
        }
      }

      Spacer(modifier = Modifier.height(22.dp))

      val finalTitle = title.trim().ifBlank { selectedTemplate?.name ?: "Untitled Job" }
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp),
        shape = CircleShape,
        color = colors.accent,
        onClick = {
          onSave(
            finalTitle,
            client.trim(),
            address.trim(),
            notes.trim(),
            existingJob?.templateId ?: selectedTemplate?.id.orEmpty(),
            rooms.toList().ifEmpty { listOf("General") }
          )
        }
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = if (existingJob == null) "Start Job" else "Save Changes",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White
          )
        }
      }
    }
  }
}
