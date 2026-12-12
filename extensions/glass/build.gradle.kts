extension {
    name = "extensions/glass.mpe"
}

android {
    namespace = "app.southstar21.extension.instagram"

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        buildConfigField("String", "PATCHES_VERSION", "\"0.0.0\"")
        buildConfigField("String", "CHANGELOG", "\"\"")
    }
}
