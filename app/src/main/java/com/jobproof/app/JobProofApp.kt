package com.jobproof.app

import android.app.Application
import com.jobproof.app.data.BackupManager
import com.jobproof.app.data.BeforeAfterImageRenderer
import com.jobproof.app.data.JobProofDatabase
import com.jobproof.app.data.PdfReportGenerator
import com.jobproof.app.data.PhotoStorage

class JobProofApp : Application() {
  lateinit var database: JobProofDatabase
    private set
  lateinit var photoStorage: PhotoStorage
    private set
  lateinit var pdfGenerator: PdfReportGenerator
    private set
  lateinit var pairImageRenderer: BeforeAfterImageRenderer
    private set
  lateinit var backupManager: BackupManager
    private set

  override fun onCreate() {
    super.onCreate()
    database = JobProofDatabase(this)
    photoStorage = PhotoStorage(this)
    pdfGenerator = PdfReportGenerator(photoStorage)
    pairImageRenderer = BeforeAfterImageRenderer(photoStorage)
    backupManager = BackupManager(this, database, photoStorage)
  }
}
