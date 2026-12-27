package com.jobproof.app.ui.screens

import android.graphics.BitmapFactory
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jobproof.app.data.BusinessProfile
import com.jobproof.app.data.PaperSize
import com.jobproof.app.data.PdfQuality
import com.jobproof.app.data.ThemeMode
import com.jobproof.app.ui.components.AppleSegmentedControl
import com.jobproof.app.ui.components.AppleSettingsRow
import com.jobproof.app.ui.components.HairlineDivider
import com.jobproof.app.ui.components.InsetGroupedCard
import com.jobproof.app.ui.components.SectionHeader
import com.jobproof.app.ui.theme.JPTheme
import java.io.File

@Composable
fun SettingsScreen(
  profile: BusinessProfile,
  jobCount: Int,
  photoCount: Int,
  onUpdateProfile: (BusinessProfile) -> Unit,
  onPickLogo: () -> Unit,
  onRemoveLogo: () -> Unit,
  onExportBackup: () -> Unit,
  onRestoreBackup: () -> Unit
) {
  val colors = JPTheme.colors
  var showBusinessDialog by remember { mutableStateOf(false) }

  val logoBitmap = remember(profile.logoPath) {
    profile.logoPath?.let { path ->
      val f = File(path)
      if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
    }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(colors.background)
      .statusBarsPadding(),
    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 112.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp)
  ) {
    item {
      Text(
        text = "Settings",
        style = MaterialTheme.typography.displayLarge,
        color = colors.labelPrimary
      )
    }

    // Branding on PDF
    item {
      Column {
        SectionHeader("Your Branding on PDF Reports")
        InsetGroupedCard {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { showBusinessDialog = true }
              .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            if (logoBitmap != null) {
              Image(
                bitmap = logoBitmap.asImageBitmap(),
                contentDescription = "Business Logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .size(48.dp)
                  .clip(RoundedCornerShape(12.dp))
              )
            } else {
              Box(
                modifier = Modifier
                  .size(48.dp)
                  .clip(RoundedCornerShape(12.dp))
                  .background(colors.accentSoft),
                contentAlignment = Alignment.Center
              ) {
                Icon(Icons.Rounded.Business, null, tint = colors.accent, modifier = Modifier.size(24.dp))
              }
            }
            Spacer(modifier = Modifier.width(13.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = profile.businessName.ifBlank { "Add your name or business" },
                style = MaterialTheme.typography.titleMedium,
                color = colors.labelPrimary
              )
              Text(
                text = profile.contactLine.ifBlank { "Phone, email, or website for report header" },
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = colors.labelSecondary
              )
            }
          }
          HairlineDivider(16)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
          ) {
            Text(
              text = if (logoBitmap == null) "Add Logo" else "Change Logo",
              style = MaterialTheme.typography.labelLarge,
              color = colors.accent,
              modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onPickLogo)
                .padding(vertical = 4.dp, horizontal = 4.dp)
            )
            if (logoBitmap != null) {
              Text(
                text = "Remove Logo",
                style = MaterialTheme.typography.labelLarge,
                color = colors.destructive,
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .clickable(onClick = onRemoveLogo)
                  .padding(vertical = 4.dp, horizontal = 4.dp)
              )
            }
          }
        }
      }
    }

    // Appearance
    item {
      Column {
        SectionHeader("Appearance")
        InsetGroupedCard {
          Column(modifier = Modifier.padding(14.dp)) {
            AppleSegmentedControl(
              items = ThemeMode.entries,
              selected = profile.themeModeEnum,
              label = { it.label },
              onSelect = { onUpdateProfile(profile.copy(themeMode = it.name)) }
            )
          }
        }
      }
    }

    // PDF Defaults
    item {
      Column {
        SectionHeader("Default PDF Settings")
        InsetGroupedCard {
          Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
          ) {
            AppleSegmentedControl(
              items = PaperSize.entries,
              selected = profile.paperSizeEnum,
              label = { it.label },
              onSelect = { onUpdateProfile(profile.copy(defaultPaperSize = it.name)) }
            )
            AppleSegmentedControl(
              items = PdfQuality.entries,
              selected = profile.qualityEnum,
              label = { it.label },
              onSelect = { onUpdateProfile(profile.copy(defaultQuality = it.name)) }
            )
          }
          HairlineDivider(16)
          SimpleSwitchRow(
            title = "Stamp date & time on photos",
            checked = profile.burnTimestampOnExport,
            onChange = { onUpdateProfile(profile.copy(burnTimestampOnExport = it)) }
          )
          HairlineDivider(16)
          SimpleSwitchRow(
            title = "Include GPS coordinates",
            subtitle = "Only when location permission is allowed",
            checked = profile.includeLocationInReport,
            onChange = { onUpdateProfile(profile.copy(includeLocationInReport = it)) }
          )
          HairlineDivider(16)
          SimpleSwitchRow(
            title = "Show footer credit on PDFs",
            subtitle = "Totally optional — helps keep JobProof growing",
            checked = profile.showFooterCredit,
            onChange = { onUpdateProfile(profile.copy(showFooterCredit = it)) }
          )
        }
      }
    }

    // Backup & Restore
    item {
      Column {
        SectionHeader("Backup & Restore")
        InsetGroupedCard {
          AppleSettingsRow(
            icon = Icons.Rounded.Archive,
            iconBg = Color(0xFF34C759),
            title = "Export Backup (.zip)",
            subtitle = "$jobCount jobs · $photoCount photos stored on this phone",
            showChevron = true,
            onClick = onExportBackup
          )
          HairlineDivider(61)
          AppleSettingsRow(
            icon = Icons.Rounded.Restore,
            iconBg = Color(0xFFFF9500),
            title = "Restore from Backup",
            subtitle = "Import a JobProof .zip saved in Files or Drive",
            showChevron = true,
            onClick = onRestoreBackup
          )
        }
      }
    }

    // Privacy & Free Forever Promise
    item {
      Column {
        SectionHeader("About JobProof")
        InsetGroupedCard {
          AppleSettingsRow(
            icon = Icons.Rounded.Lock,
            iconBg = colors.accent,
            title = "100% Offline & Private",
            subtitle = "No internet permission, no login, no ads, no tracking."
          )
          HairlineDivider(61)
          AppleSettingsRow(
            icon = Icons.Rounded.Favorite,
            iconBg = Color(0xFFFF2D55),
            title = "Free for Everyone",
            subtitle = "Version 1.3.1 · Built for everyday work."
          )
        }
      }
    }
  }

  if (showBusinessDialog) {
    var name by remember { mutableStateOf(profile.businessName) }
    var contact by remember { mutableStateOf(profile.contactLine) }

    AlertDialog(
      onDismissRequest = { showBusinessDialog = false },
      title = { Text("Report Header") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Business or your name") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = contact,
            onValueChange = { contact = it },
            label = { Text("Phone / email / website") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
          )
        }
      },
      confirmButton = {
        TextButton(onClick = {
          onUpdateProfile(profile.copy(businessName = name.trim(), contactLine = contact.trim()))
          showBusinessDialog = false
        }) {
          Text("Save", fontWeight = FontWeight.SemiBold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showBusinessDialog = false }) { Text("Cancel") }
      }
    )
  }
}

@Composable
private fun SimpleSwitchRow(
  title: String,
  subtitle: String? = null,
  checked: Boolean,
  onChange: (Boolean) -> Unit
) {
  val colors = JPTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable { onChange(!checked) }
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
      onCheckedChange = onChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = colors.accent
      )
    )
  }
}
