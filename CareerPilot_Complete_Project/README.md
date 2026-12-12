# CareerPilot

Native Android job-search companion built with Java.

## Current features

Current main-branch Android build: **2.2.37** (version code 60). Merged PR #76 restores the pending job ID, Add/Replace mode and job-scoped/global context when Android recreates `MainActivity` while the system screenshot picker is open. Merged PR #78 hardens short-lived, single-use submission authorization: expiry or a clock-rollback timestamp permanently invalidates the ticket, while wrong-job/draft mismatches remain retryable. Neither change introduces automatic employer submission or changes the backend contract.

GitHub Actions run [#494](https://github.com/GobindaK/Auto-job-apply/actions/runs/48919728433) passed for exact main commit `479618ea565fd00d86e29b2278d4da2337ea855d`: project verification, Android unit tests, debug APK assembly, package metadata verification and artifact upload. Artifact [16593012544](https://github.com/GobindaK/Auto-job-apply/actions/runs/48919728433/artifacts/16593012544) is the debug APK archive for that exact commit (SHA-256 `9d4b5f55996d9634f68a1cfbd2f9c568201a187ac271e3596e9721e04eb1e413`). Physical-device screenshot URI/process-death validation and TalkBack walkthrough remain outstanding.

## Application workflow boundaries

CareerPilot accepts Android share payloads, retains original listing URLs, deduplicates imported listings, supports job-specific screenshot OCR and profile-aware matching, and resolves supported public ATS job details. Resume matching is local to the backend ONNX model after explicit user consent. Public job resolution does not provide application-question schemas. Employer application submission remains user-controlled; no employer submission adapter is connected. Any future integration must require explicit authorization for the exact job and exact application data, preserve employer confirmation evidence, and fail closed on unsupported or ambiguous routes.

## Backend deployment

Render service `careerpilot-ai-backend-nu9x` is configured for automatic deployment from `main` after checks pass. The latest observed live deployment is `dep-dcarkk3tqb8s738eee50`, running backend commit `63d64e8b8193f77524a0ba65ca2e0c6d42533cc9` (December 6, 2026). A fresh HTTP health response was not verified during this review. The backend uses local MiniLM ONNX inference and does not require an OpenAI/Gemini key for its current matching path.
