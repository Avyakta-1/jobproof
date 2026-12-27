package com.jobproof.app.data

import android.content.Context
import android.net.Uri
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Serializable
data class BackupManifest(
  val version: Int = 1,
  val exportedAt: Long = System.currentTimeMillis(),
  val profile: BusinessProfile,
  val customTemplates: List<JobTemplate>,
  val jobs: List<Job>,
  val photos: List<PhotoItem>
)

data class RestoreResult(
  val jobsRestored: Int,
  val photosRestored: Int
)

class BackupManager(
  private val context: Context,
  private val database: JobProofDatabase,
  private val photoStorage: PhotoStorage
) {
  private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }

  fun exportBackupToUri(destinationUri: Uri): Int {
    val jobs = database.getAllJobs()
    val photos = database.getAllPhotos()
    val manifest = BackupManifest(
      profile = database.getProfile(),
      customTemplates = database.getCustomTemplates(),
      jobs = jobs,
      photos = photos
    )

    context.contentResolver.openOutputStream(destinationUri)?.use { rawOut ->
      ZipOutputStream(rawOut).use { zip ->
        zip.putNextEntry(ZipEntry("manifest.json"))
        zip.write(json.encodeToString(manifest).toByteArray(Charsets.UTF_8))
        zip.closeEntry()

        photos.forEach { photo ->
          addFileToZip(zip, File(photo.filePath), "media/${photo.jobId}/${photo.id}.jpg")
          addFileToZip(zip, File(photo.thumbPath), "media/${photo.jobId}/${photo.id}_thumb.jpg")
        }
        jobs.forEach { job ->
          job.providerSignaturePath?.let { addFileToZip(zip, File(it), "media/${job.id}/sig_provider.png") }
          job.clientSignaturePath?.let { addFileToZip(zip, File(it), "media/${job.id}/sig_client.png") }
        }
      }
    } ?: error("Could not open destination file")

    return jobs.size
  }

  fun restoreBackupFromUri(sourceUri: Uri): RestoreResult {
    var manifest: BackupManifest? = null
    val extractedFiles = mutableMapOf<String, File>()

    context.contentResolver.openInputStream(sourceUri)?.use { rawIn ->
      ZipInputStream(rawIn).use { zip ->
        var entry = zip.nextEntry
        while (entry != null) {
          if (!entry.isDirectory) {
            when {
              entry.name == "manifest.json" -> {
                val text = zip.readBytes().toString(Charsets.UTF_8)
                manifest = json.decodeFromString<BackupManifest>(text)
              }
              entry.name.startsWith("media/") -> {
                val relative = entry.name.removePrefix("media/")
                if (!relative.contains("..")) {
                  val target = File(photoStorage.photosDir(), relative)
                  target.parentFile?.mkdirs()
                  FileOutputStream(target).use { out -> zip.copyTo(out) }
                  extractedFiles[entry.name] = target
                }
              }
            }
          }
          zip.closeEntry()
          entry = zip.nextEntry
        }
      }
    } ?: error("Could not open backup file")

    val loaded = manifest ?: error("Invalid backup archive (missing manifest.json)")

    database.saveProfile(loaded.profile.copy(lastBackupAt = System.currentTimeMillis()))
    loaded.customTemplates.forEach { database.upsertTemplate(it) }
    loaded.jobs.forEach { job ->
      val pSig = File(photoStorage.photosDir(), "${job.id}/sig_provider.png")
      val cSig = File(photoStorage.photosDir(), "${job.id}/sig_client.png")
      database.upsertJob(
        job.copy(
          providerSignaturePath = if (pSig.exists()) pSig.absolutePath else null,
          clientSignaturePath = if (cSig.exists()) cSig.absolutePath else null
        )
      )
    }

    var restoredPhotos = 0
    loaded.photos.forEach { photo ->
      val full = File(photoStorage.photosDir(), "${photo.jobId}/${photo.id}.jpg")
      val thumb = File(photoStorage.photosDir(), "${photo.jobId}/${photo.id}_thumb.jpg")
      if (full.exists()) {
        database.upsertPhoto(
          photo.copy(
            filePath = full.absolutePath,
            thumbPath = if (thumb.exists()) thumb.absolutePath else full.absolutePath
          )
        )
        restoredPhotos++
      }
    }

    return RestoreResult(loaded.jobs.size, restoredPhotos)
  }

  private fun addFileToZip(zip: ZipOutputStream, file: File, entryName: String) {
    if (!file.exists()) return
    zip.putNextEntry(ZipEntry(entryName))
    FileInputStream(file).use { input -> input.copyTo(zip) }
    zip.closeEntry()
  }
}
