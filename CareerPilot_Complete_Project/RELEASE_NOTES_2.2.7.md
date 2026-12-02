# CareerPilot 2.2.7

Version code: 30

## LinkedIn share identity continuity

- Integrates the mainline local-only parser for known LinkedIn safety/share wrappers and selected-job `currentJobId` URLs.
- Preserves the exact shared URL for user-directed opening and stores a separate normalized URL for duplicate identity.
- Backfills normalized identity for existing saved and imported jobs during startup, without changing original URLs or making network requests.
- Re-sharing a direct LinkedIn job after an earlier wrapper import now merges into the existing record.

## Existing application preparation

- Retains Greenhouse, Lever, Ashby and SmartRecruiters public job-detail resolution.
- Keeps employer question answers local, editable and included in the exact application-draft fingerprint.
- Continues to require explicit user verification of an employer Apply route.
- Does not auto-fill or submit employer forms. Automatic submission remains unavailable until an approved employer adapter and exact per-job authorization flow exist.

## Safety

- No LinkedIn/Naukri private-page scraping, login, session-cookie storage, CAPTCHA/OTP bypass or arbitrary-host fetching.
- LinkedIn wrapper interpretation is local-only; unknown wrappers and lookalike destinations are rejected.
- Resume/profile data is not sent during public ATS job-detail resolution.
- Opening an employer route is a browser handoff, not proof of application submission.

## Validation

- Android and backend CI results are recorded on PR #25 for the exact merge candidate.
- Physical-device LinkedIn/Naukri share-sheet validation and live SmartRecruiters API smoke testing remain manual release gates.
