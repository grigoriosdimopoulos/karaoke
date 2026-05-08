# KaraokeFlow — Project Plan

## Overview

KaraokeFlow converts any uploaded song into a karaoke experience via on-device AI: vocal separation, Whisper transcription, word-level LRC generation, and synchronized playback. The product operates fully offline and targets Google Play publication.

---

## Architecture Decisions (Locked)

| Decision | Choice | Rationale |
|---|---|---|
| Stem separation | 2-stem (vocal + instrumental) | Smaller model (≤ 50MB INT8), faster inference, full karaoke coverage. 4-stem reserved via `StemType` enum. |
| Transcription mode | Batch accuracy | Full segment output after complete inference. Better DTW alignment, simpler worker design. |
| HW baseline | GPU delegate primary | Covers ~80% of Android 10+ devices. CPU fallback auto-engaged on init failure. NNAPI post-MVP. |

---

## MVP Definition

Phases 1–4 constitute the MVP. A user can:
1. Import a song from device storage.
2. Process it fully on-device (vocal separation + transcription + alignment).
3. Sing karaoke with word-level lyric highlighting and stem mix control.

---

## Phase Roadmap

### Phase 1 — Foundation Setup (Weeks 1–3)

**Goal:** All 14 modules build cleanly. Hilt wiring complete. Room schema v1 established. All domain interfaces defined.

**Milestones:**

| # | Milestone | Owner Module |
|---|---|---|
| 1.1 | Version catalog and multi-module Gradle compiles | root |
| 1.2 | build-logic convention plugins (Application, Library, Feature, KotlinJvm, Hilt) | build-logic |
| 1.3 | Room database v1 with all 5 entities and DAOs | :core:database |
| 1.4 | All domain interfaces, models, use case contracts | :core:domain |
| 1.5 | All ML interfaces (StemSeparator, Transcriber, LyricAligner) | :core:ml |
| 1.6 | AudioEngine interface | :core:audio |
| 1.7 | Hilt component hierarchy wired in :app | :app |
| 1.8 | CI pipeline (GitHub Actions: build + lint + unit tests on PR) | .github/ |

**Risks:**

- **KSP/Kotlin/Hilt version triangle** → Pin KSP to exact companion for Kotlin 2.1.0 (`2.1.0-1.0.29`). Never mix kapt and KSP in the same module.
- **Gradle configuration cache conflicts** → Test with `--configuration-cache` from day 1 to catch incompatibilities early.

**Debt Prevention:**
- Module boundary Lint rule enabled from day 1: no `:core:*` may depend on `:feature:*`.
- `:core:domain` uses `kotlin("jvm")` plugin — any accidental `import android.*` is a compile error, not a lint warning.

---

### Phase 2 — Audio Engine (Weeks 4–6)

**Goal:** A song file can be decoded to PCM and played back via Media3 with dual-stem mixing.

**Milestones:**

| # | Milestone | Owner Module |
|---|---|---|
| 2.1 | FFmpeg decode pipeline: any audio format → 44.1kHz stereo WAV + 16kHz mono WAV | :core:audio |
| 2.2 | PCM streaming abstraction (SequenceInputStream-based, no full-file RAM load) | :core:audio |
| 2.3 | Media3/ExoPlayer dual-track session with independent vocal/instrumental volume | :core:audio |
| 2.4 | Pitch shift (−12 to +12 semitones) and tempo factor (0.5×–2.0×) | :core:audio |
| 2.5 | `DecodeWorker` (WorkManager CoroutineWorker) with foreground notification | :core:data |
| 2.6 | `LyricPositionTracker` — 50ms HandlerThread polling of `ExoPlayer.currentPosition` | :core:audio |
| 2.7 | `AudioDecoder` interface — FFmpeg implementation behind abstraction | :core:audio |

**Risks:**

- **FFmpeg ARM64 ABI compatibility** → Use `ffmpeg-kit-audio` (audio codecs only, ~15MB .so). Enable ABI splits (arm64-v8a + armeabi-v7a). Exclude x86/x86_64 from production APK.
- **Lyric sync drift under CPU load** → Position polling uses `Handler.postDelayed` on a dedicated HandlerThread, never `delay()` in coroutines. Test at 50% CPU throttle.

