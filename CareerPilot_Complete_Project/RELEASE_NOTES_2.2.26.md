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

Do not merge until exact PR-head GitHub Actions completes unit tests, APK assembly, metadata verification and artifact upload. Debug APK only; no Play Store release signing or backend deployment in this change.
