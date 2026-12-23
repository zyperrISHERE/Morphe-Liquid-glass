extension {
    name = "extensions/glass.mpe"
}

android {
        namespace = "io.github.zyperrishere.extension.youtube"

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        buildConfigField("String", "PATCHES_VERSION", "\"0.0.0\"")
        buildConfigField("String", "CHANGELOG", "\"\"")
    }
}
