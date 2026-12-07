# GlassVault Architecture & Safe Feature Extension Guide

GlassVault is structured around isolated layers and automated regression checks so new features can be added cleanly without breaking existing ones.

## Layer Boundaries

- **`com.example.security`** — Pure security logic (`VaultCryptoManager`, `VaultBackupManager`, `PasswordGenerator`, `PasswordStrengthAnalyzer`, `Base64Codec`). No UI or Compose imports.
- **`com.example.data`** — Offline persistence (`VaultDatabase`, `VaultMigrations`, `PasswordDao`, `PasswordEntity`, `VaultRepository`, `VaultPreferences`, `PasswordCategory`). UI never accesses Room DAOs directly.
- **`com.example.ui.theme` & `com.example.ui.components`** — Shared Material 3 + Glass UI tokens and reusable composables (`GlassCard`, `GlassIconBadge`, `PasswordStrengthBar`).
- **`com.example.ui.screens`** — Self-contained feature screens and modular card sections (for example, `BackupRestoreSection.kt` is isolated from `SettingsScreen.kt`).
- **`com.example.ui.GlassVaultApp`** — Top-level shell uniting swipeable tabs (`HorizontalPager`), bottom navigation bar, PIN lock gate, and editor overlay.

## How to Add New Features Without Conflicts

1. **Adding a new Settings feature**:
   - Create a dedicated composable file in `ui/screens/` (like `BackupRestoreSection.kt`) and insert a single call in `SettingsScreen.kt`. Avoid growing existing screens into monoliths.
2. **Adding a new Top-Level Tab**:
   - Add one entry to the `VaultTab` enum in `GlassVaultApp.kt` and handle it in the `when (VaultTab.entries[page])` block. Swipe navigation and the bottom bar stay in sync automatically.
3. **Adding new Password Fields or Categories**:
   - **Categories**: Append to `PasswordCategory` — `fromName(...)` safely falls back to `OTHER` for older/newer backups.
   - **Database columns**: Increment `VaultDatabase` version and register a non-destructive SQL `Migration` in `VaultMigrations.ALL_MIGRATIONS` (never wipe existing user data).
   - **Backups**: Always read new JSON keys with `optString` / `optBoolean` / `optLong` defaults in `VaultBackupManager` so old `.gvbackup.json` files continue restoring cleanly.
4. **Adding a Regression Test**:
   - Add test cases in `app/src/test/java/com/example/VaultRegressionTest.kt` for every new core feature.

## Automated CI Protection

Every push and pull request runs `.github/workflows/android-build.yml`, which enforces:
1. **Unit & Regression Tests** (`./gradlew testDebugUnitTest`) — catches broken crypto, generator, backup/restore, or compatibility regressions immediately.
2. **R8 Release Build & Lint Vital** (`./gradlew assembleRelease`) — catches missing ProGuard rules, resource issues, or compile conflicts before releasing the APK.
