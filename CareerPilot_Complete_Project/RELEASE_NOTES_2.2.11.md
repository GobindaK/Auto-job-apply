# CareerPilot 2.2.11

Version code: 34

## Mainline synchronization and accessibility

- Merge mainline commit 65ad0d7d0f64a634aa9157bbace3dbf3db611896 into the share-to-application feature ancestry.
- Job-card previews truncate at word boundaries without altering the full stored description.
- Screen readers receive the full description through the card's content description.
- Add unit tests for short/long text, whitespace, null input, long tokens and edge limits.

## Share-to-application safety and behavior

- Local Android Share parsing for LinkedIn/Naukri; preserve exact original shared URL and store a separate normalized identity only for duplicate detection.
- Strict HTTPS/raw-path validation; reject lookalike hosts, encoded separators, malformed paths and unknown redirect wrappers. Never fetch or follow LinkedIn/Naukri pages.
- Public job-detail resolution for Greenhouse, Lever, Ashby and SmartRecruiters uses fixed official API hosts, bounded responses and redirects disabled. The backend receives only the user-verified posting URL, not resume/profile data.
- SmartRecruiters response must match company and posting identity and contain an explicit boolean active=true. No credentials/internal-posting scope are used.
- Resume/cover-letter and ATS question answers remain local editable drafts; contact suggestions are exact-field only, and unknown candidate answers are never fabricated.
- Employer route requires user verification. Browser handoff is not submission; the tracker can be marked Applied only after a second user confirmation that the final employer Submit action was completed. This is user-confirmed, not proof of employer receipt.
- Automatic submission remains unavailable and fail-closed.

## Preserved privacy requirements

- AI recommendation floor remains fixed at 70%, with backend eligibility required.
- Resume data is sent for matching only after explicit user consent.
- Original job URL remains preserved.
- Resume/profile data and backend token remain encrypted locally.
- No passwords, OTPs, cookies, CAPTCHA bypass, private job-board scraping or embedded OpenAI key.
- Current matching uses local MiniLM and deterministic scoring; no OpenAI API call is configured in this release.

## CI evidence

The exact candidate source commit `cac20cdd996c2e5afffdcc8a516bd3e679994bd2` passed:
- Android GitHub Actions run [#46842756048](https://github.com/GobindaK/Auto-job-apply/actions/runs/46842756048): unit tests, debug APK build, package verification and artifact upload.
- Backend GitHub Actions run [#46842756045](https://github.com/GobindaK/Auto-job-apply/actions/runs/46842756045): backend test job and Docker image build.

PR #31 was squash-merged to main as `9d755c0ae3462be32adebf4d4db942fc299927bb`. The merge has the tested candidate tree; a separate push-triggered workflow run for the new squash SHA was not exposed by the connected Actions query.

- APK artifact ID: `15585720130` (12,243,015 bytes)
- GitHub artifact ZIP digest: `sha256:262bad92ffbf26d6f86d3b65a9fe07adb52e810529a1cec5bd7372a3c872e43f`
- Extracted APK SHA-256: `2b4ab746e893b4c64e9b5090d4dd6462295c3045f420cebdd3570b2545597a88`
- Signing: debug; not Play Store release-signed.

## Manual release gates — not yet verified

- Physical Android device: Share → Discover → consent → draft → employer browser handoff.
- Live public SmartRecruiters posting smoke test.
- Render deployment/health check and release signing.

CI success does not imply these manual checks, live API access or deployment.
