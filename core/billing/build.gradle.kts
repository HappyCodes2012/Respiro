plugins {
    alias(libs.plugins.respiro.android.library)
    alias(libs.plugins.respiro.hilt)
}

android {
    namespace = "com.happy.codes.respiro.core.billing"
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:common"))
    implementation(libs.billing.ktx)
}
