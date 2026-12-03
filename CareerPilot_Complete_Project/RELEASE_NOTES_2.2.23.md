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

## Verification

GitHub Actions must pass `testDebugUnitTest`, `assembleDebug`, APK metadata verification and artifact upload on this exact source before merge. APK remains debug-signed until a release-signing setup is provided.
