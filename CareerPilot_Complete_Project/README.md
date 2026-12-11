# CareerPilot

Native Android job-search companion built with Java.

## Current features

Current main-branch Android build: **2.2.37** (version code 60). Merged PR #76 restores the pending job ID, Add/Replace mode and job-scoped/global context when Android recreates `MainActivity` while the system screenshot picker is open. Merged PR #78 hardens short-lived, single-use submission authorization: expiry or a clock-rollback timestamp permanently invalidates the ticket, while wrong-job/draft mismatches remain retryable. Neither change introduces automatic employer submission or changes the backend contract. GitHub Actions run [#490](https://github.com/GobindaK/Auto-job-apply/actions/runs/48773773697) passed for exact main commit `35a42a6ac2f93018c12d84bceac7ed6f148ad0f2`: project verification, Android unit tests, debug APK assembly, package metadata verification and artifact upload. Artifact [16518125002](https://github.com/GobindaK/Auto-job-apply/actions/runs/48773773697/artifacts/16518125002) is the debug APK archive for that exact commit (SHA-256 `b776a1e566105692a31e654fca4336824c362ed48ff6d6714bb4fb46695d699c`). Physical-device screenshot URI/process-death validation and TalkBack walkthrough remain outstanding.

