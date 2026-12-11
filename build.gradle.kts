// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    // Puts Kotlin Gradle Plugin 2.4.0 on the build classpath so AGP's built-in Kotlin
    // compiles with 2.4 (needed by firebase-auth 25.x). Do not apply it in app/.
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.google.services) apply false
}
