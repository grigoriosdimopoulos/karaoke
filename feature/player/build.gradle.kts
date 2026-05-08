plugins {
    id("karaoke.android.feature")
}

android {
    namespace = "com.karaokeflow.feature.player"
}

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:audio"))

    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.bundles.lifecycle)
}
