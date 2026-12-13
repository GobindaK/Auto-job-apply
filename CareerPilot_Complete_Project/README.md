# CareerPilot

Native Android job-search companion built with Java.

## Current verified Android build

Current main-branch Android build: **2.2.37** (version code 60).

GitHub Actions run [#502](https://github.com/GobindaK/Auto-job-apply/actions/runs/49056680455) passed on exact main commit `ac88e7a530ad8215503c786d80511f1ee6537e7c` on December 13, 2026. The workflow completed project verification, Android unit tests, debug APK assembly, package metadata verification, and artifact upload.

Artifact [16652285395](https://github.com/GobindaK/Auto-job-apply/actions/runs/49056680455/artifacts/16652285395) is the debug APK archive for that exact commit. SHA-256: `0adeaec1a4c0d3dcf7dabeef8f81a9ae82305c26975f02ec1bff178eb0f81fcd`. It expires March 13, 2027. Extract `app-debug.apk` from the archive; this is debug-signed, not a production release.

## Current application workflow

CareerPilot accepts Android `ACTION_SEND`, `ACTION_SEND_MULTIPLE`, `ACTION_VIEW`, and `ACTION_PROCESS_TEXT` payloads for supported LinkedIn and Naukri job links. Shared text, HTML and permitted text/URI stream content are bounded before parsing; binary attachments are not read as text. The parser preserves the original listing URL separately from its normalized identity URL and deduplicates repeated listings while retaining richer shared details.

Job-specific screenshots can be explicitly shared or selected for OCR. Public job-detail resolution is consent-gated and supports Greenhouse, Lever, Ashby and SmartRecruiters public posting endpoints. The resolver does not use private LinkedIn/Naukri pages or authenticated employer APIs. Matching uses local MiniLM ONNX inference with deterministic skill/experience scoring after the user consents to resume/profile processing.

Application drafts use saved profile facts and remain editable. Candidate Apply links returned by shared content or public ATS APIs are unverified suggestions. A draft is complete only when the user confirms a safe HTTPS employer application route. The original listing URL remains separate and is not promoted to an employer route. CareerPilot opens the route for user-directed review; it does not fill or submit employer website forms.

## Authorization and safety boundary

The repository contains fail-closed policy and single-use, short-lived, exact-job/exact-draft authorization primitives for a future supported submission adapter. These primitives do not perform network submission and are not evidence of an employer accepting an application. No employer submission adapter is connected; final submission remains user-controlled.

No LinkedIn/Naukri private-page scraping, CAPTCHA/OTP bypass, third-party password/session-cookie storage, fabricated application answers, or automatic submission is implemented. Resume/profile data is stored in encrypted Android preferences; public ATS lookup receives only the verified job URL, not candidate resume/profile data. The current matching path uses local ONNX inference and does not require an OpenAI/Gemini key.

Physical-device Share URI permission/process-death checks, screenshot-picker lifecycle validation and TalkBack walkthrough remain release validation tasks.

## Backend deployment

Render service `careerpilot-ai-backend-nu9x` is configured for automatic deployment from `main` after checks pass. The latest observed live deployment is `dep-dcarkk3tqb8s738eee50`, running backend commit `63d64e8b8193f77524a0ba65ca2e0c6d42533cc9` (December 6, 2026). The service is not suspended. A fresh HTTP health response was not verified during the December 13 review.

Backend CI is defined in `.github/workflows/careerpilot-ai-backend.yml` and runs Maven `verify` plus a Docker image build when backend files change. No backend source changed in the December 13 Android route-validation release, so no new backend deployment was triggered.
