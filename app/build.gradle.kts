import java.net.URL
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.abdullah.abd"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.abdullah.abd.galaxy"
        minSdk = 26
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        targetSdk = 35
        versionCode = 3
        versionName = "1.2"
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
    outputs.upToDateWhen { false }
    doLast {
        fontDir.asFile.mkdirs()
        val fontSources = mapOf(
            "geist_abd.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/geist/Geist%5Bwght%5D.ttf",
            "nunito_variable.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/nunito/Nunito%5Bwght%5D.ttf",
            "alegreya_variable.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/alegreya/Alegreya%5Bwght%5D.ttf",
            "poppins_abd.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/poppins/Poppins-Bold.ttf",
            "montserrat_abd.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/montserrat/Montserrat%5Bwght%5D.ttf",
            "inter_abd.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/inter/Inter%5Bopsz%2Cwght%5D.ttf",
            "roboto_abd.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/roboto/Roboto%5Bwdth%2Cwght%5D.ttf",
            "outfit_abd.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/outfit/Outfit%5Bwght%5D.ttf",
            "manrope_abd.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/manrope/Manrope%5Bwght%5D.ttf",
            "plusjakartasans_abd.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/plusjakartasans/PlusJakartaSans%5Bwght%5D.ttf",
            "dmsans_abd.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/dmsans/DMSans%5Bopsz%2Cwght%5D.ttf",
            "urbanist_abd.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/urbanist/Urbanist%5Bwght%5D.ttf",
            "sora_abd.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/sora/Sora%5Bwght%5D.ttf",
            "rubik_abd.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/rubik/Rubik%5Bwght%5D.ttf",
            "exo2_abd.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/exo2/Exo2%5Bwght%5D.ttf",
            "rajdhani_abd.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/rajdhani/Rajdhani-Bold.ttf",
            "barlow_abd.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/barlow/Barlow-Bold.ttf",
            "oswald_abd.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/oswald/Oswald%5Bwght%5D.ttf",
            "lato_abd.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/lato/Lato-Bold.ttf",
            "spacegrotesk_abd.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/spacegrotesk/SpaceGrotesk%5Bwght%5D.ttf",
            "lexend_abd.ttf" to "https://raw.githubusercontent.com/google/fonts/main/ofl/lexend/Lexend%5Bwght%5D.ttf"
        )
        fun downloadWithRetry(url: String, target: File) {
            if (target.exists() && target.length() > 0L) return
            val temp = File(target.parentFile, target.name + ".part")
            var failure: Exception? = null
            repeat(5) { attempt ->
                try {
                    val connection = URL(url).openConnection()
                    connection.connectTimeout = 15000
                    connection.readTimeout = 30000
                    connection.setRequestProperty("User-Agent", "ABD-Android-Build")
                    connection.getInputStream().use { input -> temp.outputStream().use { input.copyTo(it) } }
                    check(temp.length() > 0L)
                    Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
                    return
                } catch (e: Exception) {
                    failure = e
                    temp.delete()
                    if (attempt < 4) Thread.sleep(2000L * (1L shl attempt))
                }
            }
            throw GradleException("Cannot download ${target.name}", failure)
        }
        fontSources.forEach { (fileName, sourceUrl) ->
            val licenseDir = layout.projectDirectory.dir("src/main/assets/font_licenses").asFile
            licenseDir.mkdirs()
            downloadWithRetry(sourceUrl.substringBeforeLast("/") + "/OFL.txt", File(licenseDir, fileName.removeSuffix(".ttf") + ".txt"))
            downloadWithRetry(sourceUrl, fontDir.file(fileName).asFile)
        }
    }
}

tasks.named("preBuild").configure {
    dependsOn("downloadTypographyFonts")
}

dependencies {
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.google.mlkit:text-recognition:16.0.1")
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
