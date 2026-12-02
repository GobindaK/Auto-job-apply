# CareerPilot 2.2.11

Version code: 34

## Mainline synchronization and accessibility

- Merge mainline commit 65ad0d7d0f64a634aa9157bbace3dbf3db611896 into the share-to-application feature ancestry.
- Job-card previews truncate at word boundaries without altering the full stored description.
- Screen readers receive the full description through the card's content description.
- Add unit tests for short/long text, whitespace, null input, long tokens and edge limits.

## Preserved safety

- LinkedIn/Naukri intake uses Android Share and local URL parsing only; no private-page scraping or redirect fetching.
- Resume/profile matching remains consent-gated.
- Application drafts remain editable and truthful; browser handoff is not submission.
- Auto-submit remains fail-closed until an employer-authorized integration and exact job/data authorization exist.
- CI, device share tests, live ATS and Render deployment must be verified against this exact commit before release.
