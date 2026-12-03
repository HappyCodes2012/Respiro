plugins {
    alias(libs.plugins.respiro.android.compose)
}

android {
    namespace = "com.happy.codes.respiro.core.ui"
}

dependencies {
    api(project(":core:domain"))
    api(project(":core:designsystem"))
}
