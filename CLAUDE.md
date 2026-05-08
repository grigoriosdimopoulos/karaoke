# KaraokeFlow — Engineering Constitution

This document is the authoritative rulebook for all code written in this repository. All rules are enforced in CI via detekt, ktlint, and custom Lint checks. Rules marked **[HARD]** are non-negotiable and will block PR merges.

---

## Package Naming **[HARD]**

```
Root:           com.karaokeflow
Module groups:  com.karaokeflow.core.<module>       e.g. com.karaokeflow.core.audio
                com.karaokeflow.feature.<module>    e.g. com.karaokeflow.feature.player
App:            com.karaokeflow.app
```

Sub-packages within any module follow this structure:

| Sub-package | Contents |
|---|---|
| `.model` | Pure data/domain model classes |
| `.di` | Hilt modules and component bindings only |
| `.presentation` | ViewModels |
| `.ui` | Composables |
| `.navigation` | NavBackStackEntry, NavGraph definitions |
| `.worker` | WorkManager CoroutineWorker subclasses |
| `.mapper` | Entity ↔ domain model mappers |
| `.util` | Stateless utilities and extension functions |

Rules:
- No single-letter or abbreviated package names.
- No `impl` sub-packages — implementation classes live in the same package as their interface.
- Extension functions live in `*Extensions.kt` files within the module they extend.

---

## Module Boundary Rules **[HARD]**

```
:core:domain   → imports NOTHING (no android.*, no androidx.*, no other core modules)
:core:*        → may import :core:domain and :core:common ONLY (never :feature:*)
:feature:*     → may import :core:domain, :core:ui, :core:common (never other :feature:*)
:app           → imports everything (Hilt wiring point only — no business logic)
```

Enforced by:
1. `:core:domain` using `kotlin("jvm")` plugin — Android imports are compile errors.
2. Custom `ModuleBoundaryIssue` detekt rule blocking `:core:*` → `:feature:*` imports.
3. CI check: `./gradlew :core:domain:dependencies | grep -i android` must produce no output.

---

## Kotlin Code Conventions

### General

- **Kotlin only.** Zero Java source files. JNI bridges use KSP-generated bindings.
- **No `!!` operator anywhere.** Use `requireNotNull()`, `?: error("...")`, or `checkNotNull()`.
- **No `Any` in public API.** Use sealed types, generics, or specific types.
- All `data class` fields must be `val`. Mutable data classes are forbidden.
- Prefer `sealed class` or `sealed interface` for all result and state types.
- No magic numbers in business logic — extract to named `const val` in `AppConstants.kt`.

### Naming

| Construct | Convention | Example |
|---|---|---|
| Interface | Noun | `StemSeparator`, `AudioEngine` |
| Implementation | Name + impl/source | `TFLiteStemSeparator`, `ExoPlayerAudioEngine` |
| ViewModel | Screen name + ViewModel | `PlayerViewModel`, `LibraryViewModel` |
| Use case | Verb + noun + UseCase | `ImportSongUseCase`, `StartProcessingUseCase` |
| Worker | Stage + Worker | `DecodeWorker`, `StemSeparationWorker` |
| Enum value | UPPER_SNAKE_CASE | `PROCESSING`, `COMPLETED` |
| Constants | UPPER_SNAKE_CASE in companion object or top-level | `MAX_CHUNK_DURATION_MS` |
| Flow extension | camelCase describing the transformation | `throttleLatest`, `retryWithBackoff` |

### Documentation

- Public API functions require KDoc with `@param` for non-obvious parameters and `@throws` for checked exceptions.
- No comments explaining **what** code does — code names do that. Comments explain **why**: hidden constraints, non-obvious invariants, workarounds.
- No multi-paragraph docstrings. One-line KDoc is preferred.

---

## Threading Policy **[HARD]**

```
Dispatchers.Main          → ViewModel state reads, Compose UI, ExoPlayer lifecycle ops
Dispatchers.IO            → Room queries, file I/O, WorkManager non-ML steps
Dispatchers.Default       → CPU-bound computation, JSON parsing, DTW alignment
@Named("MlInference")     → TFLite inference ONLY
```

