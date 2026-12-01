# CareerPilot 2.2.8

Version code: 31

## Share URL validation

- Validate raw URL paths before decoding; reject percent-encoded path separators, backslashes, repeated slashes and dot segments for LinkedIn/Naukri job URLs.
- Keep percent-encoded query values valid when the path is valid.
- Parsing remains local-only. The original user-shared URL is preserved, and no LinkedIn/Naukri page is fetched or redirected.

## Profile input improvements

- Merge mainline full-name, email and phone Autofill hints and Next-keyboard traversal.
- Use the shared multiline Skills input for consistent accessibility and styling.

## SmartRecruiters response validation

- Require an explicit boolean active=true from the documented Posting API response.
- Treat missing or incorrectly typed status as unverifiable; reject inactive postings.
- Continue to verify the requested company and posting identifiers before mapping job details.

## Unchanged safeguards

- Resume/profile data is sent for AI matching only after explicit user consent.
- Public ATS lookup receives only the user-verified posting URL.
- Employer screening answers remain local and editable.
- No third-party credentials, cookies, OTPs, CAPTCHA bypass or automatic employer submission.

## Validation

- Android and backend CI results must pass on the exact candidate commit.
- Physical-device LinkedIn/Naukri Share → Discover → match consent → draft → employer-site handoff and live SmartRecruiters API smoke tests remain manual release gates.
