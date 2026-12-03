# CareerPilot 2.2.20

Version code: 43

## Share-import duplicate identity
- Normalize supported LinkedIn and Naukri mobile/regional/www host aliases to the canonical board hostname for duplicate detection only.
- Preserve the exact user-shared URL for display and employer browser handoff.
- Do not fetch, scrape or follow redirects from LinkedIn/Naukri.
- Regression tests cover supported host aliases and distinct job identifiers.

## Safeguards preserved
- Android Share payload is processed locally; the original URL remains stored.
- Canonical identity is not substituted for the application URL.
- Resume/profile matching remains consent-gated.
- Employer route remains user-verified and user-directed.
- No auto-submission, credentials/cookies, CAPTCHA/OTP bypass or private-page scraping.

## CI evidence
- PR #38 exact source head `90e13a500811316c4d817035e6fe26694c127c0b` passed GitHub Actions run [#341](https://github.com/GobindaK/Auto-job-apply/actions/runs/47096912214) on PR merge ref `0631c19dec4fa74d07f4ed7f5bed05f3eb8e5519`.
- `gradle testDebugUnitTest assembleDebug` completed successfully; APK metadata verified as `com.careerpilot.app`, version 2.2.20, code 43.
- Artifact #15711419966; ZIP SHA-256 `f1d99a75c306367447b92e1dc9d92bc3c8a608312415e1917286b49f3d59ebaf`.
- PR #38 merged to main as `15e77dc70cc0a8708a8c605a91414a6db9334add`. Post-merge main CI is not yet recorded.

## Remaining validation
- Backend source unchanged; no deployment performed for this release.
- Physical-device LinkedIn/Naukri Share and duplicate-import testing remains a release gate.
- APK is debug-signed, not Play Store release-signed.
