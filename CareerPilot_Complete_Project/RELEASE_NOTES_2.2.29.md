# CareerPilot 2.2.29

Version code: 52

## Responsive page container

- Scale outer page gutters from 14dp on compact phones to 28dp on wide windows.
- Center a maximum 840dp content column on large windows so the brand header, status banner, and page content share a consistent alignment.
- Keep phone layouts full-width within their gutters.
- Preserve Discover, Applications, Resume and Profile controls, stored data, original application URLs, matching eligibility, resume consent and submission handoff.
- Add unit tests for gutter and max-width boundaries.

## Verification

Build and test this release through GitHub Actions before merging.

No backend deployment or external job application is performed by this UI-only change.
