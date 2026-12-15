# GlassVault

A simple, 100% offline Android password manager built with Kotlin, Jetpack Compose, Material 3, and a clean frosted Glass UI.

## Features

- **100% Offline & Encrypted**: Stores all passwords and notes locally on your device using Room with hardware-backed Android Keystore **AES-256-GCM** encryption. No internet permission or cloud sync.
- **Any Type of Password**: Organize website logins, Wi-Fi keys, bank/card PINs, device passcodes, software licenses, or custom secrets with quick search, favorites, and category filters.
- **Smooth Swipe Navigation**: Swipe left or right to switch effortlessly between **Vault**, **Generator**, and **Settings**.
- **Built-in Offline Generator**: Generate cryptographically strong passwords, memorable passphrases, or numeric PINs with live strength & entropy analysis and one-tap **Save to Vault**.
- **Privacy & Security Controls**: Optional 4–6 digit Master PIN lock (PBKDF2 salted hash), background auto-lock, 30-second clipboard auto-clear, and optional screenshot blocking (`FLAG_SECURE`).
- **Backup & One-Click Restore**: Export all passwords to a portable `.gvbackup.json` file (optionally AES-256 encrypted with a passphrase) and restore everything back in one click on any device.
- **Simple Themes**: Clean plain backgrounds in Dark Glass, Light Glass, or System mode.

## Tech Stack

- **Language & UI**: Kotlin, Jetpack Compose, Material Design 3
- **Local Storage**: Room (with KSP), Jetpack DataStore Preferences
- **Security**: Android Keystore (`AES/GCM/NoPadding`), `PBKDF2WithHmacSHA256`, `SecureRandom`

## Building Locally

**Requirements**: JDK 21, Android SDK (API 36)

```bash
# Decode or create the debug keystore if not present
if [ -f debug.keystore.base64 ] && [ ! -f debug.keystore ]; then
  base64 -d debug.keystore.base64 > debug.keystore
fi

# Build the debug APK
./gradlew assembleDebug

# Or build the R8-minified, resource-shrunk release APK
./gradlew assembleRelease
```

## GitHub Actions CI Build & Signed Releases

This repository includes an automated workflow at `.github/workflows/android-build.yml` that runs the regression test suite (`./gradlew testDebugUnitTest`), increments `versionCode` automatically for seamless in-place updates, builds the R8-compressed release APK, verifies its signing certificate, and uploads **`GlassVault-v<version>-apk`**.

To make every future APK update install smoothly over the previous version, add these three secrets under **GitHub Repo → Settings → Secrets and variables → Actions**:
- `KEYSTORE_BASE64` — Base64-encoded contents of your `my-upload-key.jks` file (key alias `upload`)
- `STORE_PASSWORD` — Your keystore password
- `KEY_PASSWORD` — Your key password

When you push a Git tag like `v1.2.0`, GitHub Actions automatically builds a permanently signed APK and publishes it as a GitHub Release.

See [ARCHITECTURE.md](ARCHITECTURE.md) for guidelines on adding new features safely without conflicting with existing modules or stored user data.

## Contact Developer

**Ayush Ranjan**
- Telegram: [@ayush9942](https://t.me/ayush9942)
- GitHub: [ayush9942](https://github.com/ayush9942)
