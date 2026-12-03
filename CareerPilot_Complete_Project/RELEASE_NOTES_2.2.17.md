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
- Android CI is triggered by this main commit. The release is verified only after `testDebugUnitTest`, `assembleDebug`, APK metadata verification and artifact upload pass on this exact commit.
- Physical-device TalkBack, network interruption and end-to-end matching checks remain separate validation tasks.
- Debug APK only; production release signing is not configured.
