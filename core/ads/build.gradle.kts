plugins {
    alias(libs.plugins.respiro.android.compose)
    alias(libs.plugins.respiro.hilt)
}

android {
    namespace = "com.happy.codes.respiro.core.ads"
}

dependencies {
    implementation(project(":core:common"))
    implementation(libs.play.services.ads)
    implementation(libs.ump)
}
