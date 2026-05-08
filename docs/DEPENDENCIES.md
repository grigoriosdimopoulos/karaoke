# KaraokeFlow — Dependency Management

## Version Catalog

All dependency versions are declared exclusively in `gradle/libs.versions.toml`. No hardcoded version strings are permitted in any `build.gradle.kts` file. Violations are caught by a custom detekt rule.

---

## Canonical Versions

| Category | Library | Version | Notes |
|---|---|---|---|
| **Platform** | Kotlin | 2.1.0 | |
| | AGP | 8.7.0 | |
| | KSP | 2.1.0-1.0.29 | Must match Kotlin version exactly |
| | Gradle Wrapper | 8.11.1 | |
| **AndroidX Core** | core-ktx | 1.15.0 | |
| | lifecycle | 2.8.7 | ViewModel + runtime |
| | activity-compose | 1.10.1 | |
| **Compose** | compose-bom | 2024.12.01 | All compose libraries resolved via BOM |
| **Architecture** | Room | 2.6.1 | KSP annotation processing (not kapt) |
| | Hilt | 2.51.1 | |
| | hilt-navigation-compose | 1.2.0 | Also covers hilt-work |
| | WorkManager | 2.9.1 | |
| | navigation-compose | 2.8.5 | |
| **Media** | Media3 / ExoPlayer | 1.3.1 | exoplayer, session, ui, common, datasource |
| **AI / ML** | TensorFlow Lite | 2.14.0 | Core + GPU + GPU API |
| | tflite-support | 0.4.4 | |
| | tflite-task-audio | 0.4.4 | |
| **FFmpeg** | ffmpeg-kit-audio | 6.0-2 | Audio-only variant (~15MB .so) |
| **Networking** | Retrofit | 2.11.0 | Future: model weight download |
| | OkHttp | 4.12.0 | |
| | kotlinx-serialization-json | 1.7.3 | |
| **Kotlin** | kotlinx-coroutines | 1.9.0 | core + android + test |
| | kotlinx-datetime | 0.6.1 | |
| **Logging** | Timber | 5.0.1 | |
| **Testing** | JUnit 4 | 4.13.2 | |
| | MockK | 1.13.13 | |
| | Turbine | 1.2.0 | Flow testing |
| | Truth | 1.4.4 | |
| | Robolectric | 4.14.1 | |
| | Espresso | 3.6.1 | |
| | UIAutomator | 2.3.0 | |
| **Code Quality** | Detekt | 1.23.7 | |
| | KtLint | 12.1.2 | |

---

## Convention Plugin Strategy

Convention plugins live in `build-logic/` (included via `includeBuild("build-logic")` in `settings.gradle.kts`). This eliminates copy-paste Gradle configuration across 14 modules.

| Plugin ID | Applied To | Applies |
|---|---|---|
| `karaoke.android.application` | `:app` | AGP Application, Kotlin Android, Compose compiler |
| `karaoke.android.library` | All `:core:*` except `:core:domain` | AGP Library, Kotlin Android |
| `karaoke.android.feature` | All `:feature:*` | AGP Library, Kotlin Android, Compose, Hilt, KSP |
| `karaoke.kotlin.jvm` | `:core:domain` only | Kotlin JVM (no Android SDK) |
| `karaoke.hilt` | Any module needing Hilt DI | Hilt + KSP, adds hilt-android + hilt-compiler |

### Why `kotlin("jvm")` for `:core:domain`

Applying only the JVM Kotlin plugin to `:core:domain` means `android.*` and `androidx.*` are not on the compile classpath. Any accidental Android import produces a compile error — not just a lint warning — making the domain layer's purity machine-enforced.

---

## ABI Strategy

### Production APK Splits

```kotlin
// Applied in AndroidApplicationConventionPlugin
splits {
    abi {
        isEnable = true
        reset()
        include("arm64-v8a", "armeabi-v7a")
        isUniversalApk = false
    }
}
```

| ABI | versionCode offset | Target devices |
|---|---|---|
| `arm64-v8a` | base + 2 | ~95% of Android 10+ devices (primary) |
| `armeabi-v7a` | base + 1 | Android Go, older devices (fallback) |
| `x86` / `x86_64` | not included | Emulator-only; use universal debug APK locally |

### Debug / Emulator Builds

Debug builds use `isUniversalApk = true` via a `debug` buildType override in `:app/build.gradle.kts` so emulators work without manually selecting an ABI APK.

---

## Native Library Handling

### ffmpeg-kit-audio

- AAR packages `.so` files for `arm64-v8a` and `armeabi-v7a` only in the audio variant.
- Exclude conflicting `x86` folders via packaging options:

```kotlin
android {
    packaging {
        jniLibs {
            excludes += "**/x86/**"
            excludes += "**/x86_64/**"
        }
    }
}
```

- FFmpeg is invoked only through the `AudioDecoder` interface. No call site imports `com.arthenica.*` directly outside `:core:audio`.

