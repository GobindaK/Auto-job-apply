# CareerPilot 2.2.21

## Compact and accessible job-card titles

- Job-card titles use a three-line visual maximum to keep imported Discover and Applications cards balanced.
- The complete normalized title remains available to TalkBack through a contextual accessibility description, with a 240-code-point safety bound for malformed or extreme input.
- The persisted job title and original application URL are unchanged.
- AI matching, the 70% recommendation floor, resume consent, application drafts and user-directed employer submission are unchanged.
- Added unit coverage for normal, blank, whitespace-heavy and supplementary-Unicode titles.

## Verification

CI is required on the exact pull-request head and the merged main commit. This release note is not evidence of a successful build by itself.
