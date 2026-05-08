# KaraokeFlow — Background Processing Strategy

## Overview

KaraokeFlow's processing pipeline can run for 5–45 minutes on mid-range devices. The strategy must survive:
- App navigation away during processing
- System-initiated process death
- Device reboot
- Thermal throttling
- Low battery conditions

The solution is a **WorkManager chained work sequence** backed by Room as the source of truth for job state, with Foreground Services for the two long-running inference stages.

---

## Processing Pipeline Architecture

```
[User selects audio file]
         │
         ▼
┌─────────────────┐
│  DecodeWorker   │  Duration: 30s–3min
│  (EXPEDITED)    │  FFmpeg: any format → 44.1kHz stereo WAV + 16kHz mono WAV
└────────┬────────┘
         │ Data: decodedWavPath, whisperWavPath
         ▼
┌──────────────────────────┐
│  StemSeparationWorker    │  Duration: 3–20min (GPU), 10–40min (CPU)
│  (FOREGROUND SERVICE)    │  TFLite Demucs 2-stem INT8 → vocal.wav + instrumental.wav
└───────────┬──────────────┘
            │ Data: vocalPath, instrumentalPath
            ▼
┌──────────────────────────┐
│  TranscriptionWorker     │  Duration: 2–10min (GPU), 5–20min (CPU)
│  (FOREGROUND SERVICE)    │  Whisper TFLite batch mode → word-level segments JSON
└───────────┬──────────────┘
            │ Data: transcriptionJsonPath
            ▼
┌─────────────────┐
│ AlignmentWorker │  Duration: 5–30s
│  (SHORT_LIVED)  │  DTW alignment refinement → AlignedLyrics JSON
└────────┬────────┘
         │ Data: alignedLyricsJsonPath
         ▼
┌──────────────────────┐
│ LrcGenerationWorker  │  Duration: 1–5s
│  (SHORT_LIVED)       │  Room insert + LRC file write → COMPLETED
└──────────────────────┘
```

---

## Job Status Lifecycle

```
QUEUED
  │
  ├─► DECODING
  │       │
  │       ├─► SEPARATING
  │       │       │
  │       │       ├─► TRANSCRIBING
  │       │       │       │
  │       │       │       ├─► ALIGNING
  │       │       │       │       │
  │       │       │       │       └─► LRC_GENERATION ─► COMPLETED
  │       │       │       │
  │       │       │       └─► FAILED (transcription error)
  │       │       │
  │       │       └─► FAILED (separation error / OOM)
  │       │
  │       └─► FAILED (decode error / unsupported format)
  │
  └─► CANCELLED (user-initiated)

Any stage may transition to PAUSED when:
  - Thermal status SEVERE (30s delay before retry)
  - Thermal status CRITICAL (full Result.retry() with 5-min backoff)
```

### `ProcessingJobStatus` Enum

```kotlin
enum class ProcessingJobStatus {
    QUEUED,
    DECODING,
    SEPARATING,
    TRANSCRIBING,
    ALIGNING,
    LRC_GENERATION,
    COMPLETED,
    FAILED,
    CANCELLED,
    PAUSED,
}
```

---

## WorkManager Chain Definition

