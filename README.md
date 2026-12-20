# Status Saver

A minimal Android onboarding experience built with Jetpack Compose and Mochi Compose 0.6.6.

## UI

- One onboarding screen.
- Mochi iOS Liquid Glass / frosted glass appearance.
- Mochi welcome icon spring and glass-to-solid animation, adapted as a download mark.
- Alternating, continuously drawn `Hello` and `నమస్కారం` greetings.
- Poppins Bold for English and the bundled NTR Telugu handwriting typeface for Telugu.
- No additional onboarding pages, subtitles, or permission prompts.

## Build

```bash
./gradlew assembleGithubDebug
./gradlew assembleGithubRelease
```

A signed GitHub release requires the repository secrets `RELEASE_KEYSTORE_BASE64`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, and `RELEASE_KEY_PASSWORD`.

## Font attribution

- Poppins — The Poppins Project Authors. SIL Open Font License 1.1.
- NTR — Purushoth Kumar Guttula / Silicon Andhra. SIL Open Font License 1.1.

The corresponding font licenses are bundled under `app/src/main/assets/fonts/`.
