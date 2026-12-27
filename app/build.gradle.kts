import java.net.URL
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val cachedDebugKeystore = file("${System.getProperty("user.home")}/.android/debug.keystore")

android {
    namespace = "com.vinithreddybanda.statussaver"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.vinithreddybanda.statussaver"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    signingConfigs {
        getByName("debug") {
            if (cachedDebugKeystore.exists()) {
                storeFile = cachedDebugKeystore
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = true
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources.excludes += setOf(
            "META-INF/AL2.0",
            "META-INF/LGPL2.1",
            "META-INF/LICENSE*",
            "META-INF/NOTICE*"
        )
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.activity:activity-compose:1.12.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")

    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("io.github.feice11:mochi-compose:0.7.0")
    implementation("io.github.feice11:mochi-icons:0.7.0")
    implementation("io.github.feice11:mochi-ios:0.7.0")
    implementation("com.microsoft.design:fluent-system-icons:1.1.315@aar")

    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("androidx.documentfile:documentfile:1.1.0")
    implementation("androidx.media3:media3-exoplayer:1.11.2")
    implementation("androidx.media3:media3-ui:1.11.2")
    implementation("androidx.viewpager2:viewpager2:1.1.0")
}


// Bundle Geist Sans Bold at build time; retry transient CDN failures and use a mirror.
val geistSansBoldFile = layout.projectDirectory.file("src/main/res/font/geist_sans_bold.ttf")
val downloadGeistSansBold by tasks.registering {
    outputs.file(geistSansBoldFile)
    doLast {
        val fontFile = geistSansBoldFile.asFile
        fun isValidFont(file: java.io.File): Boolean {
            if (!file.isFile || file.length() < 10_000L) return false
            val header = file.inputStream().use { input ->
                ByteArray(4).also { bytes ->
                    if (input.read(bytes) != bytes.size) return false
                }
            }
            return header.contentEquals(byteArrayOf(0, 1, 0, 0)) ||
                header.toString(Charsets.US_ASCII) == "OTTO" ||
                header.toString(Charsets.US_ASCII) == "true"
        }

        if (!isValidFont(fontFile)) {
            fontFile.parentFile.mkdirs()
            val temporaryFile = File(fontFile.parentFile, "${fontFile.name}.download")
            val sources = listOf(
                "https://raw.githubusercontent.com/vercel/geist-font/main/packages/next/dist/fonts/geist-sans/Geist-Bold.ttf",
                "https://cdn.jsdelivr.net/gh/vercel/geist-font@main/packages/next/dist/fonts/geist-sans/Geist-Bold.ttf"
            )
            var lastFailure: Exception? = null
            var downloaded = false

            for (source in sources) {
                for (attempt in 1..3) {
                    try {
                        val connection = URL(source).openConnection().apply {
                            connectTimeout = 20_000
                            readTimeout = 45_000
                            setRequestProperty("User-Agent", "WhatsAppStatusSaver-Android-Build")
                        }
                        connection.getInputStream().use { input ->
                            temporaryFile.outputStream().use { output -> input.copyTo(output) }
                        }
                        if (!isValidFont(temporaryFile)) {
                            throw GradleException("Downloaded Geist font is invalid from $source")
                        }
                        Files.move(
                            temporaryFile.toPath(),
                            fontFile.toPath(),
                            StandardCopyOption.REPLACE_EXISTING,
                            StandardCopyOption.ATOMIC_MOVE
                        )
                        downloaded = true
                        break
                    } catch (failure: Exception) {
                        lastFailure = failure
                        temporaryFile.delete()
                        if (attempt < 3) Thread.sleep(2_000L * attempt)
                    }
                }
                if (downloaded) break
            }

            if (!downloaded || !isValidFont(fontFile)) {
                throw GradleException(
                    "Unable to obtain a valid Geist Sans Bold font from the configured sources.",
                    lastFailure
                )
            }
        }
    }
}
tasks.named("preBuild").configure {
    dependsOn(downloadGeistSansBold)
}
