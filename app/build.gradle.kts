import java.net.URL
import java.io.File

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
    outputs.upToDateWhen { false }
    doLast {
        fontDir.asFile.mkdirs()
        val fontSources = mapOf(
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
        fontSources.forEach { (fileName, sourceUrl) ->
            val licenseDir = layout.projectDirectory.dir("src/main/assets/font_licenses").asFile
            licenseDir.mkdirs()
            val license = File(licenseDir, fileName.removeSuffix(".ttf") + ".txt")
            if (!license.exists() || license.length() == 0L) {
                URL(sourceUrl.substringBeforeLast("/") + "/OFL.txt").openStream().use { input -> license.outputStream().use { input.copyTo(it) } }
            }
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
    debugImplementation("androidx.compose.ui:ui-tooling")
}
