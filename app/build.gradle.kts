import java.net.URL

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.abdullah.abd"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.abdullah.abd"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

// Download the open-source Google Fonts used by the font selector.
tasks.register("downloadTypographyFonts") {
    val fontDir = layout.projectDirectory.dir("src/main/res/font")
    val nunitoFile = fontDir.file("nunito_variable.ttf")
    val alegreyaFile = fontDir.file("alegreya_variable.ttf")
    outputs.files(nunitoFile, alegreyaFile)
    doLast {
        fontDir.asFile.mkdirs()
        val fontSources = mapOf(
            "nunito_variable.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/nunito/Nunito%5Bwght%5D.ttf",
            "alegreya_variable.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/alegreya/Alegreya%5Bwght%5D.ttf"
        )
        fontSources.forEach { (fileName, sourceUrl) ->
            val target = fontDir.file(fileName).asFile
            if (!target.exists() || target.length() == 0L) {
                URL(sourceUrl).openStream().use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
            }
        }
    }
}

tasks.named("preBuild").configure {
    dependsOn("downloadTypographyFonts")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("com.google.mlkit:text-recognition:16.0.1")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
