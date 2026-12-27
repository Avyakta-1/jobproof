# Changelog

All notable changes to **JobProof** are documented here.

## [1.3.1] — 2026-12-27
### Added
- F-Droid readiness: disabled encrypted Google dependency metadata block (`dependenciesInfo.includeInApk = false`, `includeInBundle = false`).
- Added Fastlane Android metadata (`title`, `short_description`, `full_description`, `changelogs/6.txt`, and `512×512` `icon.png`).
- Added ready-to-submit F-Droid metadata recipe (`fdroid/com.jobproof.app.yml`).

## [1.3.0] — 2026-12-27
### Added
- In-app **CameraX Ghost "Before" Overlay Camera** (`GhostCameraScreen`) for matching **After** shots to the exact same angle as **Before** shots.
- Adjustable ghost overlay opacity slider (`8%–75%`, default `38%`) and 1-tap `Ghost On / Off` toggle.
- 3×3 alignment grid toggle, flash cycle (`Auto / On / Off`), tap-to-focus, front/back lens switch, subtle shutter flash, haptic feedback, and a **System Camera** fallback button.

## [1.2.1] — 2026-12-27
### Improved
- Smart hero photo framing on the PDF cover page so vertical portrait shots aren't heavily cropped.
- Uniform right-aligned `ISSUE`, `BEFORE`, `AFTER`, and `DETAIL` badges across every **Issue List** row.
- Removed redundant mini-timestamps inside Issue List thumbnails.
- Baseline-aligned header row, cleaner `—` empty-section rows, and replaced `"No note added"` with italic `"Photo documentation"`.

## [1.2.0] — 2026-12-27
### Added
- **Executive PDF Cover Page** (toggleable, ON by default) with logo, metadata card, automatic hero photo, 4-card scorecard (`Total Photos`, `Before / After`, `Issues`, `Sections`), and color-coded section overview table.
- Exact **`Page X of Y`** audit footers via a fast 2-pass PDF layout engine.
- **Upload Signature Image** inside the signature pad with automatic light-paper background removal and margin trimming (100% offline).
- Proper aspect-ratio scaling for drawn and uploaded signatures in PDF sign-off boxes.
- **Issues First** sorting in **Issue List** reports.

## [1.1.0] — 2026-12-27
### Added
- **Client & Dual Signatures** (*Completed By* + *Client / Tenant*) embedded in PDF reports and included in `.zip` backups.
- **1-Tap Share as Before/After Image (PNG)** directly from room comparison cards.
- **Arrow, Circle & Privacy Blur** tools in the photo markup editor.
- **Room Condition Ratings** (`Good`, `Fair`, `Issue`, `Fixed`) shown on cards, shared PNGs, and PDF headers.
- **Resume Last Open Job** on relaunch and a dismissible 30-day **Backup Reminder** banner.
- Safe SQLite schema migration (`v1 → v2`).

## [1.0.0] — 2026-12-27
### Added
- First public release of **JobProof** for Android (`minSdk 26`, `targetSdk 36`).
- 100% offline architecture with zero `INTERNET` permission.
- Apple-inspired Jetpack Compose UI with Light & true OLED Dark Mode and a floating translucent tab bar.
- 6 built-in checklist templates + custom templates, live Page 1 PDF preview (`PdfRenderer`), 3 report layouts (`Before & After`, `Room Grid`, `Issue List`), business header/logo branding, and `.zip` backup/restore.
