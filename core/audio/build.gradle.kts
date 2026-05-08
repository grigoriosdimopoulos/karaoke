plugins {
    id("karaoke.android.library")
    id("karaoke.hilt")
}

android {
    namespace = "com.karaokeflow.core.audio"

    packaging {
        jniLibs {
            excludes += "**/x86/**"
            excludes += "**/x86_64/**"
        }
    }
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:common"))

    implementation(libs.bundles.media3)
    implementation(libs.ffmpeg.mobile)
    implementation(libs.kotlinx.coroutines.android)
}
