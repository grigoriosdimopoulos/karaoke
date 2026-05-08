plugins {
    id("karaoke.android.feature")
}

android {
    namespace = "com.karaokeflow.feature.processing"
}

dependencies {
    implementation(project(":core:data"))

    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.bundles.lifecycle)
}
