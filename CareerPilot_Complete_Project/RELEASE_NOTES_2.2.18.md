# CareerPilot 2.2.18

Version code: 41

## Accessibility refinement
- Keep visible job-card buttons compact while giving TalkBack contextual descriptions.
- Open, Save, Already saved, Status, Draft and More actions identify the job title and company.
- Normalize whitespace and bound accessibility context for imported job text.
- Add pure unit tests for contextual labels, empty fallbacks and bounded strings.

## Safeguards preserved
- 70% minimum recommendation threshold plus backend recommendation eligibility.
- Explicit consent before sending resume text and job details.
- Original job URLs remain unchanged.
- Employer submission remains user-controlled.
- No OpenAI credential is embedded in Android.

## Verification
- CI is expected to run on the exact main commit containing this release.
- Physical-device TalkBack and end-to-end Share → OCR → match consent → draft → employer handoff remain manual validation items.
- Debug APK only; production release signing is not configured.
