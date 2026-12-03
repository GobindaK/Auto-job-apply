# CareerPilot 2.2.22

## Calmer page hierarchy and clearer Discover

- Reduce the excessive gap above the first heading on Discover, Applications, Resume and Profile; keep section headings separated for a clear hierarchy.
- Shorten repeated Discover helper copy while preserving screenshot OCR review, optional Gmail notification previews, official-site search shortcuts, and Android Share job intake.
- Add a pure UI spacing policy and unit test for first-section versus subsequent-section headings.
- Separate `testDebugUnitTest` and `assembleDebug` into distinct GitHub Actions steps so CI reports test and APK build results independently.
- Preserve original listing URLs, duplicate identity, 70% recommendation floor, explicit resume consent, encrypted local data and user-controlled employer handoff.

## Verified main-branch CI

- Commit: `1287af0b435126c6fe3b661ea25b854e95a8c236`
- GitHub Actions run #350: [successful run](https://github.com/GobindaK/Auto-job-apply/actions/runs/47185183308)
- `testDebugUnitTest`: passed in its own named step.
- `assembleDebug`: passed.
- APK package metadata verification and artifact upload: passed.
- Artifact ID: 15763239475; size: 12,251,638 bytes.
- Artifact ZIP SHA-256: `9307c391a2a35bdf0a075c2148d3116e853dde151c9673260a96954dca56b862`.
- Package: `com.careerpilot.app`, version 2.2.22, version code 45.
- APK is debug-signed, not Play Store release-signed.
