# CareerPilot 2.2.16

Version code: 39

## Unicode-safe job previews

- Preserve common grapheme components in compact job-description previews, including combining accents, variation selectors, emoji modifiers, ZWJ sequences, tag characters and regional-indicator flag pairs.
- Keep previews bounded and leave the complete stored description unchanged.
- Add regression tests for short/empty/null text, whitespace normalization, word boundaries, long unbroken strings, surrogate pairs, combining marks, ZWJ emoji, skin-tone modifiers, flags, variation selectors and tag sequences.
- The policy is a conservative presentation safeguard, not a full Unicode UAX #29 segmenter.

## Safety and verification

- LinkedIn/Naukri intake remains user-initiated Android Share; no private-page scraping, credentials, cookies or bypasses.
- Original job URLs, 70% match threshold, explicit resume-data consent, encrypted local resume data and user-controlled employer submission remain unchanged.
- Android CI must pass on this exact PR head before merge; APKs are debug-signed unless release signing is configured.
- Physical-device accessibility and application-handoff checks remain release gates.

## Verified build evidence

- Android CI run [#324](https://github.com/GobindaK/Auto-job-apply/actions/runs/46986772041) passed on main commit `3d70299dde110f954b7edca31227c9e581cfef30`.
- Debug APK artifact: [CareerPilot-debug-apk (15664110471)](https://github.com/GobindaK/Auto-job-apply/actions/runs/46986772041/artifacts/15664110471), 12,250,186 bytes.
- Artifact ZIP SHA-256: `f6a6e5ea4952b2b39fc650d7ab2bc1f1ed646b78661a0838f1e0844c7075e2cc`.
- Backend CI run [#130](https://github.com/GobindaK/Auto-job-apply/actions/runs/46953646409) passed on backend source commit `276eabe64d492bc68bdba26341d7cc6d522bb397`; the later main commits in this release changed Android release documentation only.
- These CI results do not replace physical-device share/OCR/handoff checks or a production-signed release build.
