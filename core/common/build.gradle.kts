plugins {
    alias(libs.plugins.respiro.android.library)
    alias(libs.plugins.respiro.hilt)
}

android {
    namespace = "com.happy.codes.respiro.core.common"
}

dependencies {
    // DI qualifiers, app-wide coroutine scope/dispatchers/clock, and Activity-bound platform contracts.
    api(libs.kotlinx.coroutines.core)
}
