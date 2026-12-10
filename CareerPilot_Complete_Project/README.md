# CareerPilot

Native Android job-search companion built with Java.

## Current features

Current main-branch Android build: **2.2.37** (version code 60). PR #76 adds fail-closed restoration of the pending job ID, Add/Replace mode and job-scoped/global context when Android recreates `MainActivity` while the system screenshot picker is open. The change preserves stable per-job screenshot routing and rejects a job-scoped picker result if its target ID cannot be restored. It does not change the master candidate profile or backend contract. GitHub Actions run [#485](https://github.com/GobindaK/Auto-job-apply/actions/runs/48604646431) passed for exact main commit `a3d6d84b575de7d29bbe4033f0b03bd17792431d`: project verification, unit tests, debug APK assembly, package metadata verification and artifact upload. Artifact [16430989439](https://github.com/GobindaK/Auto-job-apply/actions/runs/48604646431/artifacts/16430989439) is the debug APK archive for that exact commit. Physical-device process-death validation remains outstanding.

- Student-friendly bottom navigation for Discover, Applications, Resume and Profile.
- Native buttons use visible pressed-state ripples; status banners use semantic success, warning, error and informational surfaces, and bottom tabs expose button role and selected state to accessibility services.
- Profile name, email and phone fields expose Android Autofill hints and a predictable Next-keyboard flow; the Skills editor uses the shared multiline input component for consistent accessible editing.
- Search shortcuts for LinkedIn and Naukri using the target role and preferred location, plus skills entered in the profile or detected locally from the uploaded resume. Searches open the official job-board sites; import individual listings with Android Share.
- Import a job by using Android Share from a LinkedIn or Naukri listing. CareerPilot accepts Android `SEND`, `SEND_MULTIPLE` and selected-text `PROCESS_TEXT` payloads, plus explicitly delivered `VIEW` URLs. It combines shared plain text, HTML, subject, ClipData and bounded text streams (text/plain, text/html or text/uri-list only), deduplicates repeated fragments, caps the assembled payload at 128 KiB, and clears the consumed intent to prevent replay after Activity recreation. LinkedIn safety/share wrappers and selected-job `currentJobId` links are interpreted locally with strict HTTPS/domain/path checks; the exact shared URL is retained for opening while a separate normalized identity is used only for duplicate detection. Binary attachments are never read as job text. If the share omits a usable description, the app explains why and offers to open the original listing or edit the missing details. The original URL is retained, and the app never fetches the job-board page.
- When the shared payload contains a clearly labelled external Apply/Careers link, CareerPilot may suggest it as an unverified candidate. The app never fetches or follows it automatically; the user must inspect it and explicitly confirm that it is the official employer application page before it can be saved as the application route.
- Optional Gmail notification-preview import for job-alert emails that visibly contain a supported LinkedIn or Naukri job URL.
- Import a text-based PDF resume and extract its text locally with PDFBox.
- Optional matching through the separate Spring Boot backend, using a local MiniLM semantic model plus deterministic skill, role and experience scoring. The app asks for consent before sending resume text and available job details. Only recommended results scoring at least 70% remain in the Discover shortlist; no OpenAI API key is required. AI results are cleared when the resume, matching-relevant profile preferences, or job details change, and refreshed results are synchronized across duplicate imported/saved job records. The match action stays gated until at least 80 characters of non-URL job description are available.
- Prepare editable application drafts from saved profile fields and resume metadata. The cover-letter starter uses saved experience plus recognized terms found in both the resume text and job description; the user can edit the job-related terms, every application field and the letter before saving. The app can open the original listing or an employer application URL the user has independently verified. Drafts are never submitted automatically.
- Create a job-focused PDF copy locally: a first-page evidence index lists only recognized terms found in both the supplied job description and extracted resume text, plus short verbatim source excerpts. The original PDF pages are retained after the index, and the generated PDF is encrypted at rest. This is keyword overlap, not a proficiency claim or an AI fit score.
- Application tracker with Saved, Reviewing, Applied, Interview, Rejected and Offer statuses; the 20-per-day applied limit is a tracker guard, not an automatic application feature.
- Manual job entry and local persistence.
- Application drafts and browser handoff are user-controlled. CareerPilot does not expose an inactive auto-apply preference or submit external applications; the user reviews and submits on the employer site.

## 2.2.27 scheme-less supported-board share links

