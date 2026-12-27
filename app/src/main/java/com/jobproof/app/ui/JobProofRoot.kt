package com.jobproof.app.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.jobproof.app.data.BackupManager
import com.jobproof.app.data.BeforeAfterImageRenderer
import com.jobproof.app.data.BeforeAfterPair
import com.jobproof.app.data.BuiltInTemplates
import com.jobproof.app.data.BusinessProfile
import com.jobproof.app.data.FormatUtils
import com.jobproof.app.data.Job
import com.jobproof.app.data.JobProofDatabase
import com.jobproof.app.data.JobStatus
import com.jobproof.app.data.JobTemplate
import com.jobproof.app.data.PdfReportGenerator
import com.jobproof.app.data.PhotoItem
import com.jobproof.app.data.PhotoStorage
import com.jobproof.app.data.PhotoTag
import com.jobproof.app.data.RoomCondition
import com.jobproof.app.ui.components.AppTab
import com.jobproof.app.ui.components.FloatingGlassTabBar
import com.jobproof.app.ui.components.GhostCameraScreen
import com.jobproof.app.ui.components.PhotoDetailEditorOverlay
import com.jobproof.app.ui.screens.ExportPdfScreen
import com.jobproof.app.ui.screens.JobDetailScreen
import com.jobproof.app.ui.screens.JobsScreen
import com.jobproof.app.ui.screens.NewJobSheet
import com.jobproof.app.ui.screens.SettingsScreen
import com.jobproof.app.ui.screens.TemplatesScreen
import com.jobproof.app.ui.theme.JPTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.UUID

sealed interface Route {
  data object Tabs : Route
  data class JobDetail(val jobId: String) : Route
  data class ExportPdf(val jobId: String) : Route
}

