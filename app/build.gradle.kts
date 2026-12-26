import java.net.URL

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

    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("androidx.documentfile:documentfile:1.1.0")
    implementation("androidx.media3:media3-exoplayer:1.11.2")
    implementation("androidx.media3:media3-ui:1.11.2")
    implementation("androidx.viewpager2:viewpager2:1.1.0")
}


// The exact static Geist Sans Bold face is bundled at build time; there is no runtime font fetch.
val geistSansBoldFile = layout.projectDirectory.file("src/main/res/font/geist_sans_bold.ttf")
val downloadGeistSansBold by tasks.registering {
    outputs.file(geistSansBoldFile)
    doLast {
        val fontFile = geistSansBoldFile.asFile
        if (!fontFile.exists() || fontFile.length() == 0L) {
            fontFile.parentFile.mkdirs()
            val connection = URL(
                "https://raw.githubusercontent.com/vercel/geist-font/main/packages/next/dist/fonts/geist-sans/Geist-Bold.ttf"
            ).openConnection().apply {
                connectTimeout = 20_000
                readTimeout = 45_000
            }
            connection.getInputStream().use { input ->
                fontFile.outputStream().use { output -> input.copyTo(output) }
            }
        }
    }
}
tasks.named("preBuild").configure {
    dependsOn(downloadGeistSansBold)
}