### TFLite GPU Delegate

- `tensorflow-lite-gpu` AAR bundles `libtensorflowlite_gpu_delegate.so` — no manual extraction required.
- GPU delegate initialization wrapped in try/catch; fallback to standard `Interpreter` on `Exception`.
- Only one `Interpreter` active at a time (enforced by `newSingleThreadContext("ml-inference")`).

### MappedByteBuffer for Model Weights

TFLite model files (stored in `assets/models/`) are loaded via `MappedByteBuffer` using `AssetFileDescriptor.createInputStream()` chained through a `FileChannel`. This avoids copying model bytes into heap memory:

```kotlin
private fun loadModelBuffer(assetPath: String): MappedByteBuffer {
    val afd = context.assets.openFd(assetPath)
    val channel = FileInputStream(afd.fileDescriptor).channel
    return channel.map(FileChannel.MapMode.READ_ONLY, afd.startOffset, afd.declaredLength)
}
```

---

## ProGuard Rules

### TFLite (`app/proguard-rules.pro`)

```proguard
-keep class org.tensorflow.lite.** { *; }
-keep class org.tensorflow.lite.gpu.** { *; }
-keepclassmembers class org.tensorflow.lite.** { *; }
-dontwarn org.tensorflow.**
```

### FFmpeg Kit

```proguard
-keep class com.arthenica.ffmpegkit.** { *; }
-keep class com.arthenica.smartexception.** { *; }
-dontwarn com.arthenica.**
```

### Hilt

```proguard
-keep class dagger.hilt.** { *; }
-keep @dagger.hilt.android.HiltAndroidApp class * { *; }
-keep @dagger.hilt.android.AndroidEntryPoint class * { *; }
```

### Room

```proguard
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-dontwarn androidx.room.**
```

### WorkManager

```proguard
-keep class * extends androidx.work.Worker { *; }
-keep class * extends androidx.work.CoroutineWorker { *; }
-keep class * extends androidx.work.ListenableWorker { *; }
-keepclassmembers class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
```

---

## Dependency Conflict Resolution

Declared in root `build.gradle.kts` `subprojects` block:

```kotlin
subprojects {
    configurations.all {
        resolutionStrategy {
            force(libs.kotlin.stdlib)           // "org.jetbrains.kotlin:kotlin-stdlib:2.1.0"
            force(libs.kotlinx.coroutines.core) // "org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0"
        }
    }
}
```

Common conflict sources:
- Transitive `kotlin-stdlib-jdk7`/`jdk8` pulled in by older libraries — resolved to stdlib 2.1.0.
- `kotlinx-coroutines` brought in by both Hilt and Room at potentially different patch versions.

---

## Dependency Graph Per Module

```
:core:domain
  - kotlinx-coroutines-core (interfaces use Flow/StateFlow)

:core:common
  - kotlinx-coroutines-core
  - kotlinx-datetime
  - timber

:core:database
  - :core:domain
  - :core:common
  - room-runtime, room-ktx (implementation)
  - room-compiler (ksp)
  - hilt-android, hilt-compiler

:core:ml
  - :core:domain
  - :core:common
  - tflite bundle (implementation)
  - kotlinx-coroutines-core

:core:audio
  - :core:domain
  - :core:common
  - media3 bundle (implementation)
  - ffmpeg-mobile (implementation)
  - kotlinx-coroutines-android

:core:network
  - :core:common
  - retrofit, okhttp, okhttp-logging (implementation)
  - kotlinx-serialization-json

:core:data
  - :core:domain, :core:database, :core:ml, :core:audio, :core:common
  - hilt-work, hilt-work-compiler
  - workmanager
  - kotlinx-serialization-json (for JSON checkpointing)

:core:ui
  - :core:common
  - compose BOM + material3
  - hilt-navigation-compose

:feature:library / :feature:processing / :feature:player / :feature:settings
  - :core:domain, :core:ui, :core:common (via AndroidFeatureConventionPlugin)
  - navigation-compose
  - hilt-navigation-compose
  - lifecycle bundle
  - compose BOM

:app
  - all modules above
  - hilt-android, hilt-compiler
  - navigation-compose
  - androidx-activity-compose
```

---

## Benchmarking Tools

For Phase 5 performance validation:

```toml
# Add to libs.versions.toml
benchmark = "1.3.3"
profileinstaller = "1.4.1"

[libraries]
androidx-benchmark-macro = { group = "androidx.benchmark", name = "benchmark-macro-junit4", version.ref = "benchmark" }
androidx-profileinstaller = { group = "androidx.profileinstaller", name = "profileinstaller", version.ref = "profileinstaller" }
```

Macrobenchmark module (`:benchmark`) measures:
- App startup time (cold/warm/hot).
- Player screen frame timing under lyric scroll.
- Processing pipeline wall-clock time per stage.
