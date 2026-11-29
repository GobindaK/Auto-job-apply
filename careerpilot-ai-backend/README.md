# CareerPilot AI backend

A small Java 17 / Spring Boot service for AI-based resume-to-job matching. It is deliberately separate from the Android APK so the OpenAI secret never ships inside the app.

## Current scope

- `POST /api/v1/match`: evaluates a resume against one job using OpenAI and returns a 0–100 score, matched/missing skills, reasons, and resume improvement suggestions.
- `GET /api/v1/health`: health check.
- Bearer-token protection on the matching endpoint.
- Request-size validation and conservative JSON-only AI output.
- No LinkedIn scraping, browser automation, session-cookie access, or auto-application.

## LinkedIn data policy

The service does not crawl LinkedIn. Job information must come from LinkedIn-approved APIs/permissions or user-authorized LinkedIn job-alert emails. The current Android Gmail notification listener is only a notification-preview intake; it is not Gmail inbox OAuth and may not expose the full alert content. Do not treat it as a complete inbox integration.

## Required server environment

- `OPENAI_API_KEY`: OpenAI API key (server only).
- `OPENAI_MODEL`: defaults to `gpt-4o-mini`.
- `CAREERPILOT_APP_TOKEN`: random secret of at least 32 characters. The Android client must send it as `Authorization: Bearer <token>` after the backend is deployed.
- `PORT`: optional, defaults to 8080.

Never put any of these secrets in GitHub source, Android resources, BuildConfig, or the APK. For production, put the app token behind a proper user-authentication system and rotate it if exposed.

## Run locally

```bash
export OPENAI_API_KEY='...'
export CAREERPILOT_APP_TOKEN='use-a-random-secret-with-at-least-32-characters'
mvn spring-boot:run
```

Health: `GET http://localhost:8080/api/v1/health`

Matching: `POST http://localhost:8080/api/v1/match` with JSON matching the `MatchRequest` fields and the bearer token.

## Docker

```bash
docker build -t careerpilot-ai .
docker run --rm -p 8080:8080 --env-file .env careerpilot-ai
```

Deploy this container to a Java/Docker host. Add secrets in the hosting provider's environment-variable/secret settings, not in the repository. The Android app supports a runtime-configured HTTPS backend URL in Profile and requests the shared bearer token on the first AI match. The token is held in app memory only; it is not embedded in the APK or saved to persistent preferences. The OpenAI API key remains exclusively on the backend.

## Data handling

Resume text, selected job preferences and job descriptions are sent to the configured OpenAI API for matching. The original application URL is not part of the matching request contract and is not sent to the backend or OpenAI. Do not submit sensitive personal identifiers that are not needed for job matching. Add a privacy notice and retention policy before public release.
