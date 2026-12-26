# FOSS Vault (Android)

An offline-first, Swiss editorial **FOSS app library & link vault** for Android phones and tablets — built with Kotlin, Jetpack Compose, Material 3, Room, and Preferences DataStore.

## Design Direction
Inspired by flat, matte desktop-utility aesthetics and Awwwards-level editorial typography:
- **Matte obsidian dark palette** (`#0E0E10` canvas, `#161618` surface, `#1E1E22` elevated, `1dp #262629` hairlines) and warm archival paper light mode (`#F4F2ED`).
- **Four restrained accents**: Bone (default monochrome + signal terracotta dot), Terracotta, Sage, and Steel.
- **Zero AI clichés**: No neon purple/blue gradients, no glassmorphism, no clutter.
- **Tabular monospace (`tnum`)** for index numbers (`01`, `02`), counters, stars, versions, dates, licenses, and source badges.

## Features
- **Auto-Fetch Metadata**: Paste a link from **GitHub**, **F-Droid**, **GitLab**, **Codeberg**, **IzzyOnDroid**, or any website to fetch name, description, icon URL, topics/tags, SPDX license, star count, and latest release version.
- **Android Share Sheet Receiver**: Share any link from your browser directly into FOSS Vault (`ACTION_SEND`).
- **Adaptive Phone & Tablet Layouts**:
  - Phones (`< 600dp`): Compact bottom bar + baseline-aligned grid or editorial index list + modal inspector sheet.
  - Tablets (`>= 600dp`): Navigation rail + responsive multi-column grid.
  - Large tablets / foldables (`>= 840dp`): Navigation rail + split-pane master/detail inspector.
- **Card & Artwork Customization**: Aspect ratio (`1:1`, `4:3`, `16:9`, `3:4`, `2:3`), Crop vs. Fit scaling, Card Density (`Compact`, `Regular`, `Spacious`), global corner radius (`0dp–24dp`), and **per-tag corner radius overrides**.
- **Custom Circular Tag Icons**: Image URL, local storage image (copied into app internal files), solid matte color fill, or hidden toggle.
- **Automation & Cleaner**: Editable raw unquoted **URL Auto-Tag Rules** and case-insensitive **Banned Title Strings**, plus a one-tap **Clean Existing Library** button.
- **Multi-Select Bulk Actions**: Long-press any card to bulk update status, change category, or delete with confirmation.
- **Offline-First & Private**: Local Room DB + Preferences DataStore, zero accounts, zero telemetry, full **JSON Export / Import** (compatible with exports from the web FOSS Vault), plus configurable backup reminders.
- **Safety First**: Every destructive action (`Wipe All Data`, `Reset Settings`, `Restore Default Sample Library`, bulk delete) requires an explicit `Cancel` / `Confirm` dialog. Single-item delete supports a toggleable confirmation setting and `Undo` snackbar.

## Build Debug APK
```bash
./gradlew assembleDebug
```
The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions (`.github/workflows/build-apk.yml`) automatically generates a valid debug keystore, builds the debug APK on pushes to `main` (or manual dispatch), and uploads it as a downloadable artifact (`foss-vault-debug-apk`).
