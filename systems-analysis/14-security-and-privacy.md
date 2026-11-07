# 14. Security and privacy

DailyLife holds personal schedules and notes, so the biggest risk is one user seeing another's data. The design answers each CIA goal and each STRIDE threat with a named control and a test.

## 14.1 CIA objectives

| Goal | What it means here | Main controls |
| --- | --- | --- |
| Confidentiality | Only the owner reads their tasks, events, notes | Ownership in every query, TLS, hashed secrets, no personal data in logs |
| Integrity | Data changes only through valid, authorised requests | Server validation, DB constraints, ETags, audit timestamps |
| Availability | Service and reminders keep working | Health checks, uptime monitor, backups, rate limiting |

## 14.2 Threat model (STRIDE)

| Threat | Example against DailyLife | Control | Test |
| --- | --- | --- | --- |
| Spoofing | Credential stuffing on /auth/login | Rate limit, generic errors, BCrypt cost 12, optional email alert on new device | TC-SEC-03 |
| Tampering | Changing userId in a request body to write into another account | user\_id only from the token (BR-01); DTOs without userId | TC-SEC-01 |
| Repudiation | "I didn't delete that" | created\_at / updated\_at on every row; structured logs with requestId | Log review |
| Information disclosure | IDOR: GET /tasks/{someone-else's-id} | Repository queries always filter by user\_id; 404 for not-yours | TC-SEC-01, 02 on every endpoint |
| Information disclosure | Stolen refresh token from browser storage | httpOnly cookie on web, secure store on mobile; rotation with reuse detection | TC-SEC-04 |
| Denial of service | Flooding reset emails | Rate limit per IP and email; queue cap | TC-SEC-05 |
| Elevation of privilege | Calling admin scripts or actuator endpoints | Actuator restricted to /health; admin ops not exposed in 1.0 | TC-SEC-06 |
| XSS | Script inside a note rendered as Markdown | Sanitise rendered Markdown (DOMPurify); Content-Security-Policy | TC-SEC-07 |

Also applied: OWASP ASVS Level 1 checklist, dependency scanning (Dependabot + OWASP Dependency-Check in CI), secrets only in environment variables, and secret scanning on GitHub.

## 14.3 POPIA compliance

| POPIA condition | DailyLife measure |
| --- | --- |
| Accountability | Rea is the responsible party and information officer for the private beta; a privacy policy names a contact email |
| Processing limitation and purpose | Collect only name, email, password hash and the user's own content, only to provide the service; no selling or ad tracking |
| Further processing | Analytics and AI features (2.0+) use a user's data only for that user, opt-in for anything new |
| Information quality | Users edit their own profile and content at any time |
| Openness | Plain-language privacy notice at sign-up; notice of the operators used (hosting, email, FCM) |
| Security safeguards | Section 14.2 controls; breach notification to the Information Regulator and affected users as soon as reasonably possible |
| Data subject participation | Export (FR-AUTH-09) and deletion (FR-AUTH-10, BR-20); correction through the UI |
| Cross-border transfer | Hosting and FCM may be outside South Africa; the privacy notice discloses this and providers are chosen for adequate protection |

*This is an engineering checklist, not legal advice. Confirm it against the Act or with someone qualified before the public launch.*



---
[← Back to the Systems Analysis index](README.md)
