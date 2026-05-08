plugins {
    id("karaoke.android.library")
    id("karaoke.hilt")
}

android {
    namespace = "com.karaokeflow.core.ml"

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

    implementation(libs.bundles.tflite)
    implementation(libs.kotlinx.coroutines.android)
}
