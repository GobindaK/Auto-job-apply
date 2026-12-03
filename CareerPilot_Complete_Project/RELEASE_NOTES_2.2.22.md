# CareerPilot 2.2.22

## Calmer page hierarchy and clearer Discover

- Reduce the excessive gap above the first heading on Discover, Applications, Resume and Profile; keep section headings separated for a clear hierarchy.
- Shorten repeated Discover helper copy while preserving screenshot OCR review, optional Gmail notification previews, official-site search shortcuts, and Android Share job intake.
- Add a pure UI spacing policy and unit test for first-section versus subsequent-section headings.
- Separate `testDebugUnitTest` and `assembleDebug` into distinct GitHub Actions steps so CI reports test and APK build results independently.
- Preserve original listing URLs, duplicate identity, 70% recommendation floor, explicit resume consent, encrypted local data and user-controlled employer handoff.

## Verification

This release's exact main-branch CI run and artifact checksum will be appended after GitHub Actions completes. The APK remains debug-signed unless a release signing configuration is explicitly set up.
