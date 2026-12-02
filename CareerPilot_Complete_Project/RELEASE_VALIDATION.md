# CareerPilot release validation checklist

This checklist separates automated CI evidence from checks that require a real Android device or a reachable provider API. Do not mark a manual item complete based only on a unit test or APK build.

## Release candidate

- [ ] Record the exact Git commit and Android version name/code.
- [ ] Confirm Android CI ran against that exact commit.
- [ ] Confirm `testDebugUnitTest`, `assembleDebug`, APK package metadata verification and artifact upload all passed.
- [ ] Download the APK from the recorded workflow run and calculate its SHA-256.
- [ ] Confirm the package is `com.careerpilot.app`; record whether the APK is debug- or release-signed.
- [ ] Confirm the backend deployment commit separately. A Docker build is not a deployment.

## 2.1.10 UI-feedback verification

- [ ] Verify tonal and primary buttons show a pressed ripple without reducing the 48dp minimum touch target.
- [ ] Verify the four bottom-navigation items announce their tab label and selected state with TalkBack and keyboard focus.
- [ ] Verify success, warning, error and informational status banners use matching low-contrast surfaces and remain announced as live status updates.
- [ ] Verify the disabled “Saved” action is visually distinct and cannot be activated.

## Install, upgrade and encrypted storage

- [ ] Install on a clean Android 8.0+ device/emulator.
- [ ] Upgrade over the previous installed build with the same signing key; verify local jobs, profile and resume remain available.
- [ ] Verify encrypted preferences open successfully after process death and device restart.
- [ ] Verify a storage/key failure fails closed and never falls back to plaintext preferences.
- [ ] Verify a legacy unencrypted resume is migrated before it can be shared; the old file is retained if encryption or path persistence fails.
- [ ] Verify temporary decrypted share files are removed on the next app start.

## Discover and Android Share

Test from the official LinkedIn and Naukri Android apps where available. Do not sign in through CareerPilot or automate either website.

- [ ] Share a full job listing with `SEND` and `text/plain`.
- [ ] Share selected text with `PROCESS_TEXT`.
- [ ] Share a URL-only listing and confirm the original URL is retained and the app asks for missing details rather than fetching the job-board page.
- [ ] Share a LinkedIn `/safety/go` URL whose `url` parameter points to a valid LinkedIn job; confirm parsing is local-only, the wrapper URL remains stored, and the normalized identity is separate.
- [ ] Share a LinkedIn `/jobs/search/?currentJobId=...` URL; confirm the selected job is recognized while the exact shared search URL remains stored.
- [ ] Share an unknown wrapper or a LinkedIn safety URL pointing to a lookalike domain; confirm it is rejected without a network request.
- [ ] Share LinkedIn/Naukri URLs with percent-encoded path separators, backslashes, repeated slashes or dot segments; confirm they are rejected locally while valid percent-encoded query values remain accepted.
- [ ] Upgrade from a build with an existing LinkedIn wrapper job; confirm the identity migration leaves the original URL unchanged and re-sharing the direct job updates the existing record without creating a duplicate.
- [ ] Test `SEND_MULTIPLE`, repeated ClipData items, HTML and text URI streams.
- [ ] Share an unknown/binary content URI while the outer intent claims text; confirm the provider content is not opened as job text.
- [ ] Confirm duplicate imports are merged without replacing the original listing URL.
- [ ] Confirm a short preview (<80 meaningful non-URL description characters) cannot start AI matching.
- [ ] Confirm the user can edit the description before matching.
- [ ] Confirm search shortcuts open the official LinkedIn/Naukri websites and do not imply an API connection.
- [ ] If Gmail notification previews are enabled, verify only the visible Gmail notification preview is read; no inbox/full-message access is requested.

## AI matching and consent

- [ ] Cancel the consent prompt and confirm no resume text or profile matching data is sent.
- [ ] Accept consent and verify the request contains only the disclosed matching fields; the original application URL is absent.
- [ ] Verify score 69 is not recommended, score 70 can be recommended only when the backend flag is true, and a false backend recommendation flag is rejected at any score.
- [ ] Change the resume, matching profile, job description, backend URL or backend token while a request is pending; confirm the stale response is discarded.
- [ ] Confirm cached matches synchronize across Discover and Applications duplicates and are invalidated when their source data changes.
- [ ] Confirm the backend token is encrypted on device and is not present in source, logs or APK resources.
- [ ] Confirm no OpenAI key is present in the APK. If an OpenAI provider is added later, verify the key exists only as a server-side secret.

## Applications and drafts

