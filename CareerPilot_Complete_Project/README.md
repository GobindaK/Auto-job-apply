# CareerPilot

Native Android job-search companion built with Java.

## Current features

Current main-branch Android build: **2.2.37** (version code 60). PR #76 adds fail-closed restoration of the pending job ID, Add/Replace mode and job-scoped/global context when Android recreates `MainActivity` while the system screenshot picker is open. The change preserves stable per-job screenshot routing and rejects a job-scoped picker result if its target ID cannot be restored. It does not change the master candidate profile or backend contract. GitHub Actions run [#487](https://github.com/GobindaK/Auto-job-apply/actions/runs/48672446041) passed for exact main commit `ea44bd40b5b7d21705fb6511a49631593c304dbb`: project verification, Android unit tests, debug APK assembly, package metadata verification and artifact upload. Artifact [16468940638](https://github.com/GobindaK/Auto-job-apply/actions/runs/48672446041/artifacts/16468940638) is the debug APK archive for that exact commit (SHA-256 `fdc07c64f9076f9597e520b1e6822c0d8c26b88f69f58ca648ee7fd203724769`). Physical-device process-death validation remains outstanding.

