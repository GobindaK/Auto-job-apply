# CareerPilot 2.1.12

Version code: 25

## Profile input improvements

- Reuse the shared multiline input component for the Skills field so it has the same padding, typography, border, focus behavior and multiline keyboard configuration as other long-form fields.
- Expose Android Autofill hints for full name, email address and phone number.
- Set a predictable Next action for the profile contact fields so keyboard navigation follows the visible form order.
- Existing validation remains unchanged; profile fields may remain optional where previously supported.

## Unchanged safeguards

- AI recommendation floor remains fixed at 70%, and the backend recommendation flag is also required.
- Resume text is sent for AI matching only after explicit user consent.
- Original job listing URLs remain distinct from independently verified employer application routes.
- Resume files and profile data remain encrypted locally.
- No LinkedIn/Naukri private-page scraping, credentials, OTPs, cookies, CAPTCHA bypass or automatic employer submission.
- Current backend matching remains local MiniLM/deterministic scoring; no OpenAI key is embedded in Android.

## Validation still required

- Confirm profile Autofill and keyboard traversal on Android 8+ and current Android versions.
- Test multiline skills entry at default and enlarged system font scales.
- Re-run Android unit tests and APK packaging on the exact main commit.
- Physical-device Share → Discover → match consent → application draft → employer-site handoff remains a manual release gate.
- Live SmartRecruiters individual-posting API smoke test remains outstanding for the separate draft ATS feature.
