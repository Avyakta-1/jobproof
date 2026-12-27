# Contributing to JobProof

Thanks for helping make **JobProof** better! We keep the app **free, offline, private, and calm** — no ads, no accounts, no bloat.

## Before You Open a PR

1. **Keep it offline:** Do not add `INTERNET` permission or third-party analytics/ad SDKs.
2. **Respect simplicity:** Prefer clean, fast, focused workflows over crowded screens.
3. **Verify your build:**
   ```bash
   export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
   ./gradlew testDebugUnitTest assembleDebug
   ```

## Good First Contributions

- Bug fixes on specific Android OEM cameras or PDF viewers.
- Additional built-in trade checklist templates.
- Accessibility improvements (TalkBack labels, larger font scaling).
- Localization / translations.

## Reporting Issues

Open a GitHub Issue with your Android version, phone model, JobProof version, and a screenshot if it's a visual bug.