### `@Named("MlInference")` Dispatcher

Defined in `MlModule.kt`:

```kotlin
@Named("MlInference")
@Provides
@Singleton
fun providesMlDispatcher(): CoroutineDispatcher =
    newSingleThreadContext("ml-inference").asCoroutineDispatcher()
```

This ensures:
1. TFLite interpreters (not thread-safe) never run concurrently.
2. ML inference is identifiable in profiler traces.
3. Tests can replace with `UnconfinedTestDispatcher`.

### Rules

- No `withContext(Dispatchers.Main)` inside Repository or UseCase — these must be dispatcher-agnostic.
- No `withContext(Dispatchers.IO)` inside ViewModel — delegate to Repository.
- No `Thread.sleep()` anywhere — use `delay()` inside coroutines.
- No blocking calls (`readBytes()`, `readText()` on large files) on Main.
- Audio streaming over 10MB uses `SequenceInputStream`, never `File.readBytes()`.
- **All dispatchers are injected via constructor DI** — no hardcoded `Dispatchers.IO` reference outside DI modules.

---

## State Management (UDF) **[HARD]**

### ViewModel Contract

```kotlin
// Correct pattern for every ViewModel:
@HiltViewModel
class ExampleViewModel @Inject constructor(
    private val useCase: ExampleUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow<ExampleUiState>(ExampleUiState.Loading)
    val uiState: StateFlow<ExampleUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ExampleUiEvent>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<ExampleUiEvent> = _events.asSharedFlow()
}
```

### Rules

- `StateFlow` for persistent UI state. `SharingStarted.WhileSubscribed(5_000)` when converting from cold Flow.
- `SharedFlow` for one-shot events (navigation, snackbar, toast) — never `StateFlow` for transient events.
- `MutableStateFlow` and `MutableSharedFlow` are always `private`.
- No `LiveData` anywhere in the codebase.
- No business logic in Composables — extract to ViewModel or UseCase.
- Collect flows in Composables using `collectAsStateWithLifecycle()` (not `collectAsState()`).
- Never collect flows inside `LaunchedEffect` without `repeatOnLifecycle(STARTED)` lifecycle scope.

### UI State Shape

```kotlin
sealed interface ExampleUiState {
    object Loading : ExampleUiState
    data class Success(val data: ExampleData) : ExampleUiState
    data class Error(val message: String, val retryable: Boolean) : ExampleUiState
}
```

Prefer `sealed interface` over `sealed class` for UI state — it allows multi-interface implementation when needed.

---

## Memory Handling Rules **[HARD]**

- **TFLite `Interpreter`** must be wrapped in a `Closeable`-implementing class. `close()` must release the interpreter. `ViewModel.onCleared()` must call `close()`.
- **ByteBuffers for TFLite** are allocated once per session and reused (pooled in `MlModule` DI). Never allocate inside an inference loop.
- **Audio PCM > 10MB** must be streamed — no `File.readBytes()` on large audio.
- **`MappedByteBuffer`** for TFLite model file loading from assets (never copy into heap).
- **WorkManager workers** must hold zero strong references beyond `applicationContext` — no Activity, no ViewModel, no UI object.
- **Bitmaps for waveform thumbnails** must be recycled in `onDetachedFromWindow` or `DisposableEffect`.
- Explicitly call `System.gc()` after releasing a large TFLite model (hint only, not a guarantee — log a warning if not done).

---

## Audio Synchronization Constraints **[HARD]**

- **Position polling**: use `ExoPlayer.currentPosition` queried via `Handler.postDelayed(50ms)` on the player's `HandlerThread`. Never use `delay()` in a coroutine for timing-critical position updates — coroutine delays are imprecise under CPU load.
- **`LYRIC_LEAD_MS = 0L`**: defined in `AppConstants`. Lyrics display at the exact word start timestamp. This constant is the single control point if timing needs adjustment post-launch.
- **Seek invalidation**: `seekTo()` must synchronously emit the new position to `positionMs` StateFlow. The player UI must recompute the active lyric line from the new position immediately — no stale highlight after seek.
- **Minimum lyric segment duration**: 200ms. Shorter segments are merged by `LyricAligner` during alignment. Segments shorter than 200ms cause highlight flicker and are forbidden.
- **Word-level highlighting**: implemented via `AnnotatedString`. Recomposition is scoped to the active line composable only — full-list recompose on every position tick (50Hz) is a performance bug.