- Accept LinkedIn/Naukri job URLs from Android shared text when the scheme is omitted.
- Match a constrained supported-host pattern and normalize the missing scheme to HTTPS before existing local validation.
- Keep local URL validation and duplicate identity separate; no listing fetch, redirect following, scraping or submission.
- Add regression tests for LinkedIn, mobile Naukri and lookalike-domain rejection.
- See [2.2.27 release notes](RELEASE_NOTES_2.2.27.md).

## 2.2.32 accessibility-aware job-card title lines

- Increase visible job-title lines at Android font scale >= 1.3 (4 lines) and >= 2.0 (5 lines); keep 3 at normal scale.
- Preserve a bounded, normalized TalkBack title description and avoid unbounded card height.
- Add regression tests for scale boundaries and invalid values.
- No job records, original application URLs, match threshold, resume consent or handoff behavior changes.
- See [2.2.32 release notes](RELEASE_NOTES_2.2.32.md).

## 2.2.30 accessibility-aware tablet content width

- Keep the centered 840dp content column at normal system text scale on wide windows.
- At Android font scale 1.3x or larger, narrow wide-window content to 720dp to improve reading line length.
- Preserve phone gutters, navigation and all job/application data and workflows.
- Add unit tests for large text, width boundaries and invalid font scales.
- See [2.2.30 release notes](RELEASE_NOTES_2.2.30.md).

## 2.2.28 responsive job-card gutters

- Use 14dp horizontal inset below 360dp, 16dp below 600dp, 20dp below 840dp and 24dp otherwise.
- Keep narrow windows compact and give wider job cards more text/action breathing room.
- Preserve job fields, original URLs, match inputs, draft state and handoff behavior.
- Add unit tests for representative widths and every breakpoint edge.
- See [2.2.28 release notes](RELEASE_NOTES_2.2.28.md).

## 2.2.23 bounded job-description accessibility preview

- Job cards no longer expose an entire potentially very long imported description as a single TalkBack announcement.
- Normalize whitespace and limit the screen-reader preview to a bounded code-point-safe excerpt; the full description remains stored unchanged and editable from the job's More → Edit details action.
- Keep the visible card preview, matching input, saved job content and original application URL unchanged.
- Add tests for short/missing descriptions, long content and supplementary Unicode.
- See [2.2.23 release notes](RELEASE_NOTES_2.2.23.md).

## 2.2.22 compact page headings and clearer Discover actions

- Reduce the extra top inset on the first heading in each screen while retaining larger spacing between section headings.
- Shorten repeated Discover explanations without removing screenshot OCR, Gmail notification previews, board search or Android Share intake.
- Split GitHub Actions unit tests and APK assembly into separate named steps so the test result is visible and auditable.
- Add policy regression coverage for the heading rhythm.

## 2.2.21 compact, accessible job-card titles

- Limit job-card titles to three visual lines so unusually long imported titles do not dominate the Discover and Applications feed.
- Preserve the full normalized title in the accessibility description for ordinary listings; bound pathological titles to 240 Unicode code points.
- Do not modify the saved title, original application URL, job description, matching inputs or application draft.
- Add unit tests for line policy, whitespace, fallback and Unicode-safe bounds.
- See [2.2.21 release notes](RELEASE_NOTES_2.2.21.md).

## 2.2.20 cross-host duplicate identity (merged to main)

- Canonicalize supported LinkedIn and Naukri mobile/regional/www host aliases only for duplicate detection.
- Preserve the exact user-shared URL for display and employer-site handoff.
- Add regression tests that aliases deduplicate while distinct job IDs remain distinct.

## 2.2.19 single-announcement AI match progress

- Treat the active job's spinner and visible progress caption as one screen-reader focusable group.
- Announce the job title/company and wait state once, rather than exposing the spinner and caption as duplicate accessibility nodes.
- Use a polite live region for the transient progress state while preserving the visible caption.
- Add policy tests for the contextual announcement and missing-field fallbacks.

## 2.2.18 contextual job-card accessibility

- Repeated Open, Save, Status, Draft and More controls now announce the relevant job title and company to TalkBack.
- Normalize whitespace and cap contextual labels so imported long/malformed titles cannot create unbounded accessibility strings.
- Keep visible button text compact and unchanged; only the accessibility description gains job context.
- Add policy unit tests for action context, missing fields, whitespace and length bounds.

## 2.2.17 per-job AI matching progress

- Show the spinner and “Matching…” state only on the job currently being matched.
- Other cards explain that matching is busy instead of falsely appearing to be the active request.
- Preserve the existing single-request guard, explicit resume-data consent, frozen request fingerprint and 70% recommendation threshold.
- Add pure policy tests for active, blocked and idle cards.

