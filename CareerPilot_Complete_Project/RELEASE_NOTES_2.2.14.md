# CareerPilot 2.2.15

Version code: 38

## Import full job descriptions from screenshots

- Add Discover multi-image selection and Android Share support for full job-description screenshots.
- Stream user-selected PNG/JPEG images to the authenticated CareerPilot backend for local Tesseract OCR (no Base64 expansion).
- Enforce image-count, per-file, aggregate-byte, pixel, text, concurrency and processing-time limits.
- Join ordered OCR pages with bounded overlap handling and output length.
- Review/edit title, company, optional source URL and extracted description before saving.
- Save only reviewed text; AI Match remains an explicit user action.

## Privacy and boundaries

- Upload requires explicit confirmation after the user selects or shares screenshots.
- OCR runs in the configured CareerPilot backend; no third-party OCR provider receives images.
- Temporary original, normalized and OCR output files are deleted after request processing.
- This is user-provided screenshot intake, not LinkedIn/Naukri scraping or a partner API.
- No credentials, OTPs, cookies, private-page access or CAPTCHA bypass.
- Employer submission remains user-controlled.

## Validation and deployment

- Android and backend CI must pass for this exact candidate commit before merge.
- Physical-device validation remains required for single/multiple share, picker, consent/cancel, OCR review/edit/discard/save, offline/error behavior and AI Match.
- The backend Docker image includes Tesseract, but the live Render service has not been redeployed or verified. OCR will remain unavailable on the current deployed image until the service is redeployed with this Dockerfile.
- No production deployment or live provider API access is claimed.
