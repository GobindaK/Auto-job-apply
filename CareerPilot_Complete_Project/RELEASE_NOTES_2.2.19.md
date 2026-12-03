# CareerPilot 2.2.19

Version code: 42

## Accessibility refinement
- Group the active AI match spinner and visible caption into one screen-reader-focusable progress announcement.
- Announce the active job title/company and wait state with a polite live region.
- Mark decorative spinner/caption children as not independently accessible to avoid duplicate TalkBack speech.
- Preserve the visible progress text and single-job matching guard.
- Add unit tests for contextual progress announcements and safe fallbacks.

## Safeguards preserved
- 70% minimum recommendation threshold plus backend recommendation eligibility.
- Explicit consent before sending resume text and job details.
- Original job URLs remain unchanged.
- Employer submission remains user-controlled.
- No OpenAI credential is embedded in Android.

## Verification
- CI is triggered by the commit containing this release. Do not distribute until the exact main commit's Android workflow and APK artifact verification complete.
- Physical-device TalkBack validation remains recommended.
- Debug APK only; production release signing is not configured.