class JobProofViewModel(
  private val context: Context,
  private val database: JobProofDatabase,
  val photoStorage: PhotoStorage,
  val pdfGenerator: PdfReportGenerator,
  val pairImageRenderer: BeforeAfterImageRenderer,
  private val backupManager: BackupManager
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val _jobs = MutableStateFlow<List<Job>>(emptyList())
  val jobs: StateFlow<List<Job>> = _jobs.asStateFlow()

  private val _photosByJob = MutableStateFlow<Map<String, List<PhotoItem>>>(emptyMap())
  val photosByJob: StateFlow<Map<String, List<PhotoItem>>> = _photosByJob.asStateFlow()

  private val _customTemplates = MutableStateFlow<List<JobTemplate>>(emptyList())
  val customTemplates: StateFlow<List<JobTemplate>> = _customTemplates.asStateFlow()

  private val _profile = MutableStateFlow(BusinessProfile())
  val profile: StateFlow<BusinessProfile> = _profile.asStateFlow()

  private val _isLoaded = MutableStateFlow(false)
  val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

  init {
    reloadAll()
  }

  fun reloadAll() {
    scope.launch {
      val loadedJobs = database.getAllJobs()
      val allPhotos = database.getAllPhotos().groupBy { it.jobId }
      val loadedTemplates = database.getCustomTemplates()
      val loadedProfile = database.getProfile()
      _jobs.value = loadedJobs
      _photosByJob.value = allPhotos
      _customTemplates.value = loadedTemplates
      _profile.value = loadedProfile
      _isLoaded.value = true
    }
  }

  fun createJob(
    title: String,
    client: String,
    address: String,
    notes: String,
    templateId: String,
    rooms: List<String>,
    onCreated: (Job) -> Unit
  ) {
    val now = System.currentTimeMillis()
    val job = Job(
      id = UUID.randomUUID().toString(),
      title = title,
      clientName = client,
      address = address,
      templateId = templateId,
      rooms = rooms,
      notes = notes,
      createdAt = now,
      updatedAt = now
    )
    scope.launch {
      database.upsertJob(job)
      _jobs.value = listOf(job) + _jobs.value
      withContext(Dispatchers.Main) { onCreated(job) }
    }
  }

  fun updateJob(job: Job) {
    val updated = job.copy(updatedAt = System.currentTimeMillis())
    scope.launch {
      database.upsertJob(updated)
      _jobs.value = _jobs.value.map { if (it.id == updated.id) updated else it }
        .sortedByDescending { it.updatedAt }
    }
  }

  fun markJobSent(jobId: String) {
    val target = _jobs.value.firstOrNull { it.id == jobId } ?: return
    updateJob(target.copy(status = JobStatus.SENT))
  }

  fun deleteJob(jobId: String) {
    scope.launch {
      database.deleteJob(jobId)
      photoStorage.deleteJobFolder(jobId)
      _jobs.value = _jobs.value.filterNot { it.id == jobId }
      _photosByJob.value = _photosByJob.value - jobId
    }
  }

  fun saveCapturedPhoto(
    jobId: String,
    tempFile: File,
    room: String,
    tag: PhotoTag,
    lat: Double?,
    lon: Double?,
    onDone: (Boolean) -> Unit
  ) {
    scope.launch {
      val ok = runCatching {
        val stored = photoStorage.saveBitmapFromFile(tempFile, jobId)
        val item = PhotoItem(
          id = stored.id,
          jobId = jobId,
          room = room,
          tag = tag,
          filePath = stored.fullPath,
          thumbPath = stored.thumbPath,
          capturedAt = System.currentTimeMillis(),
          latitude = lat,
          longitude = lon,
          sortOrder = _photosByJob.value[jobId].orEmpty().size
        )
        database.upsertPhoto(item)
        appendPhotoLocally(jobId, item)
      }.isSuccess
      tempFile.delete()
      withContext(Dispatchers.Main) { onDone(ok) }
    }
  }

  fun importGalleryPhotos(
    jobId: String,
    uris: List<Uri>,
    room: String,
    tag: PhotoTag,
    onDone: (Int) -> Unit
  ) {
    scope.launch {
      var added = 0
      uris.forEach { uri ->
        val stored = photoStorage.importFromUri(uri, jobId) ?: return@forEach
        val item = PhotoItem(
          id = stored.id,
          jobId = jobId,
          room = room,
          tag = tag,
          filePath = stored.fullPath,
          thumbPath = stored.thumbPath,
          capturedAt = System.currentTimeMillis() + added,
          sortOrder = _photosByJob.value[jobId].orEmpty().size
        )
        database.upsertPhoto(item)
        appendPhotoLocally(jobId, item)
        added++
      }
      withContext(Dispatchers.Main) { onDone(added) }
    }
  }

  private fun appendPhotoLocally(jobId: String, item: PhotoItem) {
    val current = _photosByJob.value[jobId].orEmpty()
    _photosByJob.value = _photosByJob.value + (jobId to (current + item))
    val job = _jobs.value.firstOrNull { it.id == jobId }
    if (job != null) {
      val updatedRooms = if (item.room in job.rooms) job.rooms else job.rooms + item.room
      val updatedJob = job.copy(rooms = updatedRooms, updatedAt = System.currentTimeMillis())
      database.upsertJob(updatedJob)
      _jobs.value = _jobs.value.map { if (it.id == jobId) updatedJob else it }
        .sortedByDescending { it.updatedAt }
    }
  }

  fun updatePhoto(updated: PhotoItem, editedBitmap: Bitmap?) {
    scope.launch {
      if (editedBitmap != null) {
        photoStorage.saveEditedBitmap(editedBitmap, updated.filePath, updated.thumbPath)
        editedBitmap.recycle()
      }
      database.upsertPhoto(updated)
      val current = _photosByJob.value[updated.jobId].orEmpty()
      _photosByJob.value = _photosByJob.value + (
        updated.jobId to current.map { if (it.id == updated.id) updated else it }
        )
    }
  }

  fun deletePhoto(photo: PhotoItem) {
    scope.launch {
      database.deletePhoto(photo.id)
      photoStorage.deletePhotoFiles(photo)
      val current = _photosByJob.value[photo.jobId].orEmpty()
      _photosByJob.value = _photosByJob.value + (
        photo.jobId to current.filterNot { it.id == photo.id }
        )
    }
  }

  fun createCustomTemplate(name: String, subtitle: String, rooms: List<String>) {
    val tpl = JobTemplate(
      name = name,
      subtitle = subtitle,
      iconName = "custom",
      rooms = rooms,
      isBuiltIn = false
    )
    scope.launch {
      database.upsertTemplate(tpl)
      _customTemplates.value = listOf(tpl) + _customTemplates.value
    }
  }

  fun deleteCustomTemplate(templateId: String) {
    scope.launch {
      database.deleteTemplate(templateId)
      _customTemplates.value = _customTemplates.value.filterNot { it.id == templateId }
    }
  }

  fun updateProfile(newProfile: BusinessProfile) {
    _profile.value = newProfile
    scope.launch { database.saveProfile(newProfile) }
  }

  fun saveLogo(uri: Uri, onResult: (Boolean) -> Unit) {
    scope.launch {
      val path = photoStorage.saveLogoFromUri(uri)
      if (path != null) {
        val next = _profile.value.copy(logoPath = path)
        database.saveProfile(next)
        _profile.value = next
      }
      withContext(Dispatchers.Main) { onResult(path != null) }
    }
  }

  fun removeLogo() {
    scope.launch {
      photoStorage.removeLogo()
      val next = _profile.value.copy(logoPath = null)
      database.saveProfile(next)
      _profile.value = next
    }
  }

  fun setRoomCondition(jobId: String, room: String, condition: RoomCondition?) {
    val target = _jobs.value.firstOrNull { it.id == jobId } ?: return
    val nextMap = target.roomConditions.toMutableMap().apply {
      if (condition == null) remove(room) else put(room, condition)
    }
    updateJob(target.copy(roomConditions = nextMap))
  }

  fun saveSignature(jobId: String, role: String, signerName: String, bitmap: Bitmap) {
    val target = _jobs.value.firstOrNull { it.id == jobId } ?: return
    scope.launch {
      val path = photoStorage.saveSignature(bitmap, jobId, role)
      bitmap.recycle()
      val now = System.currentTimeMillis()
      val updated = if (role == "provider") {
        target.copy(providerSignaturePath = path, providerSignerName = signerName, signedAt = now, updatedAt = now)
      } else {
        target.copy(clientSignaturePath = path, clientSignerName = signerName, signedAt = now, updatedAt = now)
      }
      database.upsertJob(updated)
      _jobs.value = _jobs.value.map { if (it.id == updated.id) updated else it }
        .sortedByDescending { it.updatedAt }
    }
  }

  fun removeSignature(jobId: String, role: String) {
    val target = _jobs.value.firstOrNull { it.id == jobId } ?: return
    scope.launch {
      val updated = if (role == "provider") {
        photoStorage.deleteSignatureFile(target.providerSignaturePath)
        target.copy(providerSignaturePath = null, providerSignerName = "", updatedAt = System.currentTimeMillis())
      } else {
        photoStorage.deleteSignatureFile(target.clientSignaturePath)
        target.copy(clientSignaturePath = null, clientSignerName = "", updatedAt = System.currentTimeMillis())
      }
      database.upsertJob(updated)
      _jobs.value = _jobs.value.map { if (it.id == updated.id) updated else it }
        .sortedByDescending { it.updatedAt }
    }
  }

  fun setLastOpenJobId(jobId: String?) {
    if (_profile.value.lastOpenJobId == jobId) return
    updateProfile(_profile.value.copy(lastOpenJobId = jobId))
  }

  fun dismissBackupReminder() {
    updateProfile(_profile.value.copy(backupReminderDismissedAt = System.currentTimeMillis()))
  }

  fun renderPairShareImage(job: Job, pair: BeforeAfterPair, onReady: (File?) -> Unit) {
    scope.launch {
      val file = runCatching {
        pairImageRenderer.renderPairCard(job, pair, _profile.value, _profile.value.burnTimestampOnExport)
      }.getOrNull()
      withContext(Dispatchers.Main) { onReady(file) }
    }
  }

  fun exportBackup(uri: Uri, onDone: (Result<Int>) -> Unit) {
    scope.launch {
      val res = runCatching {
        val count = backupManager.exportBackupToUri(uri)
        val nextProfile = _profile.value.copy(lastBackupAt = System.currentTimeMillis())
        database.saveProfile(nextProfile)
        _profile.value = nextProfile
        count
      }
      withContext(Dispatchers.Main) { onDone(res) }
    }
  }

  fun restoreBackup(uri: Uri, onDone: (Result<String>) -> Unit) {
    scope.launch {
      val res = runCatching {
        val result = backupManager.restoreBackupFromUri(uri)
        reloadAll()
        "Restored ${result.jobsRestored} jobs and ${result.photosRestored} photos"
      }
      withContext(Dispatchers.Main) { onDone(res) }
    }
  }

  @SuppressLint("MissingPermission")
  fun getLastKnownLocationIfAllowed(): Pair<Double?, Double?> {
    if (!_profile.value.includeLocationInReport) return null to null
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
      PackageManager.PERMISSION_GRANTED
    if (!fine && !coarse) return null to null

    return try {
      val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
      val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
      var best: Location? = null
      for (p in providers) {
        val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull() ?: continue
        if (best == null || loc.accuracy < best.accuracy) best = loc
      }
      best?.latitude to best?.longitude
    } catch (_: Exception) {
      null to null
    }
  }
}

