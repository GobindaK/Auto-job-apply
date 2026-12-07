# CareerPilot 2.2.36 — Shared-job title quality

- Ignore common LinkedIn/Naukri share-dialog subject boilerplate when selecting the job title; fall back to the actual title in the shared text.
- Keep legitimate job titles containing a job-board brand name intact.
- Parsing remains local-only, preserves the original shared URL, and does not follow redirects or fetch private job-board pages.
- No application submission behavior changes.
