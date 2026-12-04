# CareerPilot 2.2.28

Version code: 51

## Responsive job-card spacing

- Use compact horizontal padding on narrow phones and increase the card gutter on tablet and wide windows.
- Keep the title, company/location, AI match, description and action order unchanged.
- Do not alter saved job data, matching inputs, original application URLs or application behavior.
- Add breakpoint regression tests for 320dp, phone, tablet and wide-window widths.

## Verification

Exact PR-head Android CI #376 passed on `5fba173d3be66a80bf03bc9d52e41d6c6a7b411e`: unit tests, debug APK assembly, package metadata verification and artifact upload all succeeded. Artifact ID `15832330304` (ZIP SHA-256 `c384f522e8dedcbd942da0c69346c02305d569a56a811b59095bf5f7f79b7779`). PR #44 was squash-merged as `0fb4a39408cb8cb7aa8193bcacf24e97d13c8780`. Main CI #377 is running after merge. No backend deployment is included.