## 2.2.16 grapheme-safe job-card previews

- Prevent compact job-card previews from splitting common grapheme components: combining marks, variation selectors, emoji modifiers, ZWJ sequences, tag characters and regional-indicator flag pairs.
- Keep previews bounded and presentation-only; the full stored job description remains unchanged.
- Add boundary regression tests. This is a conservative safeguard, not a complete Unicode UAX #29 segmenter.
- See [2.2.16 release notes](RELEASE_NOTES_2.2.16.md).

## 2.2.35 · issue #57 job-scoped screenshots and target profiles

- Candidate contact details and the encrypted master resume remain a single saved profile. Target profiles store only a role name and user-entered skills; no resume copies are created.
- Every imported job receives a stable record ID and retains its original listing URL, screenshot content-URI references, reviewed OCR description and selected target-profile ID/name.
- From that job's More/Edit details actions, users can add or replace screenshots. OCR text is reviewed before commit; add mode appends reviewed text and replace mode replaces that job's screenshot set and text.
- A uniquely clear role/skill match can be suggested. Overlapping or low-confidence target profiles require an explicit choice, persisted for that job. Changing/removing a profile invalidates that job's stale match and application draft.
- OCR failure saves no description or screenshot metadata and offers retry or manual entry. Empty/short text cannot be committed.
- Regression tests cover job A/B isolation, add/replace, failed OCR and profile ambiguity. This feature requires the backend image with the optional `targetSkills` match-request field; redeploy the backend to use selected-profile skill evidence.
- No direct LinkedIn/Naukri API access or scraping is added; screenshot/link import remains explicitly user-shared. Final application submission remains user-controlled.

## 2.2.15 consent-based screenshot OCR

- Discover accepts user-selected multiple PNG/JPEG screenshots through Android Share or the system picker.
- CareerPilot uploads images only after explicit confirmation to its authenticated backend; the backend performs local Tesseract OCR in its container.
- Enforce image count, byte/pixel, text, time and concurrency limits; temporary source/normalized/OCR files are cleaned up.
- Review and edit extracted title, company, URL and description before saving. AI Match remains a separate, consent-gated action.
- This is OCR of user-provided job screenshots, not job-board scraping or direct LinkedIn/Naukri API access. Resume scanned-PDF OCR is still not implemented.
- Physical-device OCR and production service health remain separate verification gates; a merged build alone does not establish live deployment.
- See [2.2.15 release notes](RELEASE_NOTES_2.2.15.md).

## 2.2.12 responsive Discover search actions

- LinkedIn and Naukri search buttons remain compact side-by-side at standard system text sizes.
- At font scale 1.3x and above, the two search actions stack full-width and use explicit labels, improving readability and touch-target layout without removing either provider.
- Shared UI policy and unit tests cover threshold behavior and invalid font scales.
- See [2.2.12 release notes](RELEASE_NOTES_2.2.12.md).

## 2.2.10 explicit applied-status confirmation

- Selecting **Applied** now opens a second confirmation dialog. The user must confirm completing the employer's final Submit action; opening a listing/application page or saving a draft is not enough.
- The tracker stores a local user-confirmation marker and timestamp across duplicate job records. The card labels this as **CONFIRMED BY YOU**; it is not an employer receipt or independently verified submission.
- Cancelling the confirmation leaves the tracker status unchanged. The daily Applied limit is checked again when the confirmation is accepted.
- Carries forward mainline 2.1.14 responsive application metrics (two columns at font scale 1.3x+) and two-row job-card actions for enlarged text. Empty-state guidance is no longer clipped, and Gmail preview setup remains optional.

## 2.2.9 accessible navigation and handoff clarity

- Integrates the mainline 2.1.13 adaptive bottom navigation: normal font scales retain one row; font scale 1.3x and above uses two rows with larger row heights.
- Computes the font-scale policy before setting the navigation orientation, avoiding a stale-state layout on first render.
- Application-route handoff now uses a small, tested policy: an employer URL is selected only after explicit user verification; otherwise the original listing URL is used when safe.
- The tracker labels a successfully opened browser route as **ROUTE OPENED · NOT SUBMITTED**. A failed route displays **ROUTE NOT OPENED · RETRY AVAILABLE** and exposes a retry action in the job menu.
- Opening a browser never marks a job Applied and never claims that an employer received an application.

## 2.2.8 share URL and profile-input hardening

