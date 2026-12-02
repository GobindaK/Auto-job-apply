# CareerPilot 2.1.14

Version code: 27

## UI and accessibility

- Compute the current font-scale navigation mode before applying the container orientation, fixing the first-render layout at enlarged system font sizes.
- Use two-column application metrics and a two-row job-card action layout when system text is enlarged; retain compact layouts at normal font sizes.
- Let empty-state guidance expand naturally instead of clipping it after four lines.
- Present Gmail notification-preview setup as optional, with a secondary action rather than the primary Discover action.
- Add unit tests for responsive application metric columns.

## Preserved behaviour

- Discover, Applications, Resume and Profile remain available.
- LinkedIn and Naukri intake remains Android Share and user-configured alerts; no private-page scraping or credential collection.
- Original shared listing URLs remain preserved separately from duplicate identity.
- AI matching keeps the fixed 70% threshold and explicit resume-data consent.
- Resume and profile data remain encrypted locally; backend tokens remain encrypted on device.
- The current backend continues to use local MiniLM; no OpenAI key is included in the APK.

## Verification

This release note records source changes only. Record the exact Android GitHub Actions run, APK artifact, SHA-256 and signing type after CI completes. No live ATS API call, physical-device test or hosting deployment is implied by the build.
