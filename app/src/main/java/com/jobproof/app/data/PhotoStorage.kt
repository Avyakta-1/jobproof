package com.jobproof.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.LruCache
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

class PhotoStorage(private val context: Context) {

  private val photosRoot = File(context.filesDir, "photos").apply { mkdirs() }
  private val cameraCache = File(context.cacheDir, "camera").apply { mkdirs() }
  private val exportsCache = File(context.cacheDir, "exports").apply { mkdirs() }
  private val logoFile = File(context.filesDir, "business_logo.png")

  private val thumbCache = object : LruCache<String, Bitmap>(24 * 1024) {
    override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
  }

  fun createTempCameraFile(): File {
    cameraCache.listFiles()?.filter {
      System.currentTimeMillis() - it.lastModified() > 24 * 60 * 60 * 1000L
    }?.forEach { it.delete() }
    return File(cameraCache, "capture_${UUID.randomUUID()}.jpg")
  }

  fun uriForFile(file: File): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

  fun exportsDir(): File = exportsCache

  fun photosDir(): File = photosRoot

  fun saveBitmapFromFile(
    sourceFile: File,
    jobId: String,
    photoId: String = UUID.randomUUID().toString()
  ): StoredImage {
    val jobDir = File(photosRoot, jobId).apply { mkdirs() }
    val fullFile = File(jobDir, "${photoId}.jpg")
    val thumbFile = File(jobDir, "${photoId}_thumb.jpg")

    val orientation = readExifOrientation(sourceFile)
    val fullBitmap = decodeSampled(sourceFile, maxEdge = 1800)
      ?.let { rotateBitmap(it, orientation) }
      ?: error("Could not decode image")

    saveJpeg(fullBitmap, fullFile, quality = 85)
    val thumbBitmap = scaleDown(fullBitmap, maxEdge = 460)
    saveJpeg(thumbBitmap, thumbFile, quality = 78)

    if (thumbBitmap !== fullBitmap) thumbBitmap.recycle()
    fullBitmap.recycle()

    return StoredImage(
      id = photoId,
      fullPath = fullFile.absolutePath,
      thumbPath = thumbFile.absolutePath
    )
  }

  fun importFromUri(
    uri: Uri,
    jobId: String,
    photoId: String = UUID.randomUUID().toString()
  ): StoredImage? {
    val tempFile = createTempCameraFile()
    return try {
      context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(tempFile).use { output -> input.copyTo(output) }
      } ?: return null
      saveBitmapFromFile(tempFile, jobId, photoId)
    } catch (_: Exception) {
      null
    } finally {
      tempFile.delete()
    }
  }

  fun saveEditedBitmap(bitmap: Bitmap, fullPath: String, thumbPath: String) {
    val fullFile = File(fullPath)
    val thumbFile = File(thumbPath)
    saveJpeg(bitmap, fullFile, quality = 86)
    val thumb = scaleDown(bitmap, maxEdge = 460)
    saveJpeg(thumb, thumbFile, quality = 78)
    if (thumb !== bitmap) thumb.recycle()
    thumbCache.remove(thumbPath)
  }

  fun saveLogoFromUri(uri: Uri): String? {
    val tempFile = createTempCameraFile()
    return try {
      context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(tempFile).use { output -> input.copyTo(output) }
      } ?: return null
      val orientation = readExifOrientation(tempFile)
      val bitmap = decodeSampled(tempFile, maxEdge = 400)
        ?.let { rotateBitmap(it, orientation) }
        ?: return null
      FileOutputStream(logoFile).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
      }
      bitmap.recycle()
      logoFile.absolutePath
    } catch (_: Exception) {
      null
    } finally {
      tempFile.delete()
    }
  }

  fun removeLogo() {
    if (logoFile.exists()) logoFile.delete()
  }

  fun saveSignature(bitmap: Bitmap, jobId: String, role: String): String {
    val jobDir = File(photosRoot, jobId).apply { mkdirs() }
    val sigFile = File(jobDir, "sig_${role}.png")
    FileOutputStream(sigFile).use { out ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
    }
    return sigFile.absolutePath
  }

  fun deleteSignatureFile(path: String?) {
    if (path.isNullOrBlank()) return
    runCatching { File(path).delete() }
  }

  fun loadThumbnail(path: String): Bitmap? {
    thumbCache.get(path)?.let { if (!it.isRecycled) return it }
    val file = File(path)
    if (!file.exists()) return null
    val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return null
    thumbCache.put(path, bmp)
    return bmp
  }

  fun loadFullBitmap(path: String, maxEdge: Int = 1600): Bitmap? {
    val file = File(path)
    if (!file.exists()) return null
    return decodeSampled(file, maxEdge)
  }

  fun deletePhotoFiles(photo: PhotoItem) {
    thumbCache.remove(photo.thumbPath)
    File(photo.filePath).delete()
    File(photo.thumbPath).delete()
  }

  fun deleteJobFolder(jobId: String) {
    val dir = File(photosRoot, jobId)
    if (dir.exists()) {
      dir.walkBottomUp().forEach {
        if (it.isFile) thumbCache.remove(it.absolutePath)
        it.delete()
      }
    }
  }

  private fun saveJpeg(bitmap: Bitmap, file: File, quality: Int) {
    FileOutputStream(file).use { out ->
      bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
    }
  }

  private fun readExifOrientation(file: File): Int = try {
    ExifInterface(file.absolutePath).getAttributeInt(
      ExifInterface.TAG_ORIENTATION,
      ExifInterface.ORIENTATION_NORMAL
    )
  } catch (_: Exception) {
    ExifInterface.ORIENTATION_NORMAL
  }

  private fun decodeSampled(file: File, maxEdge: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sample = 1
    while (max(bounds.outWidth / sample, bounds.outHeight / sample) > maxEdge * 1.5f) {
      sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val decoded = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
    val scaled = scaleDown(decoded, maxEdge)
    if (scaled !== decoded) decoded.recycle()
    return scaled
  }

  private fun scaleDown(bitmap: Bitmap, maxEdge: Int): Bitmap {
    val longest = max(bitmap.width, bitmap.height)
    if (longest <= maxEdge) return bitmap
    val ratio = maxEdge.toFloat() / longest.toFloat()
    val w = max(1, (bitmap.width * ratio).toInt())
    val h = max(1, (bitmap.height * ratio).toInt())
    return Bitmap.createScaledBitmap(bitmap, w, h, true)
  }

  private fun rotateBitmap(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
      else -> return bitmap
    }
    val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    if (rotated !== bitmap) bitmap.recycle()
    return rotated
  }

  data class StoredImage(
    val id: String,
    val fullPath: String,
    val thumbPath: String
  )

  companion object {
    fun centerCropToRect(bitmap: Bitmap, targetWidth: Float, targetHeight: Float): Bitmap {
      if (targetWidth <= 0f || targetHeight <= 0f) return bitmap
      val targetRatio = targetWidth / targetHeight
      val srcRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
      val cropW: Int
      val cropH: Int
      if (srcRatio > targetRatio) {
        cropH = bitmap.height
        cropW = min(bitmap.width, (cropH * targetRatio).toInt())
      } else {
        cropW = bitmap.width
        cropH = min(bitmap.height, (cropW / targetRatio).toInt())
      }
      val x = max(0, (bitmap.width - cropW) / 2)
      val y = max(0, (bitmap.height - cropH) / 2)
      return Bitmap.createBitmap(bitmap, x, y, max(1, cropW), max(1, cropH))
    }
  }
}
