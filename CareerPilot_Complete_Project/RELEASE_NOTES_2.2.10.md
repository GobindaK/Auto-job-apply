# CareerPilot 2.2.10

Version code: 33

## Application tracker integrity

- Require a second, explicit user confirmation before changing a job to Applied.
- Explain that opening the listing/application page or saving a draft is not submission.
- Store a local user-confirmed marker and timestamp across duplicate job records.
- Label the state as confirmed by the user; do not imply employer receipt or independent verification.
- Re-check the daily Applied tracker limit when the user confirms.

## Responsive accessibility

- Carry forward mainline responsive application metrics: three columns at normal font scale and two columns at 1.3x or larger.
- Use a second row for the More actions control when enlarged system text requires it.
- Allow empty-state guidance to expand without a fixed line cap.
- Keep Gmail notification-preview setup optional and secondary.

## Preserved safety boundaries

- Browser handoff remains ROUTE OPENED · NOT SUBMITTED.
- No automatic application submission, employer form filling, private LinkedIn/Naukri scraping, credentials, cookies, CAPTCHA/OTP bypass, or unauthorized provider access.
- No job-board or employer receives resume/profile data from this tracker confirmation flow.

## Verification

- Android unit tests cover the explicit Applied confirmation policy and responsive metric policy.
- Record the exact Android CI run, APK artifact, checksum and signing type after CI completes.
- Backend source is unchanged by this release; run backend CI as a regression check.
- Physical-device Share → Discover → matching consent → draft → employer-site handoff remains a manual release gate.