@Composable
fun JobProofRoot(viewModel: JobProofViewModel) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  val jobs by viewModel.jobs.collectAsState()
  val photosByJob by viewModel.photosByJob.collectAsState()
  val customTemplates by viewModel.customTemplates.collectAsState()
  val profile by viewModel.profile.collectAsState()
  val isLoaded by viewModel.isLoaded.collectAsState()

  val allTemplates = remember(customTemplates) { customTemplates + BuiltInTemplates.all }

  var selectedTab by remember { mutableStateOf(AppTab.JOBS) }
  var route by remember { mutableStateOf<Route>(Route.Tabs) }
  var restoredLastJobOnce by remember { mutableStateOf(false) }

  // Restore last open job once after initial load (fixes losing place when app is killed/reopened)
  androidx.compose.runtime.LaunchedEffect(isLoaded) {
    if (isLoaded && !restoredLastJobOnce) {
      restoredLastJobOnce = true
      val lastId = profile.lastOpenJobId
      if (!lastId.isNullOrBlank() && jobs.any { it.id == lastId }) {
        route = Route.JobDetail(lastId)
      }
    }
  }

  val showBackupReminder = remember(jobs.size, profile.lastBackupAt, profile.backupReminderDismissedAt) {
    FormatUtils.isBackupReminderDue(
      jobCount = jobs.size,
      lastBackupAt = profile.lastBackupAt,
      dismissedAt = profile.backupReminderDismissedAt
    )
  }
  var showNewJobSheet by remember { mutableStateOf(false) }
  var pendingTemplate by remember { mutableStateOf<JobTemplate?>(null) }
  var editingJob by remember { mutableStateOf<Job?>(null) }
  var activePhotoEditor by remember { mutableStateOf<PhotoItem?>(null) }
  var showGhostCamera by remember { mutableStateOf(false) }
  var pendingGhostRef by remember { mutableStateOf<PhotoItem?>(null) }

  // Camera capture pending context
  var pendingCaptureJobId by remember { mutableStateOf<String?>(null) }
  var pendingCaptureRoom by remember { mutableStateOf("General") }
  var pendingCaptureTag by remember { mutableStateOf(PhotoTag.BEFORE) }
  var pendingCaptureFile by remember { mutableStateOf<File?>(null) }

  // PDF Save pending file
  var pendingPdfSaveFile by remember { mutableStateOf<File?>(null) }

  fun showMessage(msg: String) {
    scope.launch { snackbarHostState.showSnackbar(msg) }
  }

  val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
    val file = pendingCaptureFile
    val jobId = pendingCaptureJobId
    if (success && file != null && jobId != null) {
      val (lat, lon) = viewModel.getLastKnownLocationIfAllowed()
      viewModel.saveCapturedPhoto(jobId, file, pendingCaptureRoom, pendingCaptureTag, lat, lon) { ok ->
        if (!ok) showMessage("Could not save photo")
      }
    } else {
      file?.delete()
    }
    pendingCaptureFile = null
  }

  val cameraPermissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
  ) { granted ->
    if (granted) {
      showGhostCamera = true
    } else {
      showMessage("Camera permission is needed to take job photos.")
    }
  }

  val galleryLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25)
  ) { uris ->
    val jobId = pendingCaptureJobId ?: return@rememberLauncherForActivityResult
    if (uris.isNotEmpty()) {
      viewModel.importGalleryPhotos(jobId, uris, pendingCaptureRoom, pendingCaptureTag) { count ->
        if (count > 0) showMessage("Added $count ${if (count == 1) "photo" else "photos"}")
      }
    }
  }

  val logoPickerLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.PickVisualMedia()
  ) { uri ->
    if (uri != null) {
      viewModel.saveLogo(uri) { ok ->
        showMessage(if (ok) "Business logo updated" else "Could not load logo image")
      }
    }
  }

  val savePdfLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("application/pdf")
  ) { uri ->
    val source = pendingPdfSaveFile
    if (uri != null && source != null && source.exists()) {
      scope.launch {
        val ok = withContext(Dispatchers.IO) {
          runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
              FileInputStream(source).use { input -> input.copyTo(out) }
            } ?: error("Output stream unavailable")
          }.isSuccess
        }
        showMessage(if (ok) "PDF saved to phone" else "Failed to save PDF")
      }
    }
    pendingPdfSaveFile = null
  }

  val exportBackupLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("application/zip")
  ) { uri ->
    if (uri != null) {
      viewModel.exportBackup(uri) { res ->
        res.onSuccess { count -> showMessage("Backup saved ($count jobs)") }
          .onFailure { showMessage("Backup failed") }
      }
    }
  }

  val restoreBackupLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocument()
  ) { uri ->
    if (uri != null) {
      viewModel.restoreBackup(uri) { res ->
        res.onSuccess { msg -> showMessage(msg) }
          .onFailure { showMessage("Could not restore backup file") }
      }
    }
  }

  fun launchCameraFor(jobId: String, room: String, tag: PhotoTag, ghostRef: PhotoItem? = null) {
    pendingCaptureJobId = jobId
    pendingCaptureRoom = room
    pendingCaptureTag = tag
    pendingGhostRef = ghostRef
    val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
      PackageManager.PERMISSION_GRANTED
    if (hasPerm) {
      showGhostCamera = true
    } else {
      cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }
  }

  fun launchSystemCameraFallback() {
    showGhostCamera = false
    val file = viewModel.photoStorage.createTempCameraFile()
    pendingCaptureFile = file
    cameraLauncher.launch(viewModel.photoStorage.uriForFile(file))
  }

  fun launchGalleryFor(jobId: String, room: String, tag: PhotoTag) {
    pendingCaptureJobId = jobId
    pendingCaptureRoom = room
    pendingCaptureTag = tag
    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
  }

  // Proper Android back navigation (never closes app unexpectedly!)
  BackHandler(enabled = showGhostCamera || activePhotoEditor != null || showNewJobSheet || route != Route.Tabs || selectedTab != AppTab.JOBS) {
    when {
      showGhostCamera -> {
        showGhostCamera = false
        pendingGhostRef = null
      }
      activePhotoEditor != null -> activePhotoEditor = null
      showNewJobSheet -> {
        showNewJobSheet = false
        editingJob = null
        pendingTemplate = null
      }
      route is Route.ExportPdf -> route = Route.JobDetail((route as Route.ExportPdf).jobId)
      route is Route.JobDetail -> {
        viewModel.setLastOpenJobId(null)
        route = Route.Tabs
      }
      selectedTab != AppTab.JOBS -> selectedTab = AppTab.JOBS
    }
  }

  Scaffold(
    containerColor = JPTheme.colors.background,
    snackbarHost = { SnackbarHost(snackbarHostState) }
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(bottom = 0.dp)
    ) {
      AnimatedContent(
        targetState = route,
        transitionSpec = {
          if (targetState !is Route.Tabs) {
            (slideInHorizontally(tween(240)) { it / 4 } + fadeIn(tween(200))) togetherWith
              (slideOutHorizontally(tween(220)) { -it / 6 } + fadeOut(tween(160)))
          } else {
            (slideInHorizontally(tween(220)) { -it / 6 } + fadeIn(tween(180))) togetherWith
              (slideOutHorizontally(tween(220)) { it / 4 } + fadeOut(tween(160)))
          }
        },
        label = "rootRoute"
      ) { current ->
        when (current) {
          Route.Tabs -> {
            Box(modifier = Modifier.fillMaxSize()) {
              when (selectedTab) {
                AppTab.JOBS -> JobsScreen(
                  jobs = jobs,
                  photosByJob = photosByJob,
                  templates = allTemplates,
                  photoStorage = viewModel.photoStorage,
                  showBackupReminder = showBackupReminder,
                  onBackupNow = {
                    val fileName = "JobProof_Backup_${FormatUtils.safeFileName(FormatUtils.shortDate(System.currentTimeMillis()))}.zip"
                    exportBackupLauncher.launch(fileName)
                  },
                  onDismissBackupReminder = { viewModel.dismissBackupReminder() },
                  onOpenJob = { job ->
                    viewModel.setLastOpenJobId(job.id)
                    route = Route.JobDetail(job.id)
                  },
                  onQuickStartTemplate = { tpl ->
                    pendingTemplate = tpl
                    editingJob = null
                    showNewJobSheet = true
                  },
                  onNewJob = {
                    pendingTemplate = null
                    editingJob = null
                    showNewJobSheet = true
                  }
                )
                AppTab.TEMPLATES -> TemplatesScreen(
                  builtInTemplates = BuiltInTemplates.all,
                  customTemplates = customTemplates,
                  onUseTemplate = { tpl ->
                    pendingTemplate = tpl
                    editingJob = null
                    showNewJobSheet = true
                  },
                  onCreateTemplate = { name, sub, rooms ->
                    viewModel.createCustomTemplate(name, sub, rooms)
                    showMessage("Template \"$name\" created")
                  },
                  onDeleteTemplate = { tpl ->
                    viewModel.deleteCustomTemplate(tpl.id)
                    showMessage("Template deleted")
                  }
                )
                AppTab.SETTINGS -> SettingsScreen(
                  profile = profile,
                  jobCount = jobs.size,
                  photoCount = photosByJob.values.sumOf { it.size },
                  onUpdateProfile = { viewModel.updateProfile(it) },
                  onPickLogo = {
                    logoPickerLauncher.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  },
                  onRemoveLogo = { viewModel.removeLogo() },
                  onExportBackup = {
                    val fileName = "JobProof_Backup_${FormatUtils.safeFileName(FormatUtils.shortDate(System.currentTimeMillis()))}.zip"
                    exportBackupLauncher.launch(fileName)
                  },
                  onRestoreBackup = {
                    restoreBackupLauncher.launch(arrayOf("application/zip", "*/*"))
                  }
                )
              }

              FloatingGlassTabBar(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                onNewJob = {
                  pendingTemplate = null
                  editingJob = null
                  showNewJobSheet = true
                },
                modifier = Modifier
                  .align(Alignment.BottomCenter)
                  .navigationBarsPadding()
                  .padding(bottom = 14.dp)
              )
            }
          }

          is Route.JobDetail -> {
            val job = jobs.firstOrNull { it.id == current.jobId }
            if (job == null) {
              route = Route.Tabs
            } else {
              JobDetailScreen(
                job = job,
                photos = photosByJob[job.id].orEmpty(),
                photoStorage = viewModel.photoStorage,
                onBack = {
                  viewModel.setLastOpenJobId(null)
                  route = Route.Tabs
                },
                onEditJob = {
                  editingJob = job
                  pendingTemplate = null
                  showNewJobSheet = true
                },
                onDeleteJob = {
                  viewModel.setLastOpenJobId(null)
                  viewModel.deleteJob(job.id)
                  route = Route.Tabs
                  showMessage("Job deleted")
                },
                onCapturePhoto = { room, tag, ghostRef -> launchCameraFor(job.id, room, tag, ghostRef) },
                onPickGallery = { room, tag -> launchGalleryFor(job.id, room, tag) },
                onOpenPhoto = { photo -> activePhotoEditor = photo },
                onSharePairImage = { pair ->
                  viewModel.renderPairShareImage(job, pair) { file ->
                    if (file != null) {
                      val uri = viewModel.photoStorage.uriForFile(file)
                      val share = Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "${job.title} - ${pair.room}")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                      }
                      context.startActivity(Intent.createChooser(share, "Share Before & After"))
                    } else {
                      showMessage("Could not create image")
                    }
                  }
                },
                onSetRoomCondition = { room, condition ->
                  viewModel.setRoomCondition(job.id, room, condition)
                },
                onOpenExport = { route = Route.ExportPdf(job.id) }
              )
            }
          }

          is Route.ExportPdf -> {
            val job = jobs.firstOrNull { it.id == current.jobId }
            if (job == null) {
              route = Route.Tabs
            } else {
              ExportPdfScreen(
                job = job,
                photos = photosByJob[job.id].orEmpty(),
                profile = profile,
                photoStorage = viewModel.photoStorage,
                pdfGenerator = viewModel.pdfGenerator,
                onBack = { route = Route.JobDetail(job.id) },
                onSaveSignature = { role, name, bmp ->
                  viewModel.saveSignature(job.id, role, name, bmp)
                  showMessage("Signature saved")
                },
                onRemoveSignature = { role ->
                  viewModel.removeSignature(job.id, role)
                  showMessage("Signature removed")
                },
                onSharePdf = { file ->
                  viewModel.markJobSent(job.id)
                  val uri = viewModel.photoStorage.uriForFile(file)
                  val share = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, job.title)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                  }
                  context.startActivity(Intent.createChooser(share, "Share PDF Report"))
                },
                onSavePdf = { file ->
                  pendingPdfSaveFile = file
                  savePdfLauncher.launch(file.name)
                }
              )
            }
          }
        }
      }

      // Full-screen Apple Camera-style Ghost Overlay viewfinder
      if (showGhostCamera && pendingCaptureJobId != null) {
        GhostCameraScreen(
          room = pendingCaptureRoom,
          tag = pendingCaptureTag,
          ghostPhoto = pendingGhostRef,
          photoStorage = viewModel.photoStorage,
          onPhotoCaptured = { file ->
            val jobId = pendingCaptureJobId ?: return@GhostCameraScreen
            val (lat, lon) = viewModel.getLastKnownLocationIfAllowed()
            viewModel.saveCapturedPhoto(jobId, file, pendingCaptureRoom, pendingCaptureTag, lat, lon) { ok ->
              showMessage(if (ok) "Saved ${pendingCaptureTag.label} photo" else "Could not save photo")
            }
            showGhostCamera = false
            pendingGhostRef = null
          },
          onUseSystemCamera = { launchSystemCameraFallback() },
          onError = { msg -> showMessage(msg) },
          onDismiss = {
            showGhostCamera = false
            pendingGhostRef = null
          }
        )
      }

      // Full-screen Apple Photos-style editor + finger markup
      val editingPhoto = activePhotoEditor
      if (editingPhoto != null) {
        val jobRooms = jobs.firstOrNull { it.id == editingPhoto.jobId }?.rooms ?: listOf(editingPhoto.room)
        PhotoDetailEditorOverlay(
          photo = editingPhoto,
          rooms = jobRooms,
          photoStorage = viewModel.photoStorage,
          onSave = { updated, editedBitmap ->
            viewModel.updatePhoto(updated, editedBitmap)
            activePhotoEditor = null
            showMessage("Photo updated")
          },
          onDelete = {
            viewModel.deletePhoto(editingPhoto)
            activePhotoEditor = null
            showMessage("Photo removed")
          },
          onDismiss = { activePhotoEditor = null }
        )
      }

      if (showNewJobSheet) {
        NewJobSheet(
          templates = allTemplates,
          initialTemplate = pendingTemplate,
          existingJob = editingJob,
          onDismiss = {
            showNewJobSheet = false
            editingJob = null
            pendingTemplate = null
          },
          onSave = { title, client, address, notes, tplId, rooms ->
            val currentEditing = editingJob
            if (currentEditing == null) {
              viewModel.createJob(title, client, address, notes, tplId, rooms) { created ->
                showNewJobSheet = false
                pendingTemplate = null
                viewModel.setLastOpenJobId(created.id)
                route = Route.JobDetail(created.id)
              }
            } else {
              viewModel.updateJob(
                currentEditing.copy(
                  title = title,
                  clientName = client,
                  address = address,
                  notes = notes,
                  rooms = rooms
                )
              )
              showNewJobSheet = false
              editingJob = null
            }
          }
        )
      }
    }
  }
}
