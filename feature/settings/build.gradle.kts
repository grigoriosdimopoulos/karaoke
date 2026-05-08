plugins {
    id("karaoke.android.feature")
}

android {
    namespace = "com.karaokeflow.feature.settings"
}

dependencies {
    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.bundles.lifecycle)
}
