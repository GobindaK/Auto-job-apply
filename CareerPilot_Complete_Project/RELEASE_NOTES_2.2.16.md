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
