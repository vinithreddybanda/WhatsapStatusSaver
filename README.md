# Mochi Starter Android App

A minimal Android app scaffold using the **Mochi Compose v0.6.6 starter**, not the Mochi demo catalog.

## Exact upstream starter

The Kotlin starter file is copied verbatim from:

https://github.com/feice11/mochi-compose/blob/v0.6.6/example/src/main/java/ui/feice/mochi/starter/MochiAppStarter.kt

It contains the root Mochi theme, overscroll provider, navigation host, two empty starter routes, shared toolbar action and toast host. The page bodies are intentionally empty.

## Project scope

- Android-only Gradle application; no Kotlin Multiplatform targets.
- Mochi Compose and Mochi Lucide icons, both pinned to `0.6.6`.
- No demo catalog, demo-only screens, demo assets, Material 3, or unrelated app libraries.
- Android minSdk 23, compileSdk 36, Java 17.
- Android Gradle Plugin 9.0.1, Kotlin 2.3.21, Gradle 9.3.0.

## Build

Requirements: JDK 17+ and Android SDK 36.

Run `./gradlew :app:assembleDebug`.

The starter source retains its original Apache-2.0 notice. See `LICENSE-MOCHI`.
