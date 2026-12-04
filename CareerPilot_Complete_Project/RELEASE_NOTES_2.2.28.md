# CareerPilot 2.2.28

Version code: 51

## Responsive job-card spacing

- Use compact horizontal padding on narrow phones and increase the card gutter on tablet and wide windows.
- Keep the title, company/location, AI match, description and action order unchanged.
- Do not alter saved job data, matching inputs, original application URLs or application behavior.
- Add breakpoint regression tests for 320dp, phone, tablet and wide-window widths.

## Verification

This change is a feature branch until exact-head Android CI passes unit tests, debug APK assembly, metadata verification and artifact upload. No backend deployment is included.