```kotlin
// In ProcessingRepositoryImpl (core:data)
fun enqueueProcessingChain(songId: String, jobId: String): UUID {
    val decodeRequest = OneTimeWorkRequestBuilder<DecodeWorker>()
        .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
        .setInputData(workDataOf(KEY_SONG_ID to songId, KEY_JOB_ID to jobId))
        .setConstraints(Constraints.Builder().setRequiresStorageNotLow(true).build())
        .addTag(TAG_PROCESSING)
        .addTag("$TAG_JOB_PREFIX$jobId")
        .build()

    val separationRequest = OneTimeWorkRequestBuilder<StemSeparationWorker>()
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
        .setConstraints(
            Constraints.Builder()
                .setRequiresStorageNotLow(true)
                .setRequiresBatteryNotLow(true)
                .build()
        )
        .addTag(TAG_PROCESSING)
        .addTag("$TAG_JOB_PREFIX$jobId")
        .build()

    val transcriptionRequest = OneTimeWorkRequestBuilder<TranscriptionWorker>()
        .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
        .setConstraints(
            Constraints.Builder()
                .setRequiresStorageNotLow(true)
                .setRequiresBatteryNotLow(true)
                .build()
        )
        .addTag(TAG_PROCESSING)
        .addTag("$TAG_JOB_PREFIX$jobId")
        .build()

    val alignmentRequest = OneTimeWorkRequestBuilder<AlignmentWorker>()
        .setInputData(workDataOf(KEY_JOB_ID to jobId))
        .addTag(TAG_PROCESSING)
        .build()

    val lrcRequest = OneTimeWorkRequestBuilder<LrcGenerationWorker>()
        .setInputData(workDataOf(KEY_SONG_ID to songId, KEY_JOB_ID to jobId))
        .addTag(TAG_PROCESSING)
        .build()

    workManager
        .beginUniqueWork(
            "$UNIQUE_WORK_PREFIX$songId",
            ExistingWorkPolicy.KEEP,  // Prevents re-queue if already running
            decodeRequest,
        )
        .then(separationRequest)
        .then(transcriptionRequest)
        .then(alignmentRequest)
        .then(lrcRequest)
        .enqueue()

    return decodeRequest.id
}
```

### Why `ExistingWorkPolicy.KEEP`

If the user navigates away and returns, or the app is killed and relaunched, we must not restart a potentially 30-minute stem separation job from the beginning. `KEEP` ensures the in-flight chain continues without interruption.

---

## Foreground Service Strategy

### Android 14+ Requirements

`StemSeparationWorker` and `TranscriptionWorker` run for potentially 10–40 minutes. They must provide `ForegroundInfo` with the correct service type.

**AndroidManifest.xml:**

```xml
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_DATA_PROCESSING" />

<service
    android:name="androidx.work.impl.foreground.SystemForegroundService"
    android:foregroundServiceType="dataProcessing"
    tools:node="merge" />
```

**Worker implementation:**

```kotlin
override suspend fun getForegroundInfo(): ForegroundInfo {
    val notification = buildProgressNotification(
        title = "Processing audio",
        progress = currentProgress,
        channelId = CHANNEL_PROCESSING,
    )
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        ForegroundInfo(
            NOTIFICATION_ID_PROCESSING,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_PROCESSING,
        )
    } else {
        ForegroundInfo(NOTIFICATION_ID_PROCESSING, notification)
    }
}
```

### Notification Channel

Channel `CHANNEL_PROCESSING` created at app startup in `KaraokeApplication`:

```kotlin
NotificationChannel(
    CHANNEL_PROCESSING,
    "Audio Processing",
    NotificationManager.IMPORTANCE_LOW,
).apply {
    description = "Shown while your song is being processed"
    setShowBadge(false)
}
```

`IMPORTANCE_LOW` — no sound, no heads-up. Users see progress silently in the notification tray.

---

## Idempotency and Partial Output Recovery

Every worker is designed to be **idempotent**: re-running a worker that already completed its stage is a no-op, not a second full inference pass.

### Checkpointing via `CachedOutputEntity`

```kotlin
// Called at the start of each worker's doWork()
private suspend fun resolveOrProduce(
    songId: String,
    outputType: CacheOutputType,
    produce: suspend () -> File,
): File {
    val cached = cachedOutputDao.getByType(songId, outputType.name)
    if (cached != null && File(cached.filePath ?: "").exists()) {
        val actualChecksum = File(cached.filePath!!).sha256()
        if (actualChecksum == cached.checksum) {
            return File(cached.filePath!!)
        }
    }
    val result = produce()
    cachedOutputDao.upsert(
        CachedOutputEntity(
            cacheId = UuidGenerator.generate(),
            songId = songId,
            outputType = outputType.name,
            filePath = result.absolutePath,
            checksum = result.sha256(),
            sizeBytes = result.length(),
            modelPipelineVersion = BuildConfig.MODEL_PIPELINE_VERSION,
            createdAtMs = System.currentTimeMillis(),
            lastAccessedAtMs = System.currentTimeMillis(),
        )
    )
    return result
}
```

