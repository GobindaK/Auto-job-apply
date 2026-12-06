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

The Android app calls:

- `GET /api/v1/health`
- `POST /api/v1/match`
- `POST /api/v1/jobs/resolve` after the user explicitly confirms a supported employer ATS route and consents to the lookup.

The response record is unchanged. The request accepts an optional `targetSkills` string (up to 3,000 characters) for the job's selected target profile; older clients remain compatible. After explicit matching consent, recognized user-entered profile skills are combined with evidence from the single saved resume for required-skill coverage. `CAREERPILOT_APP_TOKEN` remains the only required runtime secret. No OpenAI or Gemini API key is needed by the current local matching engine.

## Local development

Run with Java 17 and Maven. Set `CAREERPILOT_MODEL_DIR` to a directory containing:
- `all-MiniLM-L6-v2-int8.onnx`
- `vocab.txt`

The Dockerfile downloads these model files automatically. The first matching request initializes ONNX Runtime; subsequent requests reuse the loaded model.

## Render

Keep the existing Docker runtime and existing `CAREERPILOT_APP_TOKEN` environment variable. No Android app URL or token changes are required. The Docker image is larger because it includes the 23 MB quantized model. Render free instances may have cold starts and limited CPU/RAM; measure latency and memory after deployment before treating this as production capacity.

## Privacy

Resume text is processed in the backend and the local ONNX model. The matching path does not transmit resume or job text to OpenAI, Gemini, or a third-party inference API. Do not log full resume or job-description text.

The Android job-focused resume export is separate from this API: it creates a local evidence-index page and encrypted PDF copy on the device. That export does not call the backend or transmit resume text. The existing `/api/v1/match` endpoint is used only after the Android app shows its explicit matching-consent prompt.


## Public job-detail resolution

The resolver supports only direct published job URLs for:
- Greenhouse Job Board API: `boards-api.greenhouse.io`
- Lever Postings API: `api.lever.co` and `api.eu.lever.co`
- Ashby public Job Postings API: `api.ashbyhq.com/posting-api/job-board/{boardName}`
- SmartRecruiters public Posting API: `api.smartrecruiters.com/v1/companies/{companyIdentifier}/postings/{postingId}`

Ashby's documented public endpoint returns the published postings for a job board rather than a single-posting endpoint. CareerPilot derives the board name only from a strictly validated user-supplied Ashby job URL, calls the fixed official API host with redirects disabled, caps the Ashby feed at 8 MiB (Greenhouse and Lever remain capped at 1 MiB), and selects only the unique record whose `jobUrl` or `applyUrl` matches the exact board and posting UUID. It does not enumerate the board into the user's saved jobs. Ambiguous or missing matches are not imported. The public feed provides job descriptions and links but not application-question schemas; users must review the employer form themselves.

No resume, candidate profile, application answers, cookies or third-party credentials are sent to these ATS APIs.

SmartRecruiters public postings are resolved only from direct `jobs.smartrecruiters.com` and `careers.smartrecruiters.com` URLs. The backend extracts the company identifier and numeric posting ID from the exact shared path and calls the fixed SmartRecruiters public Posting API host without API keys or OAuth credentials. The API response must match both the requested posting ID and company identifier; inactive postings are rejected. Job description, qualifications and additional-information sections are bounded and normalized. The resolver never uses authenticated access to internal postings. SmartRecruiters' Application API is a separate authenticated product and is not used for candidate submission. The original listing URL is retained by Android. The backend returns only bounded public job metadata.

The resolver also requires the documented active field to be present as a JSON boolean and equal to true; missing or incorrectly typed status is treated as unverifiable, while false is reported as no longer active. This avoids accepting a posting when publication state cannot be confirmed.


## Screenshot OCR API

\`POST /api/v1/jobs/ocr\` accepts authenticated \`multipart/form-data\` with repeated \`screenshots\` PNG/JPEG fields. The endpoint uses the same \`Authorization: Bearer <CAREERPILOT_APP_TOKEN>\` gate as matching. Tesseract OCR runs locally inside this backend container (English language pack); no external OCR provider receives the images.

Limits: 12 screenshots, 5 MiB per image, 24 MiB combined, and bounded OCR text. Images are decoded and normalized, then source, normalized and OCR output files are deleted from the temporary working directory after the request. The Android app asks the user to confirm the upload and displays the extracted text for review before saving. Configure Spring multipart limits in \`src/main/resources/application.properties\`. The Docker runtime installs \`tesseract-ocr\` and \`tesseract-ocr-eng\`; redeploy the backend image after merging this feature.
