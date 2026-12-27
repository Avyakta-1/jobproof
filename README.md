# JobProof

**Turn job photos into clean, timestamped PDF reports in under a minute — 100% free, offline, and private.**

Built for cleaners, handymen, landlords, renters, auto detailers, and everyday work. Designed in native **Kotlin + Jetpack Compose** with **Apple's design philosophy**: calm minimalism, generous spacing, true OLED dark mode, inset-grouped cards, smooth spring transitions, and a floating translucent tab bar.

---

## Download (Android)

Download the signed release APK from the latest GitHub release:

- **[Download JobProof v1.3.0 (Android APK)](https://github.com/Avyakta-1/jobproof/releases/tag/v1.3.0)**
- Supports **Android 8.0+** (`minSdk = 26`, `targetSdk = 36`)
- No account, no subscription, no ads, and **no `INTERNET` permission**

---

## What It Does

- **Ghost "Before" Overlay Camera:** Built-in CameraX viewfinder displays a faint, adjustable see-through copy of the matching `Before` photo while shooting the `After` photo so both angles line up perfectly (includes 3×3 alignment grid, flash cycle, tap-to-focus, lens switch, and system camera fallback).
- **Before & After Pairing + 1-Tap Image Share:** Automatically matches `Before` and `After` photos side by side per room, and shares any pair as a crisp PNG image (perfect for WhatsApp, SMS, or Instagram).
- **Executive PDF Reports:** Optional **Cover Page** with hero photo, logo, 4-card scorecard (`Total Photos`, `Before / After`, `Issues`, `Sections`), color-coded room overview table, and exact **`Page X of Y`** audit footers.
- **Client & Dual Signatures (Draw or Upload):** Sign directly on screen **or upload a photo of a signature on white paper** (background auto-removed & trimmed cleanly!). Both signatures appear with names and date in the PDF and are saved inside `.zip` backups.
- **Instant PDF Export with Live Preview:** See a real Page 1 preview before sharing. Switch between:
  - **Before & After** — side-by-side comparison cards by room
  - **Room Grid** — clean 2-column photo gallery grouped by room
  - **Issue List** — compact table with thumbnail, room, tag, and notes
- **Photo Markup & Privacy Blur:** Draw freehand, **arrows**, **circles**, or drag a **pixelated blur box** to hide faces and license plates permanently before sharing.
- **Room Condition Ratings:** Optional `Good`, `Fair`, `Issue`, or `Fixed` status per room shown on comparison cards and PDF headers.
- **Timestamps & Optional GPS:** Clean date/time stamp burned onto exported PDF photos, plus optional coordinates if location permission is granted.
- **Your Branding:** Add your business name, phone/email, and logo to the PDF header.
- **Reusable Templates:** 6 built-in checklists (*Cleaning Turnover, Move-In / Move-Out, Repair & Handyman, Auto Detailing, Exterior & Garden, Quick Job*) plus custom template creation.
- **Resume Where You Left Off & Backup Reminder:** Automatically reopens your last active job on relaunch and gently reminds you to export a `.zip` backup every 30 days.
- **Backup & Restore:** Export a full `.zip` backup of all jobs, signatures, templates, settings, and photos to Files or Google Drive — and restore anytime.

---

## Privacy First

- **Zero `INTERNET` permission** in `AndroidManifest.xml`.
- Everything stays on your phone in a local SQLite database and app storage.
- No login, no analytics, no ad SDKs, no cloud lock-in.

---

## Build from Source

### Requirements
- Java 17 (e.g., Homebrew `openjdk@17`)
- Android SDK with `platforms;android-36` and `build-tools;36.1.0`

### Commands

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
./gradlew testDebugUnitTest assembleDebug
```

Debug APK output:
`app/build/outputs/apk/debug/app-debug.apk`

### Signed Release Build

Set these environment variables before running `./gradlew assembleRelease`:

```bash
export ANDROID_KEYSTORE_PATH=/path/to/your.jks
export ANDROID_KEYSTORE_PASSWORD=...
export ANDROID_KEY_ALIAS=...
export ANDROID_KEY_PASSWORD=...
./gradlew assembleRelease
```

---

## Project Structure

```text
app/src/main/java/com/jobproof/app/
├── data/               # SQLite DB, templates, EXIF/image storage, PdfDocument generator, ZIP backup
└── ui/
    ├── theme/          # Apple-inspired Light & true OLED Dark color tokens and typography
    ├── components/     # Floating glass tab bar, inset-grouped cards, photo cards, finger markup overlay
    └── screens/        # Jobs, New Job Sheet, Job Detail, Live PDF Export, Templates, Settings
```

## License

Released under the [MIT License](LICENSE).