**Debt Prevention:**
- All FFmpeg calls behind `AudioDecoder` interface. Future swap to Oboe native requires only new implementation, not call-site changes.
- WAV output paths checkpointed in `CachedOutputEntity` (SHA-256). Re-decode skipped if valid cached output exists.

---

### Phase 3 — AI Integration (Weeks 7–11)

**Goal:** Full processing pipeline from decoded audio to LRC file, driven by a resumable WorkManager chain.

**Milestones:**

| # | Milestone | Owner Module |
|---|---|---|
| 3.1 | TFLite GPU delegate initialization with CPU fallback | :core:ml |
| 3.2 | `TFLiteModelValidator` — SHA-256 asset validation at first use | :core:ml |
| 3.3 | `TFLiteStemSeparator` — 2-stem Demucs INT8 model, chunked inference (max 30s/chunk) | :core:ml |
| 3.4 | `WhisperTFLiteTranscriber` — batch mode, mel-spectrogram preprocessing | :core:ml |
| 3.5 | `DtwLyricAligner` — DTW alignment + LRC serialization | :core:ml |
| 3.6 | `StemSeparationWorker` with foreground service (API 34 `dataProcessing` type) | :core:data |
| 3.7 | `TranscriptionWorker` with thermal throttle monitoring | :core:data |
| 3.8 | `AlignmentWorker` + `LrcGenerationWorker` | :core:data |
| 3.9 | End-to-end processing chain integration test | :core:data |

**Risks:**

- **TFLite OOM on 2–3GB RAM devices** → INT8 quantization mandatory. Demucs ≤ 50MB, Whisper-tiny ≤ 40MB. Single `Interpreter` per model type (no concurrent loading). Release interpreter between stages if RAM pressure detected.
- **Thermal throttling on mid-range devices** → Chunk inference loop checks `PowerManager.ThermalStatus` between chunks. `SEVERE` → 30s pause. `CRITICAL` → `Result.retry()` (5-minute backoff).
- **WorkManager chain state lost on process death** → Each worker is idempotent: checks `CachedOutputEntity` SHA-256 before recomputing. `ExistingWorkPolicy.KEEP` prevents duplicate chains.

**Debt Prevention:**
- `StemSeparator`, `Transcriber`, `LyricAligner` are interfaces in `:core:ml`. No ViewModel or worker holds a concrete type reference.
- Model version string stamped in every `AudioStemEntity` and `LyricEntity` row. Re-processing on model upgrade is opt-in.

---

### Phase 4 — Playback + Sync (Weeks 12–14)

**Goal:** The `:feature:player` screen delivers a complete karaoke experience with real-time lyric highlighting, seek-to-line, and stem mix control.

**Milestones:**

| # | Milestone | Owner Module |
|---|---|---|
| 4.1 | `PlayerViewModel` — exposes `StateFlow<PlayerUiState>` wired to `AudioEngine` | :feature:player |
| 4.2 | `LyricScrollView` — LazyColumn with auto-scroll to current line | :feature:player |
| 4.3 | Word-level highlight via `AnnotatedString` driven by `positionMs` StateFlow | :feature:player |
| 4.4 | Seek-to-lyric-line touch gesture | :feature:player |
| 4.5 | `StemMixSlider` — real-time vocal/instrumental balance via `AudioEngine.setStemMix()` | :core:ui |
| 4.6 | Pitch shift and tempo controls | :feature:player |
| 4.7 | LRC line editor (user-correctable lyrics, persisted to `LyricEntity.isEdited`) | :feature:player |
| 4.8 | MediaSession integration (lock-screen controls) | :core:audio |

**Risks:**

- **Lyric highlight jank on low-end devices** → `AnnotatedString` recomposition scoped to the current-line composable only. Position state collected with `collectAsStateWithLifecycle`. No full-list recompose on every position tick.
- **Seek causing stale highlight** → `seekTo()` emits immediately to `positionMs` StateFlow; `LyricScrollView` re-derives active line from new position synchronously.

