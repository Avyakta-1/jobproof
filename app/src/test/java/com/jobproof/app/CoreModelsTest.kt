package com.jobproof.app

import com.jobproof.app.data.FormatUtils
import com.jobproof.app.data.PdfQuality
import com.jobproof.app.data.PhotoItem
import com.jobproof.app.data.PhotoTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreModelsTest {

  @Test
  fun pairsBeforeAndAfterByRoomChronologically() {
    val photos = listOf(
      PhotoItem("1", "job1", "Kitchen", PhotoTag.BEFORE, filePath = "", thumbPath = "", capturedAt = 100),
      PhotoItem("2", "job1", "Kitchen", PhotoTag.AFTER, filePath = "", thumbPath = "", capturedAt = 200),
      PhotoItem("3", "job1", "Kitchen", PhotoTag.BEFORE, filePath = "", thumbPath = "", capturedAt = 300),
      PhotoItem("4", "job1", "Bathroom", PhotoTag.AFTER, filePath = "", thumbPath = "", capturedAt = 400)
    )

    val pairs = FormatUtils.buildBeforeAfterPairs(listOf("Kitchen", "Bathroom"), photos)
    assertEquals(3, pairs.size)
    assertEquals("1", pairs[0].before?.id)
    assertEquals("2", pairs[0].after?.id)
    assertEquals("3", pairs[1].before?.id)
    assertNull(pairs[1].after)
    assertEquals("Bathroom", pairs[2].room)
    assertNull(pairs[2].before)
    assertEquals("4", pairs[2].after?.id)
  }

  @Test
  fun sanitizesFileNamesSafely() {
    assertEquals("Apt_4B_Move-Out_Clean", FormatUtils.safeFileName("Apt 4B / Move-Out Clean!"))
    assertEquals("JobProof_Report", FormatUtils.safeFileName("   ///  "))
  }

  @Test
  fun formatsBytesCleanly() {
    assertEquals("512 B", FormatUtils.formatBytes(512))
    assertEquals("250 KB", FormatUtils.formatBytes(250 * 1024L))
    assertEquals("2.0 MB", FormatUtils.formatBytes(2 * 1024 * 1024L))
  }

  @Test
  fun estimatesPdfSizeMonotonicallyByQuality() {
    val compact = FormatUtils.estimatePdfBytes(10, PdfQuality.COMPACT)
    val standard = FormatUtils.estimatePdfBytes(10, PdfQuality.STANDARD)
    val high = FormatUtils.estimatePdfBytes(10, PdfQuality.HIGH)
    assertTrue(compact < standard && standard < high)
  }

  @Test
  fun formatsCoordsOrNullWhenMissing() {
    assertNull(FormatUtils.formatCoords(null, 77.2))
    assertEquals("28.61390, 77.20900", FormatUtils.formatCoords(28.6139, 77.209))
  }

  @Test
  fun backupReminderRespectsCountAgeAndSnooze() {
    val day = 24L * 60L * 60L * 1000L
    val now = 100L * day

    // Fewer than 2 jobs -> no reminder
    assertEquals(false, FormatUtils.isBackupReminderDue(1, null, null, now))
    // 2+ jobs, never backed up -> due
    assertEquals(true, FormatUtils.isBackupReminderDue(3, null, null, now))
    // Dismissed 2 days ago -> snoozed
    assertEquals(false, FormatUtils.isBackupReminderDue(3, null, now - 2L * day, now))
    // Dismissed 10 days ago -> due again
    assertEquals(true, FormatUtils.isBackupReminderDue(3, null, now - 10L * day, now))
    // Backed up 5 days ago -> not due
    assertEquals(false, FormatUtils.isBackupReminderDue(5, now - 5L * day, null, now))
    // Backed up 35 days ago -> due
    assertEquals(true, FormatUtils.isBackupReminderDue(5, now - 35L * day, null, now))
  }
}
