plugins {
    alias(libs.plugins.respiro.android.library)
}

android {
    namespace = "com.happy.codes.respiro.core.testing"
}

dependencies {
    // Everything a ViewModel test needs: domain fakes, a Main dispatcher rule, Android-side fakes.
    api(testFixtures(project(":core:domain")))
    api(project(":core:common"))
    api(libs.junit)
    api(libs.kotlinx.coroutines.test)
    api(libs.turbine)
}
