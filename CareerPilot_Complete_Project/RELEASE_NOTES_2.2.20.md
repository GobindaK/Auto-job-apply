# CareerPilot 2.2.20

Version code: 43

## Share-import duplicate identity
- Normalize mobile and regional LinkedIn/Naukri host aliases to the canonical supported board hostname for duplicate detection.
- Keep the original shared URL unchanged for user display and browser handoff.
- Do not fetch, scrape or follow redirects from LinkedIn/Naukri.
- Add regression tests for www/mobile/regional aliases and distinct job identifiers.

## Safeguards preserved
- Android Share payload is processed locally; original URL remains stored.
- Only canonical identity changes; it does not become an application URL.
- Resume/profile matching remains consent-gated.
- Employer route remains user-verified and user-directed.
- No auto-submission, credentials/cookies, CAPTCHA/OTP bypass or third-party private-page scraping.

## Verification
- Exact-head Android CI and APK artifact are pending for this feature branch.
- Backend code is unchanged; latest main backend CI and Render deployment remain the prior verified baseline.
- Physical-device LinkedIn/Naukri Share and duplicate-import regression checks remain required.
