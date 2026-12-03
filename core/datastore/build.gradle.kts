plugins {
    alias(libs.plugins.respiro.android.library)
    alias(libs.plugins.respiro.hilt)
}

android {
    namespace = "com.happy.codes.respiro.core.datastore"
}

dependencies {
    implementation(project(":core:domain"))
    implementation(libs.androidx.datastore.preferences)
}