- Rejects percent-encoded path separators, backslashes, repeated slash segments and dot-segment paths before decoding shared LinkedIn/Naukri job URLs. Encoded query values remain supported.
- Preserves local-only LinkedIn wrapper parsing and exact original listing URL storage; no job-board page fetch or redirect following is introduced.
- Merges mainline Skills multiline-field styling and Autofill/keyboard hints for name, email and phone.
- SmartRecruiters public resolution now fails closed unless the response includes an explicit boolean active status; missing or incorrectly typed status is reported as unverifiable.

## 2.2.7 LinkedIn identity continuity

- Uses the latest mainline local-only LinkedIn share parser, including validated `/safety/go` and `/redir/redirect` wrappers and selected-job `currentJobId` URLs.
- Keeps the exact shared URL for opening and stores a separate validated normalized identity only for duplicate detection.
- On upgrade, backfills normalized identities for existing saved and imported supported job URLs. Re-sharing the direct LinkedIn job after an earlier wrapper import now updates the existing record rather than creating a duplicate.
- The migration never fetches or follows a URL and never changes the original listing URL.

## 2.2.5 application-draft stability

- Public ATS question schemas are fingerprinted semantically rather than by raw JSON serialization. Cosmetic whitespace, JSON object-property ordering and provider option ordering do not invalidate a saved draft. Question/field order, required state, field names/types or the allowed option set do invalidate it, because those changes can alter the meaning or validity of a saved answer.

## Job-board integration boundaries

CareerPilot does **not** log in to LinkedIn or Naukri, scrape private pages, bypass CAPTCHAs/OTPs, use session cookies, crawl job-board pages, auto-fill third-party application forms, or submit applications automatically. Apply-link suggestions are derived only from the exact user-shared text/HTML payload. Non-HTTPS links, credentials, local/IP hosts, non-standard ports, known shorteners, unknown redirect wrappers and LinkedIn/Naukri destinations used as employer Apply links are rejected. The only redirect-like exception is a recognized LinkedIn `/safety/go` or `/redir/redirect` share wrapper whose decoded destination is itself a validated HTTPS LinkedIn job URL; parsing is local-only, the original wrapper is retained, and no network request is made. Every remaining candidate is labelled unverified and requires an explicit user confirmation before it becomes an employer route. A user may enter an employer application URL after independently verifying it; otherwise CareerPilot opens the original listing for a user-directed browser handoff.

