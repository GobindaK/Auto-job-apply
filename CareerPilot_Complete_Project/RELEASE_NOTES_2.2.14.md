# CareerPilot 2.2.14

Version code: 37

## Grapheme-safe job-card previews

- Extend the bounded preview truncation safeguard beyond surrogate pairs to combining marks, variation selectors, emoji skin-tone modifiers, zero-width-joiner sequences, tag characters and paired regional-indicator flag pairs.
- Keep the visual preview bounded; the complete job description remains unchanged and editable.
- Add unit regressions for combining accents, joined emoji, modifiers, flags, variation selectors and tag sequences.
- The helper handles common grapheme components conservatively; it is not a complete Unicode UAX #29 segmenter.

## Application safety preserved

- LinkedIn/Naukri imports remain user-initiated through Android Share; CareerPilot does not scrape private pages or follow job-board redirects.
- Original listing URLs remain preserved separately from normalized duplicate identity.
- Matching still requires explicit consent; recommendation threshold remains 70%.
- Resume and profile data remain encrypted locally; configured matching uses the backend's local MiniLM/deterministic engine.
- Application drafts are editable and employer submission remains user-controlled. This release does not submit applications.

## Verification

- Android CI must pass on this exact PR head before merge.
- Backend source is unchanged; mainline backend CI passed.
- Physical-device Share → Discover → consent → draft → browser handoff and live Render/provider checks remain manual release gates.
- CI APKs are debug-signed unless a release-signing configuration is used.
