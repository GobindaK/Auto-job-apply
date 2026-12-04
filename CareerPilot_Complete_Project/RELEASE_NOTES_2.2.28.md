# CareerPilot 2.2.28

Version code: 51

## Responsive job-card spacing

- Use compact horizontal padding on narrow phones and increase the card gutter on tablet and wide windows.
- Keep the title, company/location, AI match, description and action order unchanged.
- Do not alter saved job data, matching inputs, original application URLs or application behavior.
- Add breakpoint regression tests for 320dp, phone, tablet and wide-window widths.

## Verification

- PR #44 exact-head CI run #376 passed on `5fba173d3be66a80bf03bc9d52e41d6c6a7b411e`: unit tests, debug APK assembly, package metadata verification and artifact upload all succeeded.
- Squash-merged to `main` as `0fb4a39408cb8cb7aa8193bcacf24e97d13c8780`.
- Main CI run #377 passed on the merge commit: unit tests, APK assembly, metadata verification and artifact upload succeeded.
- Main artifact: `15837298299` (12,252,371 bytes); ZIP SHA-256: `887484863d6004992abe85a12ab1059b0c976c326aca58df702ad8ef4cf3a1dd`.
- [Main workflow](https://github.com/GobindaK/Auto-job-apply/actions/runs/47325159875)
- [APK artifact](https://github.com/GobindaK/Auto-job-apply/actions/runs/47325159875/artifacts/15837298299)

Debug-signed APK only. No backend deployment or job applications were performed.
