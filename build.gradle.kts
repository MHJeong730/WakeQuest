// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.google.services) apply false

    id("com.google.devtools.ksp") version "2.3.13" apply false

    val room_version = "3.0.3"
    id("androidx.room3") version "$room_version" apply false
}