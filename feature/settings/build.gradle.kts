plugins {
    alias(libs.plugins.respiro.android.feature)
}

android {
    namespace = "com.happy.codes.respiro.feature.settings"
}

dependencies {
    // In-app language picker (AppCompatDelegate.setApplicationLocales).
    implementation(libs.androidx.appcompat)
}
