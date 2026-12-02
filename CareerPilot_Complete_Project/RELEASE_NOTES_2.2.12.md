# CareerPilot 2.2.12

Version code: 35

## Discover accessibility and layout

- Keep LinkedIn and Naukri search actions side-by-side at standard font sizes.
- At system font scale 1.3x and above, stack the two job-board actions full-width with descriptive labels so scaled text does not squeeze or clip.
- Reuse the shared UI policy and add boundary/invalid-scale unit coverage.

## Preserved safety and product behavior

- Android Share remains the supported LinkedIn/Naukri intake; no job-board page is fetched.
- Preserve the exact original listing URL and keep normalized identity separate for deduplication.
- AI recommendation threshold remains fixed at 70%, with backend eligibility required.
- Resume data is sent for matching only after explicit user consent.
- Resume/profile and backend token storage remain encrypted locally.
- Current matching uses local MiniLM/deterministic scoring; no OpenAI API key is shipped in Android.
- Public ATS lookup remains opt-in, limited to fixed documented provider hosts, and receives only the user-verified posting URL.
- Application drafts remain editable and employer submission remains user-controlled.

## Official integration boundary reviewed 2 Dec 2026

- LinkedIn's Talent APIs are partner-restricted; its Job Posting API is for partner job publishing/distribution and is not a consumer job-search endpoint. CareerPilot does not claim direct LinkedIn jobs API access.
- Naukri official guidance supports user-configured job alerts and communication preferences; no public consumer job-search API was verified in the official materials reviewed.
- CareerPilot supports Android Share, official-site search, and optional visible Gmail notification previews. No scraping, passwords, OTPs, cookies, CAPTCHA bypass, or private-page access.

## Verification

- Pull-request validation run [#46893377755](https://github.com/GobindaK/Auto-job-apply/actions/runs/46893377755) on branch `automation/careerpilot-2.2.12-ci-validation` passed after checking out the main source tree (the PR changed only the README release-note link).\n- `:app:testDebugUnitTest` passed; `:app:assembleDebug` completed with `BUILD SUCCESSFUL in 27s`; APK package metadata verified as `com.careerpilot.app`, version `2.2.12`, code 35.\n- Artifact [#15611515100](https://github.com/GobindaK/Auto-job-apply/actions/runs/46893377755/artifacts/15611515100), 12,243,156 bytes; ZIP SHA-256 `bafedd50af748f7ee32934305cd66a0513d6188fb207d1dca9a1263102426bb2`.
- Physical-device Share → Discover → consent → draft → employer handoff, live SmartRecruiters API, Render deployment, and Play Store signing remain manual gates.
- APK is debug-signed unless a separate release-signing configuration is completed.
