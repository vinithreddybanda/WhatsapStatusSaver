# Status Saver

A native Android Status Saver application. The current branch is a clean app foundation whose first screen is the single Mochi-based Welcome page.

## Welcome screen

- One page only: animated download mark, alternating `Hello` / `నమస్కారం`, app title and Start.
- The Welcome page geometry, spring entrance, glass/blur shader pipeline, press response, haptics, reveal timing and English `Hello` stroke paths are derived directly from Mochi Compose v0.6.6 source.
- The Dango artwork is replaced with an app-specific download mark. Telugu uses the bundled NTR font with a progressive reveal; it is an app adaptation, not an upstream Mochi Telugu stroke asset.
- Poppins is applied to the Mochi type scale. NTR is used for Telugu.

## Vendored Mochi source

Mochi Compose is vendored as local source modules. There is no Mochi Git submodule and the app does not depend on published `io.github.feice11:mochi-*` artifacts.

Pinned upstream:
- Repository: https://github.com/feice11/mochi-compose
- Tag: `v0.6.6`
- Commit: `741812395fe377a5ab75c40a96a1cad1bacd96f3`

Included source:
- `mochi-compose/src/commonMain` and `mochi-compose/src/androidMain` (including the Android baseline profile)
- `mochi-ios/src/commonMain`
- `mochi-lint/src/main`
- Original Welcome ink/shader helpers under `app/src/main/java/ui/feice/mochi/demo`

Mochi source is Apache-2.0 licensed. See [MOCHI-LICENSE.txt](MOCHI-LICENSE.txt) and [MOCHI_THIRD_PARTY_NOTICES.md](MOCHI_THIRD_PARTY_NOTICES.md). App-specific modifications are identified in their source headers.

## Build

Requires JDK 21 and Android SDK platform 36.

```bash
./gradlew assembleGithubDebug
./gradlew assembleFdroidRelease
```

The F-Droid variant uses the debug signing key. GitHub release signing is configured through the repository workflow.
