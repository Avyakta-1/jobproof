<p align="center">
  <img src="docs/banner.jpg" alt="JobProof — Before & After PDF Reports. Free. Offline." width="100%" />
</p>

<p align="center">
  <a href="https://github.com/Avyakta-1/jobproof/releases/latest">
    <img src="https://img.shields.io/github/v/release/Avyakta-1/jobproof?style=flat-square&color=007AFF&label=Download" alt="Latest Release" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-34C759?style=flat-square" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Internet-Not%20Required-111114?style=flat-square" alt="100% Offline" />
  <img src="https://img.shields.io/badge/Ads%20%26%20Login-None-FF9500?style=flat-square" alt="No Ads or Login" />
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-63636A?style=flat-square" alt="MIT License" />
  </a>
</p>

<p align="center">
  <strong>Turn job photos into clean, timestamped PDF reports in under a minute.</strong><br/>
  Built for cleaners, handymen, landlords, renters, auto detailers, and everyday work — completely free, offline, and private.
</p>

<p align="center">
  <a href="https://github.com/Avyakta-1/jobproof/releases/tag/v1.3.0"><strong>Download JobProof v1.3.0 APK (Android) →</strong></a>
</p>

---

## How It Works

<p align="center">
  <img src="docs/workflow.jpg" alt="JobProof 3-Step Workflow: Align & Snap, Mark & Sign, Export PDF" width="100%" />
</p>
<p align="center"><sub>Visual overview illustrating JobProof's 3-step workflow.</sub></p>

---

## Why People Switch to JobProof

| Feature | **JobProof** | **CompanyCam** | **Timemark** | **Free Collage Apps** |
|---|:---:|:---:|:---:|:---:|
| **Price** | **Free forever** | `$63–$249/mo` + `$29/seat` | Free (ads) + paid tiers | Free (ads) + weekly paywalls |
| **Works 100% offline** | **Yes (no `INTERNET` permission)** | Cloud-dependent | Partial | Yes |
| **Zero ads / zero login** | **Yes** | Account required | Ads on free tier | Heavy ads |
| **Ghost "Before" overlay camera** | **Yes (adjustable opacity)** | No | No | No |
| **Draw & upload signatures** | **Yes (auto-removes paper bg)** | Paid plans | Limited | No |
| **Privacy blur (faces / plates)** | **Yes (pixelated mosaic)** | Paid tiers | No | Rarely |
| **Executive PDF + `Page X of Y`** | **Yes (live preview)** | Paid tiers | Basic | Image only |
| **Forced giant watermark** | **No** *(footer optional)* | Branded | Yes (free) | Yes |

---

## Everything Included in `v1.3.0`

- **Ghost "Before" Overlay Camera:** Built-in CameraX viewfinder shows a faint, adjustable copy of the matching `Before` photo (`8%–75%` opacity) so your `After` shot lines up at the exact same angle. Includes a 3×3 grid, flash cycle, tap-to-focus, lens switch, and system camera fallback.
- **Executive PDF Reports with Live Preview:** See Page 1 rendered live before sharing. Includes an optional **Cover Page** (logo, hero photo with smart portrait framing, 4-card scorecard, and color-coded room overview table) plus exact **`Page X of Y`** audit footers.
- **3 Report Layouts:**
  - **Before & After** — side-by-side room comparisons
  - **Room Grid** — clean 2-column gallery grouped by room
  - **Issue List** — compact table sorting critical issues to the top
- **1-Tap Share as Before/After Image (PNG):** Share any room comparison directly to WhatsApp, SMS, or Instagram without opening a collage app.
- **Draw or Upload Signatures:** Add *Completed By* and *Client / Tenant* signatures directly on screen — or upload a photo of ink on white paper and JobProof removes the background and trims blank margins offline.
- **Photo Markup & Privacy Blur:** Pen, **Arrow**, **Circle**, and permanent pixelated **Blur** box to hide faces or license plates.
- **Room Condition Ratings:** Optional `Good`, `Fair`, `Issue`, or `Fixed` status per room on cards, PNG shares, and PDF headers.
- **Your Branding & Templates:** Add your business name, contact line, and logo. Start jobs fast with 6 built-in checklists (*Cleaning Turnover, Move-In / Move-Out, Repair & Handyman, Auto Detailing, Exterior & Garden, Quick Job*) or create custom ones.
- **Never Lose Your Place or Work:** Automatically reopens your last active job on relaunch, reminds you to back up after 30 days, and exports/restores full `.zip` backups (including signatures) to Files or Google Drive.

---

## Install on Android (1 Minute)

1. Open the **[latest release (`v1.3.0`)](https://github.com/Avyakta-1/jobproof/releases/tag/v1.3.0)** on your phone.
2. Tap **`JobProof-v1.3.0-android.apk`** to download (`16.5 MB`, Android 8.0+).
3. Open the downloaded file and allow installs from your browser or Files app if prompted.

**Verify release signature (optional):**
- Certificate DN: `CN=JobProof, O=Avyakta, L=India, C=IN`
- SHA-256: `1d30825d706dab6a23e73c8c16191efda998f8012617f15750bde87f0f57803f`

---

## Privacy & Architecture

- **Zero `INTERNET` permission** — verified right in [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml).
- **No analytics, no ad SDKs, no cloud accounts.**
- Native **Kotlin + Jetpack Compose** with Apple-inspired Light & true OLED Dark Mode, local SQLite storage, EXIF-aware JPEG compression, `PdfDocument` vector rendering, `PdfRenderer` live previews, and CameraX `1.7.0`.

```text
app/src/main/java/com/jobproof/app/
├── data/               # SQLite DB, templates, EXIF/image storage, PDF engine, PNG card renderer, ZIP backup
└── ui/
    ├── theme/          # Light & true OLED Dark color tokens and typography
    ├── components/     # Floating glass tab bar, Ghost CameraX screen, markup/blur editor, signature pad
    └── screens/        # Jobs, New Job Sheet, Job Detail, Live PDF Export, Templates, Settings
```

---

## Build from Source

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
./gradlew testDebugUnitTest assembleDebug
```

Requires Java 17 and Android SDK `platforms;android-36` + `build-tools;36.1.0`. See [CONTRIBUTING.md](CONTRIBUTING.md) for guidelines.

---

## Support Publishing to App Store & Google Play

JobProof is **free forever** with zero ads, zero tracking, and zero server costs.

Right now it's shared directly on GitHub because app stores charge developer fees:

- **Google Play Store:** `$25` one-time fee
- **Apple App Store:** `$99 / year` fee
- **JobProof servers & ads:** `$0` (stays offline and ad-free forever)

If JobProof saves you time and you'd like to help chip in so everyone can install it easily from the **Google Play Store** and **Apple App Store**, every small contribution helps cover those store fees. A direct donation link is being added soon — in the meantime, starring the repo or opening an issue to say you'd like to support makes a huge difference!

---

## Project Docs

- [Changelog](CHANGELOG.md)
- [Contributing](CONTRIBUTING.md)
- [Security & Privacy](SECURITY.md)
- [MIT License](LICENSE)

Found a bug or have an idea that stays simple and offline? [Open an Issue](https://github.com/Avyakta-1/jobproof/issues/new/choose). If JobProof saves you time, a star on GitHub helps others find it!
