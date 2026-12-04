# CareerPilot 2.2.30

Version code: 53

## Accessibility-aware tablet layout

- Keep the centered 840dp content column at normal text scale on large windows.
- When Android font scale is 1.3x or larger, narrow the tablet content column to 720dp to support more comfortable line lengths and reduce scanning width.
- Preserve responsive phone widths and existing window gutters.
- Add unit tests for large-text and invalid font-scale behavior.
- No changes to Discover, Applications, Resume or Profile functionality, job URLs, matching eligibility, resume consent or backend credentials.

## Verification

Exact-head GitHub Actions unit tests, APK assembly, metadata verification and artifact upload are required before merge. No backend deployment or external application submission is performed.
