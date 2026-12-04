# CareerPilot 2.2.27

Version code: 50

## Share URL intake

- Accept valid LinkedIn and Naukri job links when Android shared text omits the scheme.
- Normalize the missing scheme to HTTPS only after matching a constrained supported-host pattern and passing existing local URL validation.
- Preserve the usable shared listing URL; duplicate identity remains separately canonicalized.
- Do not fetch listing pages, follow redirects, scrape private pages or submit applications.

## Verification

- Main commit: `7f97109763d91a38485a4a565703a7a340ee9706`
- Android CI run #373: passed on 4 Dec 2026.
- Steps passed: Android project verification, `testDebugUnitTest`, `assembleDebug`, APK package metadata verification and artifact upload.
- Artifact ID: `15818627193`
- Artifact size: 12,252,320 bytes
- Artifact ZIP SHA-256: `c8856696cfddb83207ea7c08c1bee18a3ab71ddde143873961e4977f75b8e8ef`
- [Workflow run](https://github.com/GobindaK/Auto-job-apply/actions/runs/47289360090)
- [APK artifact](https://github.com/GobindaK/Auto-job-apply/actions/runs/47289360090/artifacts/15818627193)

This is a debug-signed APK, not a production release-signed build. No job applications were submitted.
