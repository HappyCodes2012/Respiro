plugins {
    alias(libs.plugins.respiro.jvm.library)
    `java-test-fixtures`
}

dependencies {
    // Repository contracts expose Flow; use cases are @Inject-constructed without Hilt itself.
    api(libs.kotlinx.coroutines.core)
    api(libs.javax.inject)

    testImplementation(libs.kotlinx.coroutines.test)
}
