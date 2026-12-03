# CareerPilot 2.2.17

Version code: 40

## UI improvement
- AI match progress is now scoped to the selected job card.
- The active card displays an accessible indeterminate progress indicator and a concise “Matching…” state.
- Other job cards display “Wait for current match” and expose a clear accessibility state description while the existing single-request guard is active.
- When idle, cards continue to show “Run AI match” or “Refresh AI match” as appropriate.
- Added unit tests for active, blocked and idle match-card state.

## Safeguards preserved
- 70% minimum recommendation threshold plus backend recommendation eligibility.
- Explicit consent before sending resume text and job details.
- Request inputs are frozen and fingerprint-checked before saving a result.
- Original job URLs remain unchanged.
- Employer submission remains user-controlled.
- No OpenAI credential is embedded in Android.

## Verification
- Exact main commit: `38afcfb00f73c83fdd84638205f7a6737f90941e`.
- Android GitHub Actions run #326 [passed](https://github.com/GobindaK/Auto-job-apply/actions/runs/47012806045): unit/build project verification, debug APK assembly, package metadata validation, and artifact upload all succeeded on this commit.
- Debug APK artifact ID: `15675911975`; size 12,250,681 bytes; SHA-256 of artifact ZIP: `c07d78ff16a7cf8186ffc6f1c2f7b156e786fcf88d46a3f124a759b322181ed6`; expires 3 March 2027.
- Backend CI #130 [passed](https://github.com/GobindaK/Auto-job-apply/actions/runs/46953646409) on backend commit `276eabe64d492bc68bdba26341d7cc6d522bb397`; this Android-only change did not modify backend source.
- Render's latest recorded deployment is live on backend commit `276eabe64d492bc68bdba26341d7cc6d522bb397`. Direct health-response probing was unavailable from this environment; deployment status is not a substitute for a successful health response.
- Physical-device TalkBack, network interruption and end-to-end matching checks remain separate validation tasks.
- Debug APK only; production release signing is not configured.
