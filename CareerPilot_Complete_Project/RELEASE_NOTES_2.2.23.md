# CareerPilot 2.2.23

Version code: 46

## Bounded job-description accessibility preview

- A job card's description TextView previously exposed the entire imported description as its content description, potentially producing a multi-thousand-character TalkBack announcement.
- The card now exposes a normalized, bounded preview (520 code points maximum before the short explanatory suffix).
- The full stored description is unchanged and remains available from More → Edit details.
- Visible card copy, original application URL, duplicate identity, matching request, 70% recommendation floor, explicit resume consent and application flow are unchanged.
- Added unit tests for whitespace normalization, missing text, long descriptions and supplementary Unicode.

## Integration boundary

No LinkedIn or Naukri page retrieval was added. Android Share, local validated URL parsing, user-configured job alerts and visible Gmail notification previews remain the supported paths. No passwords, OTPs, cookies, scraping or bypasses are used.

## Verified pull-request CI and merge

- Exact tested PR head: `e2adc9b924fef030c515f83a913bb4050d491bf0`
- GitHub Actions run #353: [successful exact-head build](https://github.com/GobindaK/Auto-job-apply/actions/runs/47217981007)
- `testDebugUnitTest`: passed; `assembleDebug`: passed; APK metadata verification and artifact upload: passed.
- Artifact ID: 15778974796; size: 12,251,859 bytes.
- Artifact ZIP SHA-256: `1919a9a26bf0c75c25aa6d5af9bd313ae167e64ed1aa2f0369b4066169d640a2`
- Squash merge to `main`: `6472c77030ccc9e79f9440ae3e324eaf9fdea436`
- Package: `com.careerpilot.app`, version 2.2.23, version code 46.
- APK is debug-signed, not Play Store release-signed.
- Latest main-branch push run #358 on `ecc6889fc5672a90ffa85c76a2b2892511420726` (README release-link correction): `testDebugUnitTest`, `assembleDebug`, APK metadata verification, artifact upload and commit-status publication all completed successfully on 3 Dec 2026.
- Latest main artifact ID: 15780253753; size: 12,251,860 bytes; artifact ZIP SHA-256: `3b2449fa6db1113d4352de617cced97cb84ae32b9a6ea339ca019a1fc951ab0e`.