**Debt Prevention:**
- `LyricSync` logic tested via `TimeSource` injection — deterministic unit tests with no real playback.
- `LYRIC_LEAD_MS = 0L` constant defined in `AppConstants`. Karaoke convention: display at exact word start timestamp, never ahead.

---

### Phase 5 — Production Polish (Weeks 15–18)

**Goal:** Release-ready on Google Play. Battery-aware, accessible, crashproof, and fully profiled.

**Milestones:**

| # | Milestone |
|---|---|
| 5.1 | ProGuard rules for TFLite, FFmpeg, Hilt |
| 5.2 | ABI splits: arm64-v8a (versionCode+2), armeabi-v7a (versionCode+1) |
| 5.3 | Adaptive launcher icon + splash screen |
| 5.4 | Firebase Crashlytics integration |
| 5.5 | Android 15 compatibility (predictive back, edge-to-edge) |
| 5.6 | Accessibility: TalkBack content descriptions, minimum touch target 48dp |
| 5.7 | Dark/light Material 3 theming validated with dynamic color |
| 5.8 | Benchmark: Macrobenchmark for player screen frame timing, startup |
| 5.9 | Battery/thermal optimization: `requiresBatteryNotLow()`, charging-aware re-queue |
| 5.10 | Play Store listing, privacy policy, data safety declaration |

---

## Post-MVP Roadmap

| Feature | Dependency |
|---|---|
| 4-stem separation (drums, bass) | StemType enum pre-wired; new TFLite model + updated StemSeparator impl |
| Cloud model updates | `:core:network` Retrofit skeleton already present |
| Collaborative lyric corrections | Backend API + conflict resolution in `UpdateLyricUseCase` |
| NNAPI delegate support | `@Named("NnApiDelegate")` DI stub already present in MlModule |
| BLE microphone input | New `:feature:microphone` module, Oboe integration in `:core:audio` |
| CDG export | New use case in `:core:domain`, CDG serializer in `:core:data` |
| MIDI backing tracks | Separate audio track in AudioEngine, MIDI playback via Android's `MidiManager` |

---

## Technical Debt Prevention Strategy

1. **Module boundary Lint rules** — custom `IssueRegistry` rejecting `:core:*→:feature:*` dependencies. Enforced in CI.
2. **No `!!` operator policy** — `detekt` rule `UnsafeCallOnNullableType` set to ERROR.
3. **Interface-first ML layer** — all TFLite implementations are swappable without touching callers.
4. **Schema export** — Room `exportSchema = true` with schema files checked into version control. Migration added before any entity change is merged.
5. **Version catalog as sole source** — no hardcoded dependency versions in any `build.gradle.kts`. Enforced by `detekt` custom rule.
6. **Idempotent workers** — all WorkManager workers checksum their output; re-runs are safe and cheap.
7. **Dispatchers injected via DI** — never call `Dispatchers.IO` directly in a class; inject `CoroutineDispatcher` so tests can substitute `UnconfinedTestDispatcher`.

---

## Risk Register

| Risk | Probability | Impact | Mitigation |
|---|---|---|---|
| KSP version conflict with Kotlin 2.1.0 | Medium | Build failure | Pin KSP to `2.1.0-1.0.29` immediately |
| TFLite GPU delegate crash on specific GPUs | Medium | Crash for subset of users | Try/catch on delegate init; CPU fallback logged to Crashlytics |
| OOM during Demucs inference on 2GB devices | High | Silent crash / ANR | INT8 quant; chunk size ≤ 30s; MappedByteBuffer for model weights |
| Thermal throttle causing 60+ min processing | Medium | Poor UX | Thermal-aware chunk delay; UI shows "device cooling" state |
| WorkManager DB cleared by system | Low | Processing restart from scratch | Idempotent workers skip completed stages via CachedOutputEntity |
| Android 14 FGS type restriction | High | App crash on launch if missing | `FOREGROUND_SERVICE_DATA_PROCESSING` permission + manifest merge |
| Lyric sync drift > 300ms on low-end | Medium | Core UX failure | HandlerThread position polling; tested at 50% CPU throttle |
