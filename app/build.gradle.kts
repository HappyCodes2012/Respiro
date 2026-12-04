plugins {
    alias(libs.plugins.respiro.android.application)
    alias(libs.plugins.respiro.hilt)
    // Navigation 3 saves the back stack through kotlinx-serialization.
    alias(libs.plugins.kotlin.serialization)
}

// Google's public AdMob test IDs. Real IDs go in ~/.gradle/gradle.properties (never commit them):
//   RESPIRO_ADMOB_APP_ID=ca-app-pub-xxxxxxxx~yyyyyyyy
//   RESPIRO_BANNER_AD_UNIT_ID=ca-app-pub-xxxxxxxx/zzzzzzzz
val testAdmobAppId = "ca-app-pub-3940256099942544~3347511713"
val testBannerAdUnitId = "ca-app-pub-3940256099942544/9214589741"

android {
    namespace = "com.happy.codes.respiro"
    defaultConfig {
        applicationId = "com.happy.codes.respiro"
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            manifestPlaceholders["admobAppId"] = testAdmobAppId
            buildConfigField("String", "BANNER_AD_UNIT_ID", "\"$testBannerAdUnitId\"")
        }
        release {
            optimization {
                enable = false
            }
            manifestPlaceholders["admobAppId"] =
                providers.gradleProperty("RESPIRO_ADMOB_APP_ID").getOrElse(testAdmobAppId)
            val bannerId = providers.gradleProperty("RESPIRO_BANNER_AD_UNIT_ID").getOrElse(testBannerAdUnitId)
            buildConfigField("String", "BANNER_AD_UNIT_ID", "\"$bannerId\"")
        }
    }
    buildFeatures {
        buildConfig = true
    }
    androidResources {
        // Builds the per-app language list (Settings > Apps > Respiro > Language) from values-* folders.
        generateLocaleConfig = true
    }
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:common"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:ui"))
    implementation(project(":core:datastore"))
    implementation(project(":core:database"))
    implementation(project(":core:billing"))
    implementation(project(":core:ads"))
    implementation(project(":core:timer"))
    implementation(project(":feature:timer"))
    implementation(project(":feature:plates"))
    implementation(project(":feature:onerm"))
    implementation(project(":feature:log"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:paywall"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.kotlinx.serialization.core)

    testImplementation(project(":core:testing"))
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
