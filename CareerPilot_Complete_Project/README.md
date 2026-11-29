# CareerPilot 2.1

Native Android Java job-search companion.

## Included
- Candidate profile: name, email, phone, target role, location, experience, current/expected CTC, notice period and skills.
- Import original text-based PDF resume and extract text locally using PDFBox.
- Public job discovery from Arbeitnow and Remotive; results are deduplicated and ranked by keyword overlap with saved skills.
- Open original job listings, save jobs, add manual entries, and track application statuses.
- Daily application counter with a configurable code-level limit (currently 20).
- Naukri dashboard shortcut. Sign-in takes place only on the official Naukri app/site; CareerPilot does not store credentials or OTPs.
- Local persistence with SharedPreferences.

## Important integration boundaries
- Current Naukri account connection is a shortcut only. There is no approved candidate-account OAuth/API integration in this project, so CareerPilot cannot read private Naukri recommendations, profile data, or application history.
- The app does not automate Naukri login, scrape private pages, or submit applications in the background. Naukri advertises its own NEO auto-apply feature as part of Naukri360 Pro; that is separate from this app.
- The app ranks public feed listings and opens their original apply URLs. The user must review and submit each application on the destination site.
- Public feeds may not cover Bengaluru or every target company. Search coverage is not guaranteed.
- Matching is keyword-based, not an AI model. Scanned PDF OCR, cloud sync, tailored resume generation, duplicate detection across job sources beyond exact URL, and recruiter messaging are not included.
- Personal details and resume text are stored locally on the device. Do not use a shared/untrusted phone.
