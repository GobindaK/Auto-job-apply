# CareerPilot 2.2.21

## Compact and accessible job-card titles

- Job-card titles use a three-line visual maximum to keep imported Discover and Applications cards balanced.
- The complete normalized title remains available to TalkBack through a contextual accessibility description, with a 240-code-point safety bound for malformed or extreme input.
- The persisted job title and original application URL are unchanged.
- AI matching, the 70% recommendation floor, resume consent, application drafts and user-directed employer submission are unchanged.
- Added unit coverage for normal, blank, whitespace-heavy and supplementary-Unicode titles.

## Verified main-branch build

- Main commit: `9c5d3aeafa90ac514165693b6d8abe7f8abdb553`
- Android CI run #347: succeeded on December 3, 2026.
- Workflow: [Build CareerPilot APK](https://github.com/GobindaK/Auto-job-apply/actions/runs/47150977003)
- Artifact: [CareerPilot-debug-apk, ID 15747224253](https://github.com/GobindaK/Auto-job-apply/actions/runs/47150977003/artifacts/15747224253)
- Artifact ZIP size: 12,251,670 bytes.
- Artifact ZIP SHA-256: `4a1e4cd1987e901ec21a96e8b76d35c19667dd0992ffb3cd17f9b151cb6ea57b`
- Package: `com.careerpilot.app`, version 2.2.21, version code 44.
- This is a debug-signed APK artifact, not a Play Store/release-signed package.

## Test transparency

The recorded run #347 completed project verification, debug APK build, package metadata verification and artifact upload. Its job-step record does **not** include `testDebugUnitTest`; therefore this run verifies build/package success, but does not establish that the committed JUnit tests executed. The next CI improvement should run unit tests explicitly before APK assembly.

## Remaining validation

Physical-device testing of LinkedIn/Naukri share intake, screenshot OCR, match consent, draft creation and employer browser handoff remains required. Direct employer submission is not supported; CareerPilot does not claim an application was submitted merely because a route was opened or the tracker was changed.
