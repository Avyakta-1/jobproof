package com.jobproof.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class JobProofDatabase(context: Context) :
  SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

  private val json = Json { ignoreUnknownKeys = true }

  override fun onCreate(db: SQLiteDatabase) {
    db.execSQL(
      """
      CREATE TABLE jobs (
        id TEXT PRIMARY KEY,
        title TEXT NOT NULL,
        client_name TEXT NOT NULL,
        address TEXT NOT NULL,
        template_id TEXT NOT NULL,
        rooms_json TEXT NOT NULL,
        notes TEXT NOT NULL,
        status TEXT NOT NULL,
        created_at INTEGER NOT NULL,
        updated_at INTEGER NOT NULL
      )
      """.trimIndent()
    )

    db.execSQL(
      """
      CREATE TABLE photos (
        id TEXT PRIMARY KEY,
        job_id TEXT NOT NULL,
        room TEXT NOT NULL,
        tag TEXT NOT NULL,
        caption TEXT NOT NULL,
        file_path TEXT NOT NULL,
        thumb_path TEXT NOT NULL,
        captured_at INTEGER NOT NULL,
        latitude REAL,
        longitude REAL,
        sort_order INTEGER NOT NULL,
        FOREIGN KEY(job_id) REFERENCES jobs(id) ON DELETE CASCADE
      )
      """.trimIndent()
    )

    db.execSQL("CREATE INDEX idx_photos_job ON photos(job_id, captured_at)")

    db.execSQL(
      """
      CREATE TABLE custom_templates (
        id TEXT PRIMARY KEY,
        name TEXT NOT NULL,
        subtitle TEXT NOT NULL,
        icon_name TEXT NOT NULL,
        rooms_json TEXT NOT NULL
      )
      """.trimIndent()
    )

    db.execSQL(
      """
      CREATE TABLE profile (
        id INTEGER PRIMARY KEY CHECK (id = 1),
        profile_json TEXT NOT NULL
      )
      """.trimIndent()
    )
  }

  override fun onConfigure(db: SQLiteDatabase) {
    super.onConfigure(db)
    db.setForeignKeyConstraintsEnabled(true)
  }

  override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

  // --- Jobs ---

  fun getAllJobs(): List<Job> {
    val list = mutableListOf<Job>()
    readableDatabase.rawQuery(
      "SELECT id, title, client_name, address, template_id, rooms_json, notes, status, created_at, updated_at FROM jobs ORDER BY updated_at DESC",
      null
    ).use { cursor ->
      while (cursor.moveToNext()) {
        val rooms = runCatching {
          json.decodeFromString<List<String>>(cursor.getString(5))
        }.getOrDefault(listOf("General"))
        val status = JobStatus.entries.firstOrNull { it.name == cursor.getString(7) }
          ?: JobStatus.IN_PROGRESS
        list.add(
          Job(
            id = cursor.getString(0),
            title = cursor.getString(1),
            clientName = cursor.getString(2),
            address = cursor.getString(3),
            templateId = cursor.getString(4),
            rooms = rooms.ifEmpty { listOf("General") },
            notes = cursor.getString(6),
            status = status,
            createdAt = cursor.getLong(8),
            updatedAt = cursor.getLong(9)
          )
        )
      }
    }
    return list
  }

  fun upsertJob(job: Job) {
    val values = ContentValues().apply {
      put("id", job.id)
      put("title", job.title)
      put("client_name", job.clientName)
      put("address", job.address)
      put("template_id", job.templateId)
      put("rooms_json", json.encodeToString(job.rooms))
      put("notes", job.notes)
      put("status", job.status.name)
      put("created_at", job.createdAt)
      put("updated_at", job.updatedAt)
    }
    writableDatabase.insertWithOnConflict("jobs", null, values, SQLiteDatabase.CONFLICT_REPLACE)
  }

  fun deleteJob(jobId: String) {
    writableDatabase.delete("jobs", "id = ?", arrayOf(jobId))
  }

  // --- Photos ---

  fun getAllPhotos(): List<PhotoItem> {
    val list = mutableListOf<PhotoItem>()
    readableDatabase.rawQuery(
      "SELECT id, job_id, room, tag, caption, file_path, thumb_path, captured_at, latitude, longitude, sort_order FROM photos ORDER BY captured_at ASC",
      null
    ).use { cursor ->
      while (cursor.moveToNext()) {
        val tag = PhotoTag.entries.firstOrNull { it.name == cursor.getString(3) } ?: PhotoTag.NOTE
        list.add(
          PhotoItem(
            id = cursor.getString(0),
            jobId = cursor.getString(1),
            room = cursor.getString(2),
            tag = tag,
            caption = cursor.getString(4),
            filePath = cursor.getString(5),
            thumbPath = cursor.getString(6),
            capturedAt = cursor.getLong(7),
            latitude = if (cursor.isNull(8)) null else cursor.getDouble(8),
            longitude = if (cursor.isNull(9)) null else cursor.getDouble(9),
            sortOrder = cursor.getInt(10)
          )
        )
      }
    }
    return list
  }

  fun getPhotosForJob(jobId: String): List<PhotoItem> {
    val list = mutableListOf<PhotoItem>()
    readableDatabase.rawQuery(
      "SELECT id, job_id, room, tag, caption, file_path, thumb_path, captured_at, latitude, longitude, sort_order FROM photos WHERE job_id = ? ORDER BY captured_at ASC",
      arrayOf(jobId)
    ).use { cursor ->
      while (cursor.moveToNext()) {
        val tag = PhotoTag.entries.firstOrNull { it.name == cursor.getString(3) } ?: PhotoTag.NOTE
        list.add(
          PhotoItem(
            id = cursor.getString(0),
            jobId = cursor.getString(1),
            room = cursor.getString(2),
            tag = tag,
            caption = cursor.getString(4),
            filePath = cursor.getString(5),
            thumbPath = cursor.getString(6),
            capturedAt = cursor.getLong(7),
            latitude = if (cursor.isNull(8)) null else cursor.getDouble(8),
            longitude = if (cursor.isNull(9)) null else cursor.getDouble(9),
            sortOrder = cursor.getInt(10)
          )
        )
      }
    }
    return list
  }

  fun upsertPhoto(photo: PhotoItem) {
    val values = ContentValues().apply {
      put("id", photo.id)
      put("job_id", photo.jobId)
      put("room", photo.room)
      put("tag", photo.tag.name)
      put("caption", photo.caption)
      put("file_path", photo.filePath)
      put("thumb_path", photo.thumbPath)
      put("captured_at", photo.capturedAt)
      if (photo.latitude != null) put("latitude", photo.latitude) else putNull("latitude")
      if (photo.longitude != null) put("longitude", photo.longitude) else putNull("longitude")
      put("sort_order", photo.sortOrder)
    }
    writableDatabase.insertWithOnConflict("photos", null, values, SQLiteDatabase.CONFLICT_REPLACE)
  }

  fun deletePhoto(photoId: String) {
    writableDatabase.delete("photos", "id = ?", arrayOf(photoId))
  }

  // --- Custom Templates ---

  fun getCustomTemplates(): List<JobTemplate> {
    val list = mutableListOf<JobTemplate>()
    readableDatabase.rawQuery(
      "SELECT id, name, subtitle, icon_name, rooms_json FROM custom_templates ORDER BY rowid DESC",
      null
    ).use { cursor ->
      while (cursor.moveToNext()) {
        val rooms = runCatching {
          json.decodeFromString<List<String>>(cursor.getString(4))
        }.getOrDefault(listOf("General"))
        list.add(
          JobTemplate(
            id = cursor.getString(0),
            name = cursor.getString(1),
            subtitle = cursor.getString(2),
            iconName = cursor.getString(3),
            rooms = rooms.ifEmpty { listOf("General") },
            isBuiltIn = false
          )
        )
      }
    }
    return list
  }

  fun upsertTemplate(template: JobTemplate) {
    val values = ContentValues().apply {
      put("id", template.id)
      put("name", template.name)
      put("subtitle", template.subtitle)
      put("icon_name", template.iconName)
      put("rooms_json", json.encodeToString(template.rooms))
    }
    writableDatabase.insertWithOnConflict("custom_templates", null, values, SQLiteDatabase.CONFLICT_REPLACE)
  }

  fun deleteTemplate(templateId: String) {
    writableDatabase.delete("custom_templates", "id = ?", arrayOf(templateId))
  }

  // --- Profile ---

  fun getProfile(): BusinessProfile {
    readableDatabase.rawQuery("SELECT profile_json FROM profile WHERE id = 1", null).use { cursor ->
      if (cursor.moveToFirst()) {
        return runCatching {
          json.decodeFromString<BusinessProfile>(cursor.getString(0))
        }.getOrDefault(BusinessProfile())
      }
    }
    return BusinessProfile()
  }

  fun saveProfile(profile: BusinessProfile) {
    val values = ContentValues().apply {
      put("id", 1)
      put("profile_json", json.encodeToString(profile))
    }
    writableDatabase.insertWithOnConflict("profile", null, values, SQLiteDatabase.CONFLICT_REPLACE)
  }

  companion object {
    private const val DB_NAME = "jobproof.db"
    private const val DB_VERSION = 1
  }
}
