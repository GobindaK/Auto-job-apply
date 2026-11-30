# CareerPilot AI Backend

Spring Boot 3.3 / Java 17 backend for CareerPilot's resume-to-job matching.

## Matching engine

The backend uses a hybrid local engine and does not call a paid AI API:

- **Local semantic model:** quantized all-MiniLM-L6-v2 ONNX model from Xenova, Apache-2.0, run with ONNX Runtime on CPU.
- **Deterministic matching:** skill ontology, required-skill coverage, target-role relevance, and experience matching.
- **Score:** weighted combination of skill coverage (50%), semantic similarity (25%), role relevance (15%), and experience fit (10%).
- Explanations are derived from detected evidence. The engine does not invent candidate experience or qualifications.

The ONNX model and tokenizer vocabulary are downloaded at Docker build time from a pinned Hugging Face revision and copied into the image. They are not committed as large binary files.

## API compatibility

The Android app continues to call:

- `GET /api/v1/health`
- `POST /api/v1/match`
- `POST /api/v1/jobs/resolve` (authenticated; accepts only a direct HTTPS LinkedIn/Naukri job-listing URL and returns best-effort public metadata)

The matching request and response records remain unchanged. `POST /api/v1/jobs/resolve` accepts `{ "url": "https://..." }` and returns title, company, location, description, source, extraction status and a user-facing message. The resolver fetches public HTML only (maximum 2 MiB), accepts direct job-listing paths rather than search pages, and follows at most three redirects that remain on the same supported board domain. It does not send cookies, log in, solve challenges or bypass anti-bot controls. A 401/403/429 or dynamically rendered page produces an unavailable result so the Android app can fall back to user-shared text. `CAREERPILOT_APP_TOKEN` remains the only required runtime secret. No OpenAI or Gemini API key is needed.

## Local development

Run with Java 17 and Maven. Set `CAREERPILOT_MODEL_DIR` to a directory containing:
- `all-MiniLM-L6-v2-int8.onnx`
- `vocab.txt`

The Dockerfile downloads these model files automatically. The first matching request initializes ONNX Runtime; subsequent requests reuse the loaded model.

## Render

Keep the existing Docker runtime and existing `CAREERPILOT_APP_TOKEN` environment variable. No Android app URL or token changes are required. The Docker image is larger because it includes the 23 MB quantized model. Render free instances may have cold starts and limited CPU/RAM; measure latency and memory after deployment before treating this as production capacity.

## Privacy

Resume text is processed in the backend and the local ONNX model. The matching path does not transmit resume or job text to OpenAI, Gemini, or a third-party inference API. The public resolver receives only the listing URL and does not receive resume/profile data. Do not log full resume, job-description text, authorization tokens or complete application drafts.
