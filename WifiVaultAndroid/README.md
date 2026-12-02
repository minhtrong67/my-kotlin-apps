<div align="center">

<img src="store/ic_launcher-playstore.png" width="128" alt="Wifi Vault icon" />

# Wifi Vault for Android

**Your wifi passwords in one safe place.**
A native Android port of the Wifi Vault web app, built with Kotlin, Jetpack Compose, Material 3 Expressive and Firebase.

![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.3-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203%20Expressive-4285F4)
![Firebase](https://img.shields.io/badge/Firebase-Auth%20%2B%20Firestore-FFCA28?logo=firebase&logoColor=black)
![License](https://img.shields.io/badge/License-MIT-green)

</div>

---

## Overview

Wifi Vault stores wifi names and passwords, grouped by category, and syncs them in real time with the
[web version](#web-app-compatibility) through the same Firebase project. Sign in with Google, and your data follows you
across phone and browser — with offline support built in.

## Features

| Area | What you get |
|---|---|
| **Sign-in** | Google sign-in via Credential Manager |
| **Home** | Greeting, live counters, recently added networks |
| **Wifi** | Search, category filter, 5 sort modes, add, show / hide and copy password, **swipe right to edit, swipe left to delete** (delete asks for confirmation) |
| **Categories** | Add, search, **swipe right to rename** (updates related wifi), **swipe left to delete** (blocked while in use) |
| **Statistics** | Totals, category with the most and fewest wifi, labeled donut chart with percentages, wavy progress legend (**tap a category to list its wifi in a bottom sheet**), **PDF / PNG report export** |
| **Settings** | Light / dark / auto, 12 theme colors + Dynamic Color (Android 12+), text size, language (Auto / Vietnamese / English), start page, **export / import all data (CSV or JSON)**, reset |
| **Navigation** | Swipe left / right between screens (on list items the swipe edits / deletes instead), or tap the navigation bar |
| **Offline** | Firestore offline cache — writes appear instantly and sync when back online |

### Material 3 Expressive

Built on `androidx.compose.material3:material3:1.5.0`:

- `MaterialExpressiveTheme` with `MotionScheme.expressive()` (spring physics)
- `MaterialShapes` (cookie / sunny / clover) for badges and decorations
- Emphasized typography, `ShortNavigationBar`, connected button groups (`ToggleButton`), `ButtonDefaults.shapes()` press-morphing buttons
- `LoadingIndicator` (splash and loading states) and `LinearWavyProgressIndicator`
- System font (`FontFamily.Default`) for all text, so the app follows the font chosen on the device
- Branded splash: system splash with the logo, then a Compose splash with the logo and `LoadingIndicator`
- Color palettes generated with `PaletteStyle.Expressive` ([MaterialKolor](https://github.com/jordond/MaterialKolor))
- Adaptive launcher icon (with monochrome layer for themed icons)

## Tech stack

| | |
|---|---|
| Language / UI | Kotlin 2.3, Jetpack Compose, Material 3 Expressive (BOM `2026.11.01`) |
| Architecture | Single-activity, `AndroidViewModel` + `StateFlow`, repository layer |
| Backend | Firebase Authentication, Cloud Firestore |
| Local | Jetpack DataStore (settings), Storage Access Framework (import / export) |
| Build | Gradle 9.3.1 (Kotlin DSL), AGP 9.1.1, JDK 17, `minSdk 26`, `compileSdk 37`, `targetSdk 36` |

## Getting started

### 1. Prerequisites

- A recent **Android Studio** that supports AGP 9.1 (use *Help → Check for Updates*)
- **Android SDK Platform 37** (*SDK Manager → SDK Platforms*) and JDK 17
- A Firebase project with **Authentication → Google** and **Firestore** enabled (the same project as the web app)

### 2. Register the Android app in Firebase

1. Firebase Console → *Project settings* → *Your apps* → **Add app → Android**, package name `com.minhtrong67.wifivault`.
2. Add your signing certificate **SHA-1** under *Add fingerprint*. Get it with:
   ```bash
   ./gradlew signingReport
   ```
   Add the SHA-1 of every key you sign with (debug, your release keystore, and the Play App Signing key if you publish).
3. Copy the values from the generated `google-services.json` into `.env` (next step).

### 3. Configure `.env`

The app does **not** use `google-services.json` or the google-services plugin. Firebase is initialised in code
(`WifiVaultApplication`) from values read at build time.

```bash
cp .env.example .env
```

| Variable | Source in `google-services.json` |
|---|---|
| `FIREBASE_PROJECT_ID` | `project_info.project_id` |
| `FIREBASE_PROJECT_NUMBER` | `project_info.project_number` |
| `FIREBASE_APP_ID` | `client[0].client_info.mobilesdk_app_id` |
| `FIREBASE_API_KEY` | `client[0].api_key[0].current_key` |
| `FIREBASE_STORAGE_BUCKET` | `project_info.storage_bucket` |
| `FIREBASE_WEB_CLIENT_ID` | `oauth_client` entry with `client_type: 3` |

`.env` is git-ignored. On CI, set the same names as environment variables instead.

### 4. Firestore rules

Reuse the web app's rules (see [`firestore.rules`](firestore.rules)): each user can only read and write their own data.

### 5. Run

Open the folder in Android Studio, let Gradle sync, then **Run**.

## Building the release APK

```bash
./gradlew assembleRelease
```

Output: `app/build/outputs/wifi-vault/release/wifi-vault.apk` (signed, ready to install).
The build copies the signed APK to this name after `assembleRelease` (AGP 9 no longer supports renaming outputs in place).

| Signing mode | How |
|---|---|
| **Default** | Signed with the debug keystore (`~/.android/debug.keystore`). Its SHA-1 matches `./gradlew signingReport` → *debug*. Fine for personal use. |
| **Your own keystore** | Set `KEYSTORE_FILE`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` in `.env`, then register that key's SHA-1 in Firebase. |

Create a keystore and read its SHA-1:

```bash
keytool -genkeypair -v -keystore wifivault-release.jks -alias wifivault -keyalg RSA -keysize 2048 -validity 10000
keytool -list -v -keystore wifivault-release.jks -alias wifivault
```

> The `*.jks` / `*.keystore` files are git-ignored. Never commit them.

## Project structure

```
WifiVaultAndroid/
├─ .env.example            Firebase + signing variables (copy to .env)
├─ firestore.rules         Security rules (same as the web app)
├─ store/                  Play Store icon (512 px) and icon preview
└─ app/src/main/
   ├─ java/com/minhtrong67/wifivault/
   │  ├─ MainActivity.kt · WifiVaultApplication.kt · AppViewModel.kt
   │  ├─ data/        Models · Validation · VaultRepository (Firestore) · AuthRepository
   │  │               SettingsRepository (DataStore) · FileIO (CSV/JSON) · ReportExporter (PDF/PNG)
   │  ├─ ui/          AppRoot (pager navigation) · theme/ · components/ · screens/
   │  └─ util/        Storage Access Framework contracts, secure clipboard
   └─ res/            Strings (en, vi), adaptive icon, themes
```

## Data & compatibility

### Web app compatibility

Data lives in the same Firestore paths as the web app:

```
users/{uid}/wifis/{wifiId}        name, password, category, note, createdAt, updatedAt
users/{uid}/categories/{catId}    name, createdAt
```

`wifiId` is a hash of the normalised wifi name (identical to the web implementation), so importing or adding a wifi with
an existing name **overwrites** it instead of creating a duplicate.

### Limits

| Field | Rule |
|---|---|
| Wifi name | 1–32 characters, unique (case/diacritic-insensitive) |
| Password | 8–63 characters |
| Category | 1–30 characters, unique |
| Note | up to 200 characters |

### Import / export format

One file contains everything. Importing shows a confirmation with counts before changing data.

**JSON**

```json
{
  "wifis": [{ "name": "Home", "password": "secret123", "category": "Family", "note": "" }],
  "categories": [{ "name": "Family" }]
}
```

**CSV** (UTF-8 with BOM; `,` or `;` delimiter accepted on import)

```csv
type,name,password,category,note
category,Family,,,
wifi,Home,secret123,Family,
```

Files exported from the web app (wifi-only CSV / JSON) can be imported as well.

## Security notes

- `.env` keeps Firebase configuration out of source control, but values are compiled into the APK — Firebase API keys are
  identifiers, not secrets. Real protection comes from **Firestore rules**, **API key restrictions** (package name + SHA-1 in
  Google Cloud Console → Credentials), and optionally **Firebase App Check**.
- Passwords are copied with the Android "sensitive content" flag (hidden from clipboard previews on Android 13+).
- `allowBackup` is disabled so passwords are not included in device backups.
- Exported CSV / JSON files contain passwords in plain text — store them carefully.

## Troubleshooting

| Problem | Fix |
|---|---|
| `Missing FIREBASE_…` during Gradle sync | Create `.env` from `.env.example`, or set the variables in the environment. |
| Google sign-in fails or shows "no credentials" | Add the SHA-1 of the key you signed with in Firebase, make sure Google sign-in is enabled, and keep `FIREBASE_WEB_CLIENT_ID` as the `client_type: 3` ID. |
| Data does not load | Check your connection and Firestore rules; the app shows a message when the listener fails. |
| Release APK rejected as "not signed" | Use `assembleRelease` (not `bundle`) and check the signing mode above. |
| `requires compile against version 37` / `requires Android Gradle plugin 9.1.0 or higher` | Compose 1.13 and Material 3 1.5.0 need AGP 9.1+ and `compileSdk 37`. Update Android Studio, install SDK Platform 37, and let Gradle use the wrapper (9.3.1). |

## License

[MIT](LICENSE)

## Credits

Designed and developed by **minhtrong67** with **Claude Sonnet 5.5** (Anthropic) as AI assistant.
