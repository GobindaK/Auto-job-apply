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
- Exact main commit: `bd21451ff4003f384d361590955505ffeda8c626`.
- Android GitHub Actions run #336 [passed](https://github.com/GobindaK/Auto-job-apply/actions/runs/47036386824): project verification, `testDebugUnitTest`, `assembleDebug`, APK metadata check and artifact upload succeeded on this commit.
- Debug APK artifact ID: `15686211957`; size 12,251,377 bytes; artifact ZIP SHA-256: `19c023da50ff50416d731bf08cf89683f1a56d49316a99adf15f4b1f7f290189`; expires 3 March 2027.
- Physical-device TalkBack and end-to-end Share → OCR → match consent → draft → employer handoff remain manual validation items.
- Debug APK only; production release signing is not configured.
