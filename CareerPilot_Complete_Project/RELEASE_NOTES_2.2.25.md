# CareerPilot 2.2.25

Version code: 48

## Applications metrics accessibility

- Each summary metric is exposed as one TalkBack focus target.
- The spoken label combines the metric caption and value (for example, “Applied today: 3 / 20”).
- The number and caption no longer create separate duplicate announcements.
- Visual layout, application counts and daily tracking limit are unchanged.
- Added unit tests for normalized labels and missing-value fallbacks.

## Preserved behavior

- Original job application URLs remain intact; canonical identity is used only for duplicate detection.
- AI recommendation threshold remains 70%, subject to the existing eligibility policy.
- Resume data is sent for AI matching only after explicit consent.
- Employer submission remains user-controlled.
- Backend OpenAI credentials remain server-side; Android stores only its encrypted backend access token.

## Integration boundaries

LinkedIn's official Job Posting API is restricted to vetted partners and is not a general consumer job-search API. Naukri's official job-seeker documentation describes custom alerts and email notifications; no public consumer job-search API was verified. CareerPilot continues with Android Share, local URL parsing, user-configured alerts, visible Gmail notification previews and user-selected screenshot OCR.

No private-page scraping, credential/OTP collection, cookie extraction or control bypass was added.

## Validation

Do not consider this release verified until the exact PR-head and main-branch GitHub Actions runs pass unit tests, APK assembly, metadata verification and artifact upload. Debug APK only; no Play Store release signing or backend deployment in this change.
