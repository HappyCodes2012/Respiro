plugins {
    alias(libs.plugins.respiro.android.compose)
}

android {
    namespace = "com.happy.codes.respiro.core.designsystem"
}

dependencies {
    // Screens build on these types (Modifier, Color, TextStyle), so Compose is part of this module's API.
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.material3)
}
