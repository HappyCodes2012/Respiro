package com.happy.codes.respiro.buildlogic

import com.android.build.api.dsl.CommonExtension
import org.gradle.api.JavaVersion

object RespiroSdk {
    const val COMPILE = 37
    const val MIN = 29
    const val TARGET = 37
}

/** Shared by the app and every Android library, so all modules build and lint the same way. */
internal fun CommonExtension.configureAndroidCommon() {
    compileSdk = RespiroSdk.COMPILE
    defaultConfig.minSdk = RespiroSdk.MIN
    compileOptions.sourceCompatibility = JavaVersion.VERSION_11
    compileOptions.targetCompatibility = JavaVersion.VERSION_11
    lint.apply {
        // Every user-visible string must exist in English and Spanish, in whichever module owns it.
        error += setOf("MissingTranslation", "ExtraTranslation", "MissingQuantity")
        abortOnError = true
    }
}
