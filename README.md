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

GitHub releases are signed with a temporary CI-generated keystore. The private key is deleted after publishing; APKs from later runs will have a different signing identity and cannot update an earlier installation. Configure a persistent private signing key outside the repository before distributing upgradeable production releases.

## Font attribution

- Poppins — The Poppins Project Authors. SIL Open Font License 1.1.
- NTR — Purushoth Kumar Guttula / Silicon Andhra. SIL Open Font License 1.1.

The corresponding font licenses are bundled under `app/src/main/assets/fonts/`.
