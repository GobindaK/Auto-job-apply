# CareerPilot 2.1.15

Version code: 28

## UI refinement

- Add compact helper text for secondary guidance across Discover, Applications, Resume and Profile.
- Reduce repeated explanatory cards and vertical visual weight while retaining meaningful setup, privacy and application-handoff details.
- Keep primary actions, validation errors, consent dialogs and empty-state actions prominent.
- Preserve all four navigation destinations and existing functionality.

## Preserved safety and behavior

- LinkedIn/Naukri intake remains Android Share, visible Gmail notification previews and user-configured alerts; no scraping or credential collection.
- Original shared job URLs remain preserved.
- AI recommendations retain the 70% threshold and backend eligibility flag.
- Resume data is not sent to matching without explicit user consent.
- Resume/profile data and backend access token remain encrypted locally.
- Employer applications remain user-reviewed; no automatic submission.
- No OpenAI key is embedded in the APK; current matching backend uses MiniLM.

## Verification

This note does not imply successful CI, a downloadable APK, a live ATS request, physical-device testing or hosting deployment. Record those only after the exact commit's workflow and artifact are verified.
