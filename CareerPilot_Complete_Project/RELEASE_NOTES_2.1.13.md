# CareerPilot 2.1.13

Version code: 26

## Accessible navigation

- Keep the four-tab single-row navigation at normal system font sizes.
- Switch to a two-row, two-column icon-and-label layout at font scale 1.3x and above.
- Increase row height for larger font settings so all four destinations remain readable and tappable.
- Preserve selected-state announcements, focus, pressed ripple feedback and tab actions.
- Add unit tests for the font-scale threshold, row-height calculation and invalid-scale fallback.

## Unchanged safeguards

- AI recommendation floor remains fixed at 70%; the backend recommendation flag is also required.
- Resume data is sent for matching only after explicit user consent.
- Original job listing URLs remain distinct from user-verified employer application routes.
- Resume files and profile data remain encrypted locally.
- LinkedIn/Naukri ingestion remains user-initiated Android Share, official-site search and user-configured alerts; no private-page scraping, passwords, OTPs, cookies or CAPTCHA bypass.
- Current backend matching uses local MiniLM and deterministic scoring. No OpenAI key is embedded in Android.

## Validation

- Android unit tests and APK packaging must pass on the exact main commit.
- Physical-device TalkBack, font scaling, Share workflow, encrypted resume migration and live ATS API checks remain manual release gates.
- APK is debug-signed until a stable release keystore is configured.
