# CareerPilot

Native Android job-search companion built with Java.

## Current features

- Student-friendly bottom navigation for Discover, Applications, Resume and Profile.
- Search shortcuts for LinkedIn and Naukri using the target role and preferred location, plus skills entered in the profile or detected locally from the uploaded resume. Searches open the official job-board sites; import individual listings with Android Share.
- Import a job by using Android Share from a LinkedIn or Naukri listing. CareerPilot parses shared text/HTML/URI data, preserves the original URL, merges duplicate shares and asks the configured backend to resolve only publicly accessible job-page metadata. If the board requires login or renders details dynamically, the app shows a retry/fallback message and lets the user share visible text or paste the description.
- Optional Gmail notification-preview import for job-alert emails that visibly contain a supported LinkedIn or Naukri job URL.
- Import a text-based PDF resume and extract its text locally with PDFBox.
- Optional matching through the separate Spring Boot backend, using a local MiniLM semantic model plus deterministic skill, role and experience scoring. The app asks for consent before sending resume text and available job details. Only recommended results scoring at least 70% remain in the Discover shortlist; no OpenAI API key is required.
- Editable application drafts populated from the saved profile and job facts, with a conservative cover-letter starter, required-field warnings, and an exact-data fingerprint that includes the current resume version. Drafts are stored locally in encrypted preferences.
- Manual job entry and local persistence.

## Job-board integration boundaries

CareerPilot does **not** log in to LinkedIn or Naukri, scrape private pages, bypass CAPTCHAs/OTPs, use session cookies, or submit applications through browser automation. It can prepare a local draft and open the original listing for user-directed browser handoff.

LinkedIn's User Agreement prohibits scraping and unauthorized automated access. Its API uses OAuth 2.0; the open permissions available to all developers cover basic member profile, email and member sharing, not general job-search listing discovery. Talent integrations such as Recruiter System Connect, Apply Connect and Apply with LinkedIn are partner programs that require approval. See [LinkedIn's API access and partner-program guide](https://learn.microsoft.com/en-us/linkedin/shared/authentication/getting-access), [LinkedIn User Agreement](https://www.linkedin.com/legal/user-agreement) and [LinkedIn API Terms](https://developer.linkedin.com/legal).

Naukri provides user-configured job alerts and communication preferences. CareerPilot's current supported route is to let the user configure those alerts on Naukri and optionally import a job URL that appears in a Gmail notification preview. This is **not** a Naukri OAuth connection, a full Gmail inbox integration, or a public Naukri job-search API. See [Naukri job-alert guidance](https://www.naukri.com/blog/how-to-get-maximum-value-out-of-naukri-job-alerts/) and [Naukri communication settings](https://www.naukri.com/blog/greater-control-over-communication-from-naukri-com/).

The Android notification listener:
- only handles notifications posted by the Gmail Android app;
- reads the visible notification title/body preview, not the Gmail inbox or full email;
- imports only a supported board URL present in that preview;
- stores the captured job preview and original URL locally;
- requires the user to grant Android Notification Access.

For predictable intake, use Android Share → CareerPilot on the job listing itself.

## AI backend setup

The Android app uses a deployed HTTPS backend URL and a backend access token. The token is encrypted at rest on the phone with AndroidX Security Crypto and is not embedded in the APK. The backend uses a local MiniLM model and deterministic scoring, so no OpenAI API key or third-party inference credential is required. Configure the backend's `CAREERPILOT_APP_TOKEN` as a server-side secret. Public job resolution sends only the shared job URL to the backend; it does not send the resume or saved profile.

The app displays a separate confirmation before each AI matching request. That request includes extracted resume text, selected job preferences (target role, preferred location, experience and expected salary), and available job details; it does not include the original listing URL. The public resolver request contains only that URL. A short preview is not a substitute for a complete job description, so open the original listing and verify requirements before applying.

See [../careerpilot-ai-backend/README.md](../careerpilot-ai-backend/README.md) for backend deployment and environment configuration.

## Build

GitHub Actions builds a debug APK on pushes to `main` that modify the Android project. Open the [Build CareerPilot APK workflow](https://github.com/GobindaK/Auto-job-apply/actions/workflows/android-apk.yml) and download the `CareerPilot-debug-apk` artifact from a successful run.

## Privacy and limitations

- Profile, tracker data, imported job previews, extracted resume text and the backend token are stored in AndroidX EncryptedSharedPreferences. The original PDF is stored as an AES-256-GCM encrypted file in app-private storage.
- To share the original PDF, CareerPilot decrypts a temporary copy into its private cache and grants read access only to the app selected in Android's share sheet. Temporary share copies are cleared on the next app launch.
- On upgrade, CareerPilot migrates existing profile, tracker, imported-job and resume-text preferences into encrypted storage, then clears the old plaintext preferences. An existing plaintext PDF is encrypted on first launch; re-import it if that migration reports an error.
- Resume text, selected job preferences and available job details are sent to the configured backend only after explicit confirmation for an AI match. The public listing URL is sent separately to the configured backend only for public-page metadata resolution.
- The application policy is off by default and can be opted into for future verified official integrations, with a configurable minimum AI score. Every job still requires authorization bound to the exact job and draft fingerprint. No official LinkedIn/Naukri application-submission integration is currently available, so auto-submit is always blocked and the app opens the original listing for manual review/submission.
- No Gmail OAuth, inbox API access, cloud sync, OCR for scanned PDFs, direct LinkedIn/Naukri API connection, tailored PDF resume export, or automatic application submission is implemented.
- The app cannot guarantee that a Gmail notification preview contains the job URL or full description.
