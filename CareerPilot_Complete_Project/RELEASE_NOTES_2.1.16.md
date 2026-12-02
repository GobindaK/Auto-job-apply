# CareerPilot 2.1.16

Version code: 29

## Job-card readability and accessibility

- Shorten long job descriptions at a word boundary rather than cutting a word in half.
- Keep the full original description stored and available in the editor.
- Expose the complete description to screen readers while the visual card shows a compact preview.
- Add deterministic unit coverage for short, long, null, whitespace and edge-limit descriptions.

## Preserved behavior

- Original shared/application URLs remain preserved.
- AI recommendation threshold remains 70%, with backend eligibility required.
- Resume text is not sent for matching without explicit consent.
- LinkedIn/Naukri intake remains Android Share, user-configured alerts and visible notification previews; no scraping or credential collection.
- Resume/profile data and backend access token remain encrypted locally.
- Employer submission remains user-controlled.
- No OpenAI credential is embedded in the Android app; current matching uses MiniLM.

## Verification

Do not mark this release verified until the exact commit's Android CI and artifact are checked. No deployment or live ATS access is implied.
