# CareerPilot

Native Android job-search companion built with Java.

## Current features

- Student-friendly bottom navigation for Discover, Applications, Resume and Profile.
- Search shortcuts for LinkedIn and Naukri using the role, skills and preferred location saved in the profile.
- Import a job by using Android Share from a LinkedIn or Naukri listing. CareerPilot keeps the original URL.
- Optional Gmail notification-preview import for job-alert emails that visibly contain a supported LinkedIn or Naukri job URL.
- Import a text-based PDF resume and extract its text locally with PDFBox.
- Optional AI matching through the separate Spring Boot backend. The app asks for consent before sending resume text and available job details. Only AI-recommended results scoring at least 70% remain in the Discover shortlist.
- Application tracker with Saved, Reviewing, Applied, Interview, Rejected and Offer statuses; the 20-per-day applied limit is a tracker guard, not an automatic application feature.
- Manual job entry and local persistence.

## Job-board integration boundaries

CareerPilot does **not** log in to LinkedIn or Naukri, scrape private pages, bypass CAPTCHAs, use session cookies, or submit applications automatically.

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

The Android app requires a deployed HTTPS backend URL and a backend access token. The token is requested at runtime, held in memory for the app session, and is not embedded in the APK. The OpenAI API key must remain on the backend. AI matching will not work until the backend is deployed and configured with its server-side secrets.

The app displays a confirmation before each AI request. The request includes extracted resume text, selected job preferences (target role, preferred location, experience and expected salary), available job details. The original application URL stays on the phone and is never included in the AI request. A short preview is not a substitute for a complete job description, so always open the original listing and verify role requirements before applying.

See [../careerpilot-ai-backend/README.md](../careerpilot-ai-backend/README.md) for backend deployment and environment configuration.

## Build

GitHub Actions builds a debug APK on pushes to `main` that modify the Android project. Open the [Build CareerPilot APK workflow](https://github.com/GobindaK/Auto-job-apply/actions/workflows/android-apk.yml) and download the `CareerPilot-debug-apk` artifact from a successful run.

## Privacy and limitations

- Profile, tracker data, imported job previews and resume text are stored locally using app-private storage and SharedPreferences. They are not encrypted by this app; use a trusted, locked device.
- Resume text, selected job preferences and available job details are sent to the configured backend only after explicit confirmation for an AI match. The original application URL remains local and is not sent to the AI service.
- No Gmail OAuth, inbox API access, cloud sync, OCR for scanned PDFs, direct LinkedIn/Naukri API connection, or automatic application submission is implemented.
- The app cannot guarantee that a Gmail notification preview contains the job URL or full description.
