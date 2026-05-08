plugins {
    id("karaoke.android.library")
}

android {
    namespace = "com.karaokeflow.core.common"
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.datetime)
    implementation(libs.timber)
}