### Reboot Survival

WorkManager automatically persists its job queue to its own internal Room database. Jobs survive reboots without any additional `BOOT_COMPLETED` receiver.

Additional safeguard: on app cold start, `ProcessingRepositoryImpl` queries for any `ProcessingJobEntity` in a non-terminal status (`QUEUED`, `DECODING`, `SEPARATING`, `TRANSCRIBING`, `ALIGNING`, `LRC_GENERATION`) and verifies that WorkManager has a corresponding live job. If WorkManager's record is missing (cleared by system), the job is re-enqueued. Idempotency guarantees the re-enqueued workers skip already-completed stages.

---

## Retry Strategy

### Per-Worker Retry Configuration

| Worker | BackoffPolicy | Initial Delay | Max Attempts | Failure Modes |
|---|---|---|---|---|
| `DecodeWorker` | LINEAR | 15s | 2 | Unsupported format → immediate failure |
| `StemSeparationWorker` | EXPONENTIAL | 30s | 3 | Recoverable TFLite errors retry; OOM → immediate failure |
| `TranscriptionWorker` | EXPONENTIAL | 30s | 3 | Recoverable errors retry; OOM → immediate failure |
| `AlignmentWorker` | LINEAR | 10s | 2 | Pure CPU; rarely fails |
| `LrcGenerationWorker` | LINEAR | 10s | 2 | IO failures only |

### Worker Error Handling Pattern

```kotlin
override suspend fun doWork(): Result {
    return try {
        setForeground(getForegroundInfo())
        performWork()
        Result.success(buildOutputData())
    } catch (e: OutOfMemoryError) {
        markJobFailed(ErrorCode.OUT_OF_MEMORY)
        Result.failure(buildFailureData(ErrorCode.OUT_OF_MEMORY))
    } catch (e: StemSeparationException) when (e.isRecoverable && runAttemptCount < MAX_RETRIES) {
        markJobStatus(ProcessingJobStatus.QUEUED)
        Result.retry()
    } catch (e: StemSeparationException) {
        markJobFailed(ErrorCode.SEPARATION_FAILED)
        Result.failure(buildFailureData(ErrorCode.SEPARATION_FAILED))
    } catch (e: CancellationException) {
        markJobStatus(ProcessingJobStatus.CANCELLED)
        throw e  // Re-throw: WorkManager handles cancellation propagation
    } catch (e: Exception) {
        markJobFailed(ErrorCode.UNKNOWN)
        Result.failure(buildFailureData(ErrorCode.UNKNOWN))
    }
}
```

---

## Thermal Throttling

### Monitoring During Inference

TFLite inference runs in chunks (≤ 30 seconds of audio per chunk). Between each chunk, the worker checks device thermal status:

```kotlin
private enum class ThermalAction { CONTINUE, REDUCE_BATCH, PAUSE, ABORT }

private fun checkThermalStatus(): ThermalAction {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return ThermalAction.CONTINUE
    return when (thermalManager.currentThermalStatus) {
        PowerManager.THERMAL_STATUS_NONE,
        PowerManager.THERMAL_STATUS_LIGHT -> ThermalAction.CONTINUE
        PowerManager.THERMAL_STATUS_MODERATE -> ThermalAction.REDUCE_BATCH
        PowerManager.THERMAL_STATUS_SEVERE -> ThermalAction.PAUSE
        PowerManager.THERMAL_STATUS_CRITICAL,
        PowerManager.THERMAL_STATUS_EMERGENCY,
        PowerManager.THERMAL_STATUS_SHUTDOWN -> ThermalAction.ABORT
        else -> ThermalAction.CONTINUE
    }
}
```

