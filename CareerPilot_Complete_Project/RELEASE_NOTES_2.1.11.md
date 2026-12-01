# CareerPilot 2.1.11

Version code: 24

## Share-link reliability

- Recognizes only the known LinkedIn `/safety/go` and `/redir/redirect` share-wrapper paths when the decoded destination is a valid HTTPS LinkedIn job URL.
- Recognizes LinkedIn selected-job search URLs carrying a numeric `currentJobId`.
- Preserves the exact URL supplied through Android Share for opening; a separate normalized job URL is used only for duplicate identity.
- Parsing is local-only. CareerPilot does not request LinkedIn or Naukri job pages, follow redirects, log in, or use session cookies.

## Unchanged product safeguards

- AI recommendation floor remains 70%, with the backend recommendation flag also required.
- Resume text is sent to the configured backend only after explicit per-match consent.
- The original listing URL remains separate from any employer application route.
- Employer routes must be independently verified by the student.
- Applications remain user-submitted on the employer website; CareerPilot does not auto-submit.

## Integration boundary

LinkedIn and Naukri job details continue to come from the user's Android Share payload or visible Gmail notification previews. LinkedIn job-search API access is not included in general developer open permissions; partner Talent integrations require approval. Naukri custom alerts are configured by the user on Naukri. Documented public ATS APIs remain separate and limited to their supported public posting endpoints.
