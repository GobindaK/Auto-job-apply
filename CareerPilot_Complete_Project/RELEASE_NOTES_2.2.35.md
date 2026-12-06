# CareerPilot 2.2.35 candidate — Issue #57

- Fix screenshot OCR import being detached from the job record: stable per-job IDs and stored screenshot references.
- Add/review/replace screenshots from that job's details actions; OCR review commits only to the selected job and keeps its original URL when unchanged.
- Add multiple role/skill target profiles while keeping one encrypted master resume and candidate contact profile.
- Auto-suggest only a clear profile match; ambiguous profile selection requires user choice and is stored per job.
- Include the selected profile's user-entered skills in consented backend matching; the existing 70% recommendation floor is unchanged.
- Add retry/manual-edit paths for OCR failures and regression tests for record isolation, failed OCR and ambiguous profiles.
- Final application submission remains manual. No LinkedIn/Naukri scraping, credential/cookie collection or deployment is performed.
