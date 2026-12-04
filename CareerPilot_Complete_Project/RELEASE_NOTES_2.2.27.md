# CareerPilot 2.2.27 (candidate)

Version code: 50

## Share URL intake

- Accept valid LinkedIn and Naukri job links when Android shared text omits the scheme.
- Normalize the missing scheme to HTTPS only after matching a constrained supported-host pattern and passing existing local URL validation.
- Preserve the usable shared listing URL; duplicate identity remains separately canonicalized.
- Do not fetch listing pages, follow redirects, scrape private pages or submit applications.

## Verification

Candidate must pass exact-head Android CI: unit tests, debug APK assembly, package metadata validation and artifact upload. It remains a feature branch until CI passes and review is complete.