### Response Actions

| Thermal Status | Action | Effect |
|---|---|---|
| NONE / LIGHT | Continue | Full chunk size (30s) |
| MODERATE | Reduce batch | 15s chunk size |
| SEVERE | Pause 30s | `delay(30_000)` before next chunk; UI shows "cooling" state |
| CRITICAL / EMERGENCY | Abort and retry | `Result.retry()` with 5-minute exponential backoff |
| SHUTDOWN | Abort, no retry | `Result.failure()` — device is shutting down |

### UI State for Thermal Pause

`ProcessingJobStatus.PAUSED` is set on the Room entity when a thermal delay begins. The `:feature:processing` screen observes this and displays a "Your device is cooling down, processing will resume shortly" message.

---

## Battery and Performance Considerations

### Constraints

```kotlin
Constraints.Builder()
    .setRequiresBatteryNotLow(true)     // Battery > ~15%; system-defined threshold
    .setRequiresStorageNotLow(true)     // Storage > ~10% free
    .build()
```

`DecodeWorker` uses `setExpedited()` because it is directly user-triggered (< 3 minutes) and starts immediately after user action. Longer inference workers do not use expedited to avoid quota exhaustion.

### Charging-Aware Re-Queue (Phase 5)

Post-MVP enhancement: if `requiresBatteryNotLow()` blocks processing, detect when charging begins (via `ACTION_POWER_CONNECTED` broadcast) and re-queue immediately instead of waiting for WorkManager's default retry delay.

### Doze Mode

WorkManager uses `JobScheduler` internally on API 23+, which is Doze-aware. Processing jobs will pause during Doze windows and resume on maintenance windows or when the device exits Doze. This is acceptable behavior — karaoke processing is not time-critical to the second.

Expedited `DecodeWorker` is exempt from Doze restrictions per the WorkManager expedited work contract.

---

## Cleanup Strategy

### On COMPLETED

No cleanup required. Stems and LRC are long-term cached assets. `CachedOutputEntity` records their paths.

### On FAILED / CANCELLED

```kotlin
// In ProcessingRepositoryImpl
suspend fun cleanupFailedJob(jobId: String, songId: String) {
    // 1. Cancel WorkManager chain
    workManager.cancelAllWorkByTag("$TAG_JOB_PREFIX$jobId")

    // 2. Delete partial output files
    cachedOutputDao.getAll(songId).forEach { cached ->
        cached.filePath?.let { File(it).deleteQuietly() }
    }
    cachedOutputDao.deleteAll(songId)

    // 3. Delete partial stems
    audioStemDao.getBySongId(songId).forEach { stem ->
        File(stem.filePath).deleteQuietly()
    }
    audioStemDao.deleteBySongId(songId)

    // 4. Mark job terminal in Room
    processingJobDao.markFailed(jobId, ErrorCode.CLEANUP.name, "Job cancelled and cleaned up")
}
```

### Storage Pressure

When device storage is low (< 10%), WorkManager's `requiresStorageNotLow()` constraint automatically pauses the job. No explicit handling needed.

A periodic `WorkManager` job (`StorageCleanupWorker`, weekly, `requiresDeviceIdle = true`) scans for `CachedOutputEntity` rows where the corresponding `SongEntity` has been deleted and removes orphaned files.

---

## Worker Interaction with Hilt

All workers are annotated with `@HiltWorker` and injected via `HiltWorkerFactory`:

```kotlin
// In :app/KaraokeApplication.kt
@HiltAndroidApp
class KaraokeApplication : Application(), Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setMinimumLoggingLevel(if (BuildConfig.DEBUG) Log.DEBUG else Log.ERROR)
            .build()
}
```

This ensures WorkManager workers have full Hilt dependency injection (DAOs, repositories, ML interfaces) without manual `Application` context casting.
