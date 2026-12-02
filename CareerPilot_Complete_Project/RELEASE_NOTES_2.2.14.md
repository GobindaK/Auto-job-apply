# CareerPilot 2.2.14

Version code: 37

## Import full job descriptions from screenshots

- Add a Discover action to select multiple job screenshots in order.
- Support Android Share for one image or multiple images directly from LinkedIn or another app.
- Upload selected PNG/JPEG screenshots securely to the CareerPilot backend for Tesseract OCR; temporary server files are deleted after processing.
- Join OCR text across pages, suppress repeated overlap lines, and bound the combined description.
- Show a review/edit dialog for title, company, optional listing URL, and extracted description before saving.
- Save the reviewed text as an imported job and use the existing user-initiated AI match flow.
- Add unit tests for page order, overlapping lines, duplicate bullets, empty pages, and output bounds.

## Privacy and matching

- Images are uploaded only after the user selects or shares them. OCR runs on the CareerPilot backend; temporary image and OCR files are removed after processing.
- Only the reviewed job description is saved. The matching backend receives job text only when the user explicitly runs AI Match.
- LinkedIn/Naukri pages are not scraped or accessed behind login; screenshots are user-supplied.
- Employer submission remains user-controlled.

## Verification status

- CI should build and run unit tests for this branch before merge.
- Manual Android checks remain required: share one screenshot, share multiple screenshots, gallery multi-select, OCR review/edit, save, and run AI Match.