---

## AI Inference Constraints **[HARD]**

- **Max single inference input**: 30 seconds of audio per chunk. Longer audio is chunked automatically by the `StemSeparator` implementation.
- **GPU delegate initialization**: wrapped in `try { GpuDelegate() } catch (e: Exception) { null }`. CPU fallback must be automatic and silent (logged to Timber, not thrown to the user).
- **No two TFLite models simultaneously on Main thread.** Model loading happens on `@Named("MlInference")` dispatcher.
- **Model asset validation**: SHA-256 of every `.tflite` file verified by `TFLiteModelValidator` at first use. Mismatch throws `ModelValidationException` which surfaces as a `ProcessingJobStatus.FAILED` with `ErrorCode.MODEL_CORRUPT`.
- **Model files location**: `assets/models/` only. No dynamic download paths until the `:core:network` model-download feature is implemented in Phase 5.
- **Model version stamping**: every `AudioStemEntity` and `LyricEntity` row records `modelVersion`. Re-processing on model upgrade is opt-in via `SettingsViewModel`, never automatic.
- **`StemSeparator`, `Transcriber`, `LyricAligner`** interfaces must never be imported directly in `:feature:*` modules — access only through use cases in `:core:domain`.

---

## WorkManager Rules

- All workers are `@HiltWorker`-annotated `CoroutineWorker` subclasses.
- Workers longer than 10 minutes must provide `ForegroundInfo` (including `ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_PROCESSING` on API 34+).
- All workers are **idempotent** — they check `CachedOutputEntity` for existing valid output before recomputing.
- `ExistingWorkPolicy.KEEP` on all processing chains — never `REPLACE`.
- `BackoffPolicy.EXPONENTIAL` with 30-second initial delay on `StemSeparationWorker` and `TranscriptionWorker`.
- `Result.failure()` (not `Result.retry()`) on `OutOfMemoryError` — retrying an OOM scenario will OOM again.
- Workers must update `ProcessingJobEntity.progressPercent` in Room every 5 seconds during long inference.

---

## PR Review Checklist

Before merging any PR, verify:

**Architecture**
- [ ] No `android.*` or `androidx.*` imports in `:core:domain`
- [ ] No `:feature:*` dependency in any `:core:*` module
- [ ] No business logic in Composables
- [ ] No new `LiveData` usage

**State**
- [ ] No `MutableStateFlow` or `MutableSharedFlow` exposed as public API
- [ ] One-shot events use `SharedFlow` (replay=0), not `StateFlow`
- [ ] Flows collected with `collectAsStateWithLifecycle()` in Compose

**Threading**
- [ ] All dispatchers injected via constructor, not hardcoded
- [ ] No blocking calls on Main thread
- [ ] TFLite inference dispatched on `@Named("MlInference")` only
- [ ] No `Thread.sleep()` anywhere

**Memory**
- [ ] TFLite `Interpreter` released in `close()` / `onCleared()`
- [ ] Large audio files streamed, not loaded into heap
- [ ] No strong reference to Activity/Fragment/ViewModel inside a Worker

**Database**
- [ ] Room schema version bumped if any entity changed
- [ ] Migration added and tested for any schema change
- [ ] `exportSchema = true` schema file updated and committed

**Workers**
- [ ] Long-running workers provide `ForegroundInfo`
- [ ] Workers are idempotent (check `CachedOutputEntity` before recompute)
- [ ] `Result.failure()` on OOM, not `Result.retry()`

**Code Quality**
- [ ] No `!!` operator in new code
- [ ] Public API has KDoc
- [ ] New use cases have unit tests with `UnconfinedTestDispatcher`
- [ ] New Room DAOs have integration tests in `androidTest`
