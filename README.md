# Status Saver

A local-first WhatsApp status viewer for Android, built with Kotlin, Jetpack Compose, Mochi Compose 0.7.0 and AndroidX Media3.

## Features

- Discovers WhatsApp and WhatsApp Business status folders on mounted shared-storage volumes.
- Detects common OEM dual-app / cloned-package folder layouts without indexing unrelated device photos.
- Local media grid with 2–6 column density controls.
- Mochi source-card navigation from gallery tiles to the full-page media viewer.
- Image viewing with pinch-to-zoom and swipe navigation.
- Video playback using AndroidX Media3 Compose surfaces with custom Mochi controls.
- Save to DCIM / Status Saver or a user-selected destination folder.
- Android share sheet and direct WhatsApp / WhatsApp Business handoff.
- Saved items, appearance setting, folder management and About page.

## Storage access

Status Saver requests Android's **All files access** special permission because WhatsApp stores hidden `.Statuses` files under shared-storage application directories that are not consistently exposed through MediaStore.

On Android 11 and newer, the user must enable **Allow access to manage all files** in system settings. The app checks `Environment.isExternalStorageManager()` before scanning. On older Android versions it uses `READ_EXTERNAL_STORAGE`.

The scanner searches only known WhatsApp status locations; it does not build a general-purpose gallery index of every photo and video on the device. It checks:

- `Android/media/<package>/WhatsApp/Media/.Statuses`
- `Android/media/<package>/WhatsApp Business/Media/.Statuses`
- `Android/media/<package>/Media/.Statuses` for OEM clone layouts
- Legacy `WhatsApp/Media/.Statuses` and `WhatsApp Business/Media/.Statuses` folders

Mounted shared-storage volumes are discovered through the app's external-files directories. A custom save destination is still selected separately through Android's Storage Access Framework.

### Distribution note

Google Play classifies broad all-files access as a restricted, high-risk permission and lists ordinary media-file access as an invalid use. Publishing a Status Saver build on Google Play therefore requires a policy-compliant storage design or explicit eligibility/approval; a working sideloaded APK does not imply Play approval. See the [All files access policy](https://support.google.com/googleplay/android-developer/answer/10467955) before publishing.

## Build

The single workflow is `.github/workflows/android.yml`. It runs on pushes to `liquidmochi` and can also be started manually from GitHub Actions.

The workflow uses a cached debug keystore to keep the signing identity stable between normal builds. GitHub cache eviction can cause a new key to be generated; for guaranteed long-term update compatibility, move the keystore and passwords to repository Actions secrets.

## Licenses

Mochi Compose is Apache-2.0 and is consumed through its published Maven artifacts. AndroidX Media3 is consumed through its published Maven artifacts. NextPlayer is used as an architectural reference only; its GPL-3.0 application source is not copied or linked into this project.
