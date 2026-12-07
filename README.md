# GlassVault

A simple, 100% offline Android password manager built with Kotlin, Jetpack Compose, Material 3, and a clean frosted Glass UI.

## Features

- **100% Offline & Encrypted**: Stores all passwords and notes locally on your device using Room with hardware-backed Android Keystore **AES-256-GCM** encryption. No internet permission or cloud sync.
- **Any Type of Password**: Organize website logins, Wi-Fi keys, bank/card PINs, device passcodes, software licenses, or custom secrets with quick search, favorites, and category filters.
- **Smooth Swipe Navigation**: Swipe left or right to switch effortlessly between **Vault**, **Generator**, and **Settings**.
- **Built-in Offline Generator**: Generate cryptographically strong passwords, memorable passphrases, or numeric PINs with live strength & entropy analysis and one-tap **Save to Vault**.
- **Privacy & Security Controls**: Optional 4–6 digit Master PIN lock (PBKDF2 salted hash), background auto-lock, 30-second clipboard auto-clear, and optional screenshot blocking (`FLAG_SECURE`).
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
```

The output APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## GitHub Actions CI Build

This repository includes a ready-to-run workflow at `.github/workflows/android-build.yml`. On every push or pull request (or via manual trigger in the **Actions** tab), GitHub Actions automatically builds the Android debug APK and uploads it as the downloadable **`GlassVault-debug-apk`** artifact.

## Contact Developer

**Ayush Ranjan**
- Telegram: [@ayush9942](https://t.me/ayush9942)
- GitHub: [ayush9942](https://github.com/ayush9942)
