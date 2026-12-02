# CareerPilot

Native Android job-search companion built with Java.

## Current features

Candidate build: **2.1.16** (version code 29; job-card descriptions use word-boundary previews while screen readers receive the full description). Verify the exact commit's Android CI before distributing; the APK is debug-signed.

- Student-friendly bottom navigation for Discover, Applications, Resume and Profile.
- Native controls use consistent pressed-state ripple feedback; status banners use semantic success, warning, error and neutral surfaces, and bottom tabs expose selected state to accessibility services.
- Profile name, email and phone fields expose Android Autofill hints and a predictable Next-keyboard flow; the skills editor uses the same accessible multiline field component as other long-form inputs.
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

## Job-board integration boundaries

CareerPilot does **not** log in to LinkedIn or Naukri, scrape private pages, bypass CAPTCHAs/OTPs, use session cookies, crawl job-board pages, auto-fill third-party application forms, or submit applications automatically. Apply-link suggestions are derived only from the exact user-shared text/HTML payload. Non-HTTPS links, credentials, local/IP hosts, non-standard ports, known shorteners, unknown redirect wrappers and LinkedIn/Naukri destinations used as employer Apply links are rejected. The only redirect-like exception is a recognized LinkedIn `/safety/go` or `/redir/redirect` share wrapper whose decoded destination is itself a validated HTTPS LinkedIn job URL; parsing is local-only, the original wrapper is retained, and no network request is made. Every remaining candidate is labelled unverified and requires an explicit user confirmation before it becomes an employer route. A user may enter an employer application URL after independently verifying it; otherwise CareerPilot opens the original listing for a user-directed browser handoff.

LinkedIn's User Agreement prohibits scraping and unauthorized automated access. Its API uses OAuth 2.0; the open permissions available to all developers cover basic member profile, email and member sharing, not general job-search listing discovery. Talent integrations such as Recruiter System Connect, Apply Connect and Apply with LinkedIn are partner programs that require approval. See [LinkedIn's API access and partner-program guide](https://learn.microsoft.com/en-us/linkedin/shared/authentication/getting-access), [LinkedIn User Agreement](https://www.linkedin.com/legal/user-agreement) and [LinkedIn API Terms](https://developer.linkedin.com/legal).

Naukri provides user-configured job alerts and communication preferences. CareerPilot's current supported route is to let the user configure those alerts on Naukri and optionally import a job URL that appears in a Gmail notification preview. This is **not** a Naukri OAuth connection, a full Gmail inbox integration, or a public Naukri job-search API. See [Naukri job-alert guidance](https://www.naukri.com/blog/how-to-get-maximum-value-out-of-naukri-job-alerts/) and [Naukri communication settings](https://www.naukri.com/blog/greater-control-over-communication-from-naukri-com/).

The Android notification listener:
- only handles notifications posted by the Gmail Android app;
- reads the visible notification title/body preview, not the Gmail inbox or full email;
- imports only a supported board URL present in that preview;
- stores the captured job preview and original URL locally;
- requires the user to grant Android Notification Access.

For predictable intake, use Android Share → CareerPilot on the job listing itself.


## 2.1.15 clearer screen hierarchy

- Replace repeated explanatory cards with compact helper text where the copy is secondary, reducing visual weight and vertical scrolling without hiding setup, privacy or handoff guidance.
- Keep primary actions, warnings, empty-state actions and consent prompts as prominent controls.
- Preserve the four core destinations, original listing URLs, local resume handling, and user-reviewed employer handoff.
- This is a copy-density and hierarchy refinement; it is not a full Material 3 redesign.

## 2.1.14 responsive layout and clearer Discover actions

- Calculates the system font-scale layout before setting bottom-navigation orientation, so the first render uses the correct one-row or two-row layout.
- Uses two-column application metrics and a two-row job-card action layout when system text is enlarged; normal font sizes keep the compact three-column metrics and single-row actions.
- Removes the fixed four-line cap from empty-state descriptions so accessibility font scaling does not silently clip guidance.
- Demotes Gmail notification-preview setup to an optional secondary action; CareerPilot continues to read only visible Gmail notification previews, never the inbox.
- Adds unit coverage for the responsive application-metric column policy.
- This is a focused responsive/accessibility refinement, not a full Material 3 redesign.
## 2.1.13 accessible navigation at enlarged font scales

- Keeps the familiar four-tab single-row navigation at normal system font sizes.
- At font scale 1.3x and above, switches to a two-row, two-column icon-and-label layout so Discover, Applications, Resume and Profile remain readable and tappable.
- Grows row height for larger font settings and preserves selected-tab announcements, focus, ripple feedback and all four destinations.
- Adds unit coverage for the layout threshold, row sizing and invalid font-scale fallback.
- This is a focused accessibility improvement, not a full Material 3 redesign.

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

## Official public ATS job details

After the user independently verifies an employer application URL, the application draft can optionally request public job details from the documented Greenhouse Job Board API, Lever Postings API or Ashby's public Job Postings API. This opt-in sends only that verified job URL to the configured CareerPilot backend; it does not send the resume or profile. The backend accepts only direct published Greenhouse/Lever/Ashby job URLs and calls fixed official API hosts, never the LinkedIn/Naukri page or an arbitrary URL. A safe Apply link found in the shared payload is prefilled into the editable application-route field only as an unverified suggestion; the user must inspect and explicitly confirm it. Bounded Greenhouse question labels, field types and public choices are retained in the application draft as a preview only, with a server-side character budget; CareerPilot never generates answers or submits the form. Provider responses are checked against the requested posting ID, and ambiguous repeated path separators are rejected.

- Greenhouse: [official Job Board API documentation](https://docs.greenhouse.io/job-board.html)
- Lever: [official Postings API documentation](https://github.com/Lever/postings-api)
- Ashby: [official public Job Postings API documentation](https://developers.ashbyhq.com/docs/public-job-posting-api). Ashby's endpoint returns a board-level list; CareerPilot uses it only after per-job user consent, matches the exact shared posting ID, bounds the response, and does not enumerate or import other roles. The public feed does not expose application-question schemas.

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
- No Gmail OAuth, inbox API access, cloud sync, OCR for scanned PDFs, direct LinkedIn/Naukri API connection, official employer apply integration, external form automation, or automatic application submission is implemented.
- The job-focused PDF export does not rewrite or invent resume statements. It prepends a locally generated evidence index and retains the original PDF pages; unsupported non-ASCII characters may be omitted from the index page, but the original pages are retained.
- The app cannot guarantee that a Gmail notification preview contains the job URL or full description.
