# CareerPilot 2.0

Native Android Java app for job discovery and application tracking.

## Features
- Fetches public job listings from Arbeitnow and Remotive APIs (internet required).
- Search/filter listings locally, deduplicate by URL, show source and original apply links.
- Keyword match score based on saved profile skills.
- Save listings, add jobs manually, update status, delete tracked jobs.
- Daily applied counter and 20-per-day guard.
- Import original PDF, extract selectable text locally with PDFBox, retain/share original file.
- Profile preferences and tracked jobs persist locally with SharedPreferences.
- Naukri dashboard shortcut opens the official app/site.

## Limitations
- Feeds do not guarantee Bengaluru/India coverage and are not Naukri or LinkedIn feeds.
- No portal scraping, automatic application submission, CAPTCHA/OTP bypass, or password storage. User reviews and submits on the original portal.
- Matching is keyword-based, not AI. Scanned PDFs need OCR (not included).
- Data is local to this device; no cloud sync.
