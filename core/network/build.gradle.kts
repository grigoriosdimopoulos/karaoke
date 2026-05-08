plugins {
    id("karaoke.android.library")
    id("karaoke.hilt")
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.karaokeflow.core.network"
}

dependencies {
    implementation(project(":core:common"))

    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
}
