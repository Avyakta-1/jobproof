package com.jobproof.app.data

import kotlinx.serialization.Serializable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class PhotoTag(val label: String, val shortLabel: String) {
  BEFORE("Before", "BEFORE"),
  AFTER("After", "AFTER"),
  ISSUE("Issue", "ISSUE"),
  NOTE("Detail", "DETAIL")
}

enum class JobStatus(val label: String) {
  IN_PROGRESS("In Progress"),
  READY("Ready to Send"),
  SENT("Sent")
}

enum class RoomCondition(val label: String, val shortLabel: String) {
  GOOD("Good", "GOOD"),
  FAIR("Fair", "FAIR"),
  ISSUE("Issue", "ISSUE"),
  FIXED("Fixed", "FIXED")
}

enum class PdfLayout(val title: String, val subtitle: String) {
  BEFORE_AFTER("Before & After", "Side-by-side proof paired by room"),
  ROOM_GRID("Room Grid", "Clean 2-column gallery grouped by room"),
  PUNCH_LIST("Issue List", "Compact table with photo, room & notes")
}

enum class PdfQuality(val label: String, val detail: String, val maxEdgePx: Int, val jpegQuality: Int) {
  COMPACT("Compact", "Smallest file for WhatsApp & SMS", 960, 74),
  STANDARD("Standard", "Sharp & balanced (Recommended)", 1400, 82),
  HIGH("High Detail", "Best for printing & zoom", 1800, 88)
}

enum class PaperSize(val label: String, val widthPt: Int, val heightPt: Int) {
  A4("A4", 595, 842),
  LETTER("US Letter", 612, 792)
}

enum class ThemeMode(val label: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark")
}

@Serializable
data class JobTemplate(
  val id: String = UUID.randomUUID().toString(),
  val name: String,
  val subtitle: String,
  val iconName: String,
  val rooms: List<String>,
  val isBuiltIn: Boolean = false
)

@Serializable
data class BusinessProfile(
  val businessName: String = "",
  val contactLine: String = "",
  val logoPath: String? = null,
  val burnTimestampOnExport: Boolean = true,
  val includeLocationInReport: Boolean = true,
  val showFooterCredit: Boolean = true,
  val defaultPaperSize: String = PaperSize.A4.name,
  val defaultQuality: String = PdfQuality.STANDARD.name,
  val themeMode: String = ThemeMode.SYSTEM.name,
  val lastOpenJobId: String? = null,
  val lastBackupAt: Long? = null,
  val backupReminderDismissedAt: Long? = null
) {
  val paperSizeEnum: PaperSize
    get() = PaperSize.entries.firstOrNull { it.name == defaultPaperSize } ?: PaperSize.A4

  val qualityEnum: PdfQuality
    get() = PdfQuality.entries.firstOrNull { it.name == defaultQuality } ?: PdfQuality.STANDARD

  val themeModeEnum: ThemeMode
    get() = ThemeMode.entries.firstOrNull { it.name == themeMode } ?: ThemeMode.SYSTEM
}

@Serializable
data class Job(
  val id: String = UUID.randomUUID().toString(),
  val title: String,
  val clientName: String = "",
  val address: String = "",
  val templateId: String = "",
  val rooms: List<String> = listOf("General"),
  val roomConditions: Map<String, RoomCondition> = emptyMap(),
  val notes: String = "",
  val status: JobStatus = JobStatus.IN_PROGRESS,
  val providerSignaturePath: String? = null,
  val providerSignerName: String = "",
  val clientSignaturePath: String? = null,
  val clientSignerName: String = "",
  val signedAt: Long? = null,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class PhotoItem(
  val id: String = UUID.randomUUID().toString(),
  val jobId: String,
  val room: String,
  val tag: PhotoTag,
  val caption: String = "",
  val filePath: String,
  val thumbPath: String,
  val capturedAt: Long = System.currentTimeMillis(),
  val latitude: Double? = null,
  val longitude: Double? = null,
  val sortOrder: Int = 0
)

data class BeforeAfterPair(
  val room: String,
  val before: PhotoItem?,
  val after: PhotoItem?
)

object FormatUtils {
  fun shortDate(millis: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(millis))

  fun dateTimeStamp(millis: Long): String =
    SimpleDateFormat("d MMM yyyy · HH:mm", Locale.getDefault()).format(Date(millis))

  fun compactStamp(millis: Long): String =
    SimpleDateFormat("dd MMM yy  HH:mm", Locale.getDefault()).format(Date(millis))

  fun safeFileName(raw: String, fallback: String = "JobProof_Report"): String {
    val cleaned = raw.trim()
      .replace(Regex("[^a-zA-Z0-9\\-_ ]+"), "")
      .replace(Regex("\\s+"), "_")
      .trim('_')
      .take(48)
    return if (cleaned.isNotEmpty()) cleaned else fallback
  }

  fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.1f MB", mb)
  }

  fun formatCoords(lat: Double?, lon: Double?): String? {
    if (lat == null || lon == null) return null
    return String.format(Locale.US, "%.5f, %.5f", lat, lon)
  }

  fun buildBeforeAfterPairs(rooms: List<String>, photos: List<PhotoItem>): List<BeforeAfterPair> {
    val orderedRooms = buildList {
      addAll(rooms)
      photos.map { it.room }.forEach { if (it !in this) add(it) }
    }
    val result = mutableListOf<BeforeAfterPair>()
    for (room in orderedRooms) {
      val befores = photos.filter { it.room == room && it.tag == PhotoTag.BEFORE }
        .sortedBy { it.capturedAt }
      val afters = photos.filter { it.room == room && it.tag == PhotoTag.AFTER }
        .sortedBy { it.capturedAt }
      val count = maxOf(befores.size, afters.size)
      for (i in 0 until count) {
        result.add(
          BeforeAfterPair(
            room = room,
            before = befores.getOrNull(i),
            after = afters.getOrNull(i)
          )
        )
      }
    }
    return result
  }

  fun estimatePdfBytes(photoCount: Int, quality: PdfQuality): Long {
    if (photoCount <= 0) return 45_000L
    val perPhotoEstimate = when (quality) {
      PdfQuality.COMPACT -> 95_000L
      PdfQuality.STANDARD -> 210_000L
      PdfQuality.HIGH -> 380_000L
    }
    return 65_000L + (photoCount * perPhotoEstimate)
  }

  fun isBackupReminderDue(
    jobCount: Int,
    lastBackupAt: Long?,
    dismissedAt: Long?,
    nowMillis: Long = System.currentTimeMillis()
  ): Boolean {
    if (jobCount < 2) return false
    val thirtyDaysMs = 30L * 24L * 60L * 60L * 1000L
    val sevenDaysMs = 7L * 24L * 60L * 60L * 1000L
    if (dismissedAt != null && (nowMillis - dismissedAt) < sevenDaysMs) return false
    return lastBackupAt == null || (nowMillis - lastBackupAt) >= thirtyDaysMs
  }
}
