# CareerPilot 2.2.13

Version code: 36

## Unicode-safe job-card previews

- Avoid cutting a UTF-16 surrogate pair when the preview limit falls inside a supplementary Unicode character, such as an emoji.
- The visual preview remains bounded and presentation-only; the saved job description is not modified.
- Add a regression test for a supplementary character exactly at the truncation boundary.

## Preserved application safety

- LinkedIn/Naukri intake remains user-initiated through Android Share; the app does not scrape private pages or follow job-board redirects.
- The exact original listing URL remains preserved separately from the normalized duplicate identity.
- Matching requires explicit consent and the recommendation threshold remains fixed at 70%.
- Resume and profile data remain encrypted locally; matching uses the configured backend's local MiniLM/deterministic engine.
- Application drafts are editable and employer submission remains user-controlled. No application is submitted by this release.

## Verification status

- CI must run against this feature branch before this change is considered verified.
- Physical-device Share → Discover → consent → draft → browser handoff and live Render/provider smoke tests remain separate manual release gates.
- APK produced by CI is debug-signed unless a separate release-signing configuration is used.
