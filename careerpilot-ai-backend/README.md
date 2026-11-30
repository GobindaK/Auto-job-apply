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
- `POST /api/v1/jobs/resolve` (authenticated; resolves only direct published Greenhouse and Lever job URLs through their official public APIs)

The matching request and response records remain unchanged. Job resolution accepts only `https://boards.greenhouse.io/{board}/jobs/{id}` and `https://jobs[.eu].lever.co/{site}/{postingId}` URLs. It never fetches LinkedIn/Naukri pages or arbitrary hosts, follows no redirects, caps provider responses, and returns public job details plus Greenhouse question metadata. Any Lever Apply URL returned by the API is only an unverified candidate; CareerPilot never submits an application. `CAREERPILOT_APP_TOKEN` remains the only required runtime secret. No OpenAI or Gemini API key is needed.

## Local development

Run with Java 17 and Maven. Set `CAREERPILOT_MODEL_DIR` to a directory containing:
- `all-MiniLM-L6-v2-int8.onnx`
- `vocab.txt`

The Dockerfile downloads these model files automatically. The first matching request initializes ONNX Runtime; subsequent requests reuse the loaded model.

## Render

Keep the existing Docker runtime and existing `CAREERPILOT_APP_TOKEN` environment variable. No Android app URL or token changes are required. The Docker image is larger because it includes the 23 MB quantized model. Render free instances may have cold starts and limited CPU/RAM; measure latency and memory after deployment before treating this as production capacity.

## Privacy

Resume text is processed in the backend and the local ONNX model. The matching path does not transmit resume or job text to OpenAI, Gemini, or a third-party inference API. Public ATS resolution sends only the user-verified job URL to Greenhouse or Lever; it does not send resume or profile data. Do not log full resume or job-description text.

The Android job-focused resume export is separate from this API: it creates a local evidence-index page and encrypted PDF copy on the device. That export does not call the backend or transmit resume text. The existing `/api/v1/match` endpoint is used only after the Android app shows its explicit matching-consent prompt.