LinkedIn's User Agreement prohibits scraping and unauthorized automated access. Its API uses OAuth 2.0; the open permissions available to all developers cover basic member profile, email and member sharing, not general job-search listing discovery. Talent integrations such as Recruiter System Connect, Apply Connect and Apply with LinkedIn are partner programs that require approval. See [LinkedIn's API access and partner-program guide](https://learn.microsoft.com/en-us/linkedin/shared/authentication/getting-access), [LinkedIn User Agreement](https://www.linkedin.com/legal/user-agreement) and [LinkedIn API Terms](https://developer.linkedin.com/legal).

As of **2 Dec 2026**, LinkedIn's official Job Posting API documentation says it is not accepting new partnerships and describes an approved partner posting/distribution product—not a consumer job-search endpoint. CareerPilot therefore uses Android Share and official-site search, not a direct LinkedIn jobs API. See [LinkedIn Job Posting API overview](https://learn.microsoft.com/en-us/linkedin/talent/job-postings/api/overview?view=li-lts-2026-03) and [Apply Connect prerequisites](https://learn.microsoft.com/en-us/linkedin/talent/apply-connect/create-apply-connect-jobs?view=li-lts-unversioned).\n\nNaukri's official materials describe custom job alerts and communication preferences; I did not find a public consumer job-search API in the official docs reviewed on **2 Dec 2026**. CareerPilot's supported route is to let the user configure alerts on Naukri and optionally import a job URL that appears in a Gmail notification preview. This is **not** a Naukri OAuth connection, a full Gmail inbox integration, or direct Naukri API access. See [Naukri job-alert guidance](https://www.naukri.com/blog/how-to-get-maximum-value-out-of-naukri-job-alerts/) and [Naukri communication settings](https://www.naukri.com/blog/greater-control-over-communication-from-naukri-com/).

The Android notification listener:
- only handles notifications posted by the Gmail Android app;
- reads the visible notification title/body preview, not the Gmail inbox or full email;
- imports only a supported board URL present in that preview;
- stores the captured job preview and original URL locally;
- requires the user to grant Android Notification Access.

For predictable intake, use Android Share → CareerPilot on the job listing itself.

## 2.1.11 LinkedIn share-link reliability

- Recognize only the known LinkedIn safety/share wrapper paths and selected-job `currentJobId` URLs using local parsing. Nested targets must resolve to a validated HTTPS LinkedIn job path; lookalike domains, unknown wrappers and excessive nesting are rejected.
- Preserve the exact user-shared URL for opening. Store a separate normalized job URL only for duplicate identity, so a wrapper or selected-job search link is not silently replaced in the user's record.
- No LinkedIn/Naukri job page is fetched by this feature; job details still come only from user-shared text/HTML or visible Gmail notification previews.

## 2.1.9 reliability and security updates

- Android now refuses to open a shared content URI as text when the content provider does not explicitly report a supported text MIME type; the generic intent MIME type is not used as a fallback for unknown URI content.
- AI-match and public-ATS HTTP requests do not follow redirects, preventing the encrypted backend bearer token from being forwarded to a redirected host.
- AI-match and public-ATS response bodies are byte-bounded before JSON parsing to avoid unbounded memory use.
- Duplicate public ATS lookups for the same job/URL are suppressed, and a response is discarded if the verified route or lookup URL changed while the request was running.
- Discover, Applications and Resume empty states now use centered icon, heading, concise guidance and a clear next action.
- Bottom-navigation labels use a more readable 12sp size while preserving the four accessible tab destinations.
- Ashby posting IDs are validated against RFC UUID version and variant bits before the public board feed is requested.

## 2.2.4 submission safety

- This release does not show or persist an automatic-submission preference because no approved employer submission adapter is connected. CareerPilot will introduce a real opt-in only alongside an integration that is authorized to submit and a clear per-job, exact-data authorization flow.
- The existing recommendation threshold remains fixed at 70%; there is no separate user-configurable match-score threshold.
- The dormant fail-closed policy helper is not wired to the UI or any network action. A future adapter must require explicit opt-in, an approved integration, a verified employer route, a complete recommended application, a score of at least 70%, and an exact match with the application data the user authorized.
- In the current build, CareerPilot prepares local drafts and the student reviews and submits directly on the employer's website.

## 2.2.2 structured employer-question drafts

- Greenhouse public question metadata can be prepared locally for text, email, phone, single-choice and multi-choice fields. Choice widgets render the provider's bounded option labels as radio buttons or checkboxes; the student must select every answer.
- Choice selections are validated against the current option list, stored in an unambiguous local representation and included in the exact application-draft fingerprint. If the question schema changes, the existing draft is invalidated.
- Required questions with supported local fields and no answer keep the application draft in NEEDS_INFORMATION. Unsupported, hidden and file-upload fields remain for completion directly on the employer site.
- Profile prefill remains restricted to exact full-name, email and phone fields with compatible text widgets. It never guesses work authorization, sponsorship, demographic, eligibility, experience or notice-period answers.
- CareerPilot only prepares and saves local answers. It does not POST answers to an ATS, fill the employer's live form or submit an application.

## Official public ATS job details

After the user independently verifies an employer application URL, the application draft can optionally request public job details from the documented Greenhouse Job Board API, Lever Postings API, Ashby's public Job Postings API or SmartRecruiters' public Posting API. This opt-in sends only that verified job URL to the configured CareerPilot backend; it does not send the resume or profile. The backend accepts only direct published Greenhouse/Lever/Ashby/SmartRecruiters job URLs and calls fixed official API hosts, never the LinkedIn/Naukri page or an arbitrary URL. A safe Apply link found in the shared payload is prefilled into the editable application-route field only as an unverified suggestion; the user must inspect and explicitly confirm it. Bounded Greenhouse question labels, field types and public choices are retained as a preview plus a local editable answer draft, with a server-side character budget; exact standard profile fields may be prefilled only for compatible text inputs, custom eligibility questions remain blank, and answer edits are included in the application-draft fingerprint. CareerPilot never submits the form. For Greenhouse question metadata, the application draft can locally prefill only exact standard profile fields (such as full name, email and phone); custom eligibility questions remain blank, and every answer is editable and included in the local draft fingerprint. Provider responses are checked against the requested posting ID, and ambiguous repeated path separators are rejected.

- Greenhouse: [official Job Board API documentation](https://docs.greenhouse.io/job-board.html)
- Lever: [official Postings API documentation](https://github.com/Lever/postings-api)
- Ashby: [official public Job Postings API documentation](https://developers.ashbyhq.com/docs/public-job-posting-api). Ashby's endpoint returns a board-level list; CareerPilot uses it only after per-job user consent, matches the exact shared posting ID, bounds the response, and does not enumerate or import other roles. The public feed does not expose application-question schemas.

- SmartRecruiters: [official Posting API overview](https://developers.smartrecruiters.com/docs/posting-api), [endpoints](https://developers.smartrecruiters.com/docs/endpoints) and [posting objects](https://developers.smartrecruiters.com/docs/objects). CareerPilot accepts only direct `jobs.smartrecruiters.com` or `careers.smartrecruiters.com` URLs containing a company identifier and numeric posting ID, then calls the fixed public `api.smartrecruiters.com/v1/companies/{company}/postings/{id}` endpoint without credentials. Only published public postings are requested; no API key or OAuth token is supplied, so internal postings are not requested. The response must match both the exact posting ID and company identifier. Only job-description, qualifications and additional-information sections are mapped. The public Posting API does not provide the employer's application screening-question schema; application submission remains user-directed.

## AI backend setup

The Android app requires a deployed HTTPS backend URL and a backend access token. Backend URL validation accepts only public HTTPS base URLs (no credentials, query strings, fragments, non-standard ports, local/IP hosts, or path-traversal segments). Changing the backend URL or access token clears cached AI match results. The token is encrypted at rest on the phone with AndroidX Security Crypto and is not embedded in the APK. The backend uses a local MiniLM model and deterministic scoring, so this version does not call OpenAI and does not require an OpenAI API key. Configure the backend's `CAREERPILOT_APP_TOKEN` as a server-side secret. If an OpenAI provider is introduced later, its API key must be configured only as a backend environment secret and must never be included in the Android app or APK.

The app displays a confirmation before each matching request. The request includes extracted resume text, selected job preferences (target role, preferred location, experience and expected salary), and available job details. Matching runs on the configured backend; the original application URL stays on the phone and is never included in the request. A short preview is not a substitute for a complete job description, so open the original listing and verify requirements before applying.

See [../careerpilot-ai-backend/README.md](../careerpilot-ai-backend/README.md) for backend deployment and environment configuration.

## Build

GitHub Actions builds a debug APK on pushes to `main` that modify the Android project. Open the [Build CareerPilot APK workflow](https://github.com/GobindaK/Auto-job-apply/actions/workflows/android-apk.yml) and download the `CareerPilot-debug-apk` artifact from a successful run.

## Privacy and limitations

- Profile, tracker data, imported job previews, extracted resume text and the backend token are stored in AndroidX EncryptedSharedPreferences. The original PDF is stored as an AES-256-GCM encrypted file in app-private storage.
- To share the original PDF, CareerPilot decrypts a temporary copy into its private cache and grants read access only to the app selected in Android's share sheet. Temporary share copies are cleared on the next app launch.
- On upgrade, CareerPilot migrates existing profile, tracker, imported-job and resume-text preferences into encrypted storage, then clears the old plaintext preferences. An existing plaintext PDF is encrypted on first launch; re-import it if that migration reports an error.
- Resume text, selected job preferences and available job details are sent to the configured backend only after explicit confirmation for an AI match. The original application URL remains local and is not sent to the AI service.
- The AI request payload is snapshotted immediately after the user confirms matching. The app fingerprints the approved resume, profile preferences and job details, then discards a response if any of those inputs change while the request is running. The client independently enforces the 70% recommendation floor even if the backend returns an inconsistent recommendation flag.
- CareerPilot does not fetch LinkedIn or Naukri job pages. Public-page HTML/JSON-LD extraction is not treated as an official integration; only user-initiated Android Share payloads and visible Gmail notification previews are ingested.
- No Gmail OAuth, inbox API access, cloud sync, OCR for scanned resume PDFs, direct LinkedIn/Naukri consumer API connection, official employer apply integration, external form automation, or automatic application submission is implemented. User-selected job screenshots can use the consent-based server OCR flow described above.
- The job-focused PDF export does not rewrite or invent resume statements. It prepends a locally generated evidence index and retains the original PDF pages; unsupported non-ASCII characters may be omitted from the index page, but the original pages are retained.
- The app cannot guarantee that a Gmail notification preview contains the job URL or full description.


## 2.2.11 mainline accessibility merge

- Job-card descriptions preview at word boundaries; the full source text remains unchanged and is exposed to screen readers.
- Feature history now includes current mainline ancestry. Verify exact-commit CI and manual device checks before distribution.
