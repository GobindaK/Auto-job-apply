# CareerPilot 2.2.24

Version code: 47

## Responsive Applications metrics

- The Applications summary now uses two columns on phone-sized windows instead of squeezing three compact metric cards across the screen.
- Three columns remain available on wide windows (560 dp or wider) when system text scale is below 1.3.
- Large text settings always use two columns, including on wide screens.
- Applied-today, interview and offer counts and the daily tracker limit are unchanged.
- Added policy tests for phone, wide-window, large-text and invalid-scale cases.

## Preserved behavior

- Original application URL is retained; canonical identity is used only for duplicate detection.
- AI recommendation floor remains 70%, subject to the existing eligibility policy.
- Resume data is sent for AI matching only after explicit user consent.
- Backend credentials remain server-side; the Android client stores only its authenticated backend access token in encrypted preferences.
- Employer submission remains user-controlled.

## Authorized job-board paths

CareerPilot uses Android Share, local URL parsing, user-configured Naukri job alerts, visible Gmail notification previews and user-selected screenshot OCR. No private-page scraping, password/OTP collection, cookie extraction or control bypass was introduced.

LinkedIn's official Job Posting API is partner-restricted and currently not accepting new partnerships; it is a job-publishing integration rather than a general job-search API. Naukri's official job-seeker materials document custom job alerts and email notifications, not a public consumer job-search API.

## Validation status

This release was committed to main and GitHub Actions was triggered. Do not treat it as verified until the exact main-branch run completes testDebugUnitTest, assembleDebug, APK metadata verification and artifact upload successfully.

The APK is debug-signed, not Play Store release-signed. No backend deployment was performed.