- [ ] Save a Discover job and verify it appears once in Applications.
- [ ] Change status among Saved, Reviewing, Applied, Interview, Rejected and Offer; verify duplicate records stay synchronized.
- [ ] Select Applied and cancel the second confirmation; verify the status remains unchanged.
- [ ] Confirm Applied only after completing the employer's final Submit action; verify the tracker labels it as user-confirmed, not employer-verified, and duplicate records share the same confirmation timestamp.
- [ ] Verify opening an application route or saving a draft never changes the tracker to Applied.
- [ ] Verify the 20-per-day Applied tracker limit and that moving away from Applied clears the applied date.
- [ ] Prepare, edit, save, close and reopen a draft; verify user edits persist.
- [ ] Change job/profile/resume/question-schema data and verify affected drafts become REVIEW_REQUIRED.
- [ ] Verify required supported Greenhouse text/contact/choice answers remain NEEDS_INFORMATION until the student supplies them.
- [ ] Verify choice answers are restricted to the current provider option list and are included in the draft fingerprint.
- [ ] Re-fetch an equivalent question schema with reordered JSON properties or choice options and confirm the saved draft remains valid; change required state, question/field order, field name/type or allowed options and confirm it is invalidated.
- [ ] Verify unsupported, hidden and file-upload questions remain for completion on the employer website.
- [ ] Verify the original listing URL remains unchanged when a separate employer route is entered.
- [ ] Verify an employer route is not used until the student explicitly confirms it.
- [ ] Open a route and confirm the tracker shows ROUTE OPENED · NOT SUBMITTED and does not mark the job Applied.
- [ ] Simulate no browser handler; confirm ROUTE NOT OPENED · RETRY AVAILABLE, a clear failure reason and a working retry action.

## Resume

- [ ] Import a text-based PDF and verify extraction happens locally.
- [ ] Import a replacement PDF; verify the previous valid resume remains if the new import fails.
- [ ] Confirm the stored original PDF is encrypted at rest.
- [ ] Preview extracted text and share the original PDF through Android's chooser.
- [ ] Generate a job-focused PDF and verify it is encrypted at rest and clearly distinguishes keyword overlap from a proficiency claim.
- [ ] Test a scanned/image-only PDF and confirm the app reports that no usable text was extracted; do not claim OCR support until it exists.

## Profile

- [ ] Verify full-name, email and phone Autofill hints and Next-keyboard traversal; verify Skills uses the shared multiline input component at default and enlarged font scales.
- [ ] Save with optional fields blank.
- [ ] Test valid and invalid email, international phone, non-negative experience/CTC and whole-day notice period values.
- [ ] Verify correcting a field clears its prior validation error on the next save attempt.
- [ ] Verify backend URL validation rejects HTTP, credentials, query/fragment, local/IP hosts, non-standard ports and path traversal.
- [ ] Verify changing or forgetting the backend token invalidates cached AI results.
- [ ] Confirm there is no non-functional auto-apply toggle or user-configurable replacement for the fixed 70% recommendation floor.

## Authorized public ATS lookup

For each provider, use a current public posting URL that the user has independently verified. The lookup must be explicitly enabled for that job.

- [ ] Greenhouse: resolve one published posting; verify the response ID matches the requested posting.
- [ ] Lever: resolve one published posting; verify the response ID matches the requested posting.
- [ ] Ashby: verify exact board + posting UUID matching and bounded board-feed handling; do not import unrelated jobs.
- [ ] SmartRecruiters: resolve one published posting using the documented unauthenticated public Posting API; verify exact company identifier, posting ID/UUID and active status.
- [ ] Verify the backend receives only the user-verified job URL for ATS lookup, not resume/profile/answer data.
- [ ] Verify fixed official provider hosts, HTTPS, redirects disabled, timeouts and response-size limits.
- [ ] Verify 401/404/429/provider errors produce a recoverable UI state and do not overwrite the original job data.
- [ ] Confirm ATS lookup does not fill or submit an employer form.

## Accessibility and visual QA

- [ ] Navigate all four tabs with TalkBack; verify selected tab, headings, job title, source, match score, status and More action are announced meaningfully.
- [ ] Test Android font/display scaling at default, 1.3x and 2.0x; confirm empty-state copy, cards and form labels are not clipped.
- [ ] At font scale 1.3x and above, verify bottom navigation switches to two rows, all four destinations remain visible, and the selected tab is announced; test 2.0x and 3.0x.
- [ ] Verify all interactive controls have at least 48dp touch targets and visible focus/pressed/disabled states.
- [ ] Verify text/background contrast in light mode and any supported dark mode.
- [ ] Test Discover, Applications and Resume empty states.
- [ ] Test loading, offline, timeout, backend-auth failure, malformed response and retry states.
- [ ] Check keyboard navigation and that dialog forms can scroll without hiding Save/Cancel actions.
- [ ] Test narrow screens and landscape; confirm cards, metrics, bottom navigation and long job titles do not overlap.

## Evidence and sign-off

For each manual test, record device model, Android version, app version/commit, test date, result and a short redacted note. Do not attach resumes, access tokens, OTPs, cookies, private job-board content or unredacted personal data to CI logs or issue comments.

A release is not fully validated until the live public ATS smoke tests and physical-device Share → Discover → match consent → draft → employer-site handoff tests are complete.

## 2.2.11 job-card accessibility regression

- [ ] Confirm visual previews truncate at word boundaries at 240 characters.
- [ ] Confirm original description remains unchanged in stored job data and editor.
- [ ] Confirm TalkBack reads the full description from the card content description.
- [ ] Run `JobCardTextPolicyTest` on the exact release commit.
