# CareerPilot 2.2.26

Version code: 49

## Applications metrics accessibility

- Normalize whitespace in combined TalkBack metric labels, including tabs, line breaks, Unicode em spaces and non-breaking spaces.
- Keep each metric card as one focus target and avoid separate announcements of its numeric value and caption.
- Visual layout and application counts remain unchanged.
- Added regression tests for repeated, leading/trailing and Unicode whitespace.

## Safeguards

- Original job application URLs remain intact; canonical identity is used only for duplicate detection.
- AI recommendation threshold remains 70%, subject to existing eligibility.
- Resume data is sent for matching only after explicit user consent.
- Employer submission remains user-controlled.
- Backend credentials remain server-side; no OpenAI key is bundled in Android.

## Integration boundaries

LinkedIn's official Job Posting API is a vetted partner job-publishing integration, not a consumer job-search API; the official documentation currently says new partnerships are not being accepted. Naukri's official job-seeker materials support custom alerts and notification preferences; no public consumer job-search API was verified. CareerPilot retains Android Share, local URL parsing, user-configured alerts, visible Gmail notification previews and user-selected screenshot OCR.

No private-page scraping, password/OTP collection, cookie extraction, CAPTCHA bypass or automatic submission was added.

## Validation

PR-head CI run #368 passed `testDebugUnitTest`, `assembleDebug`, APK metadata verification and artifact upload for exact head `a90919fa8ed8ec6e51f0b2d3a41f858d717f254a`; artifact #15809517222 (ZIP SHA-256 `31b341490a337ca7dff7314291fb947730afebaf605a7947fafac178feb05eea`). Squash-merged to main as `8a43cdc803fedf0ebe71e41b96f02e7ceb700019`. Main push CI run #369 was queued/in progress when this note was updated. Debug APK only; no Play Store release signing or backend deployment in this change.
