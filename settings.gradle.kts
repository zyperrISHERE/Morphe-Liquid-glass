rootProject.name = "liquid-glass-patches"

pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
    }
}

plugins {
    id("software.morphe.patches") version "2.3.1"
}

configure<app.morphe.patches.gradle.SettingsExtension> {
    extensions {
        // Must be an absolute path, otherwise extensions in subfolders cannot find the file.
        proguardFiles(rootProject.projectDir.resolve("extensions/proguard-rules.pro").toString())
    }
}
