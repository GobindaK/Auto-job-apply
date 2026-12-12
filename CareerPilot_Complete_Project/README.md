# CareerPilot

Native Android job-search companion built with Java.

## Current features

Current main-branch Android build: **2.2.37** (version code 60). Merged PR #76 restores the pending job ID, Add/Replace mode and job-scoped/global context when Android recreates `MainActivity` while the system screenshot picker is open. Merged PR #78 hardens short-lived, single-use submission authorization: expiry or a clock-rollback timestamp permanently invalidates the ticket, while wrong-job/draft mismatches remain retryable. Neither change introduces automatic employer submission or changes the backend contract.

GitHub Actions run [#492](https://github.com/GobindaK/Auto-job-apply/actions/runs/48837391754) passed for exact main commit `a7d684426d5f51f3d1f6367bc9eff0d41293ea26`: project verification, Android unit tests, debug APK assembly, package metadata verification and artifact upload. Artifact [16550044915](https://github.com/GobindaK/Auto-job-apply/actions/runs/48837391754/artifacts/16550044915) is the debug APK archive for that exact commit (SHA-256 `39061e584ae88b71bc5aea17c8264454f96cb03ace270907a69bc8e446519675`). Physical-device screenshot URI/process-death validation and TalkBack walkthrough remain outstanding.

## Application workflow boundaries

CareerPilot accepts Android share payloads, retains original listing URLs, deduplicates imported listings, supports job-specific screenshot OCR and profile-aware matching, and resolves supported public ATS job details. Resume matching is local to the backend ONNX model after explicit user consent. Public job resolution does not provide application-question schemas. Employer application submission remains user-controlled; no employer submission adapter is connected. Any future integration must require explicit authorization for the exact job and exact application data, preserve employer confirmation evidence, and fail closed on unsupported or ambiguous routes.

