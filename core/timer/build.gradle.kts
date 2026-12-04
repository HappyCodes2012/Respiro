plugins {
    alias(libs.plugins.respiro.android.library)
    alias(libs.plugins.respiro.hilt)
}

android {
    namespace = "com.happy.codes.respiro.core.timer"
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:common"))
    implementation(libs.androidx.core.ktx)

    testImplementation(project(":core:testing"))
}
