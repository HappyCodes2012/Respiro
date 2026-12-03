plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room)
}

// Google's public AdMob test IDs. Real IDs go in ~/.gradle/gradle.properties (never commit them):
//   RESPIRO_ADMOB_APP_ID=ca-app-pub-xxxxxxxx~yyyyyyyy
//   RESPIRO_BANNER_AD_UNIT_ID=ca-app-pub-xxxxxxxx/zzzzzzzz
val testAdmobAppId = "ca-app-pub-3940256099942544~3347511713"
val testBannerAdUnitId = "ca-app-pub-3940256099942544/9214589741"

android {
    namespace = "com.happy.codes.respiro"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.happy.codes.respiro"
        minSdk = 29
        targetSdk = 37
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
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    androidResources {
        // Builds the per-app language list (Settings > Apps > Respiro > Language) from values-* folders.
        generateLocaleConfig = true
    }
    lint {
        // Every user-visible string must exist in English and Spanish.
        error += setOf("MissingTranslation", "ExtraTranslation", "MissingQuantity")
        abortOnError = true
    }
}

room {
    // Exported schemas are checked in so every future change gets a migration test.
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(project(":domain"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.billing.ktx)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    androidTestImplementation(libs.androidx.room.testing)
    // Room's MigrationTestHelper needs serialization 1.8+, and test classpaths follow the app's.
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.play.services.ads)
    implementation(libs.ump)

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
