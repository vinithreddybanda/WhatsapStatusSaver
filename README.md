# Status

A local-first WhatsApp status viewer for Android, built with Kotlin, Jetpack Compose, Mochi Compose 0.7.0 and AndroidX Media3.

## Current implementation

- Two-step first-run onboarding with a clear explanation of folder access.
- Android Storage Access Framework folder selection; no broad all-files permission.
- Reads image and video statuses from user-selected WhatsApp Media folders, including additional Business or cloned-app folders when the device exposes them through the system picker.
- Local media grid with 2–6 column density controls.
- Image viewing with pinch-to-zoom and swipe navigation.
- Media3 video playback with Mochi seek controls, tap-to-toggle controls, horizontal seek gestures, and vertical volume / brightness gestures.
- Save to DCIM / Status Saver or a user-selected destination folder.
- Android share sheet and direct WhatsApp / WhatsApp Business handoff.
- Saved items, appearance setting, folder management and About page.
- One GitHub Actions workflow builds and signs the APK, uploads a three-day artifact, and updates the rolling `status-latest` release.

## Storage access

The app does not request `MANAGE_EXTERNAL_STORAGE`. The user selects a WhatsApp Media or `.Statuses` folder through Android's document picker. Access is persisted by Android and can be revoked from Settings. WhatsApp Business and cloned app folders can be added separately.

Typical Android locations include:

- `Android/media/com.whatsapp/WhatsApp/Media/.Statuses`
- `Android/media/com.whatsapp.w4b/WhatsApp Business/Media/.Statuses`

OEM cloned-app package paths vary. Select the relevant media folder manually.

## Build

The single workflow is `.github/workflows/android.yml`. It runs on pushes to `liquidmochi` and can also be started manually from GitHub Actions.

The workflow uses a cached debug keystore to keep the signing identity stable between normal builds. GitHub cache eviction can cause a new key to be generated; for guaranteed long-term update compatibility, move the keystore and passwords to repository Actions secrets.

## License

Mochi Compose is Apache-2.0. This application uses its published Maven artifacts and does not copy Mochi source code.
