# CareerPilot 2.2.9

Version code: 32

## Adaptive navigation

- Integrate mainline adaptive navigation for enlarged system font scales.
- Compute the expanded-navigation policy before applying the orientation so first render uses the correct one- or two-row layout.
- Keep all four destinations, selected-state accessibility announcements and touch feedback.

## Safer application-route handoff

- Use an employer application URL only after explicit user verification; otherwise fall back to the original safe listing URL.
- Display a successful browser handoff as **ROUTE OPENED · NOT SUBMITTED**.
- Display failed handoff as **ROUTE NOT OPENED · RETRY AVAILABLE**, retain a safe failure reason and expose a retry action.
- Do not change the tracker to Applied when a browser is opened. CareerPilot cannot observe or confirm the employer's final submission.

## Validation

- Add pure-Java tests for verified-route selection, safe listing fallback, missing/unsafe routes, route-opened wording and retry labels.
- Android and backend CI must pass on the exact candidate commit.
- Physical-device font-scale and LinkedIn/Naukri share → draft → handoff checks remain manual release gates.
- APK remains debug-signed until a stable release keystore is configured.
