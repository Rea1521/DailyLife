# 6. Non-functional requirements

Every NFR has a metric and a way to check it. The figures are targets for Release 1.0; Section 19 tracks them after launch.

| ID | Category | Requirement | Metric | How verified |
| --- | --- | --- | --- | --- |
| NFR-01 | Security | Private resources are reachable only by their owner | 0 successful cross-user reads or writes | Automated IDOR tests on every endpoint |
| NFR-02 | Security | Passwords hashed with BCrypt (cost ≥ 12) or Argon2id; never logged or returned | 0 plaintext passwords in DB, logs or responses | Code review + log scan |
| NFR-03 | Security | Access tokens expire in ≤ 15 min; refresh tokens rotate, are stored hashed and expire in ≤ 30 days | Config values | Integration tests |
| NFR-04 | Security | Login, register and reset are rate-limited | ≤ 5 attempts per minute per IP and email, then HTTP 429 | Automated test |
| NFR-05 | Security | All traffic over HTTPS (TLS 1.2+) | 100% of endpoints | SSL Labs grade A |
| NFR-06 | Performance | Common API calls are fast under normal load | p95 < 500 ms at 50 concurrent users, excluding external services | k6 load test |
| NFR-07 | Performance | Dashboard loads quickly | First load < 3 s on a 4G connection; dashboard API p95 < 300 ms | Lighthouse + k6 |
| NFR-08 | Reliability | Reminders are delivered on time | ≥ 99% accepted by the provider within 60 s of schedule (stage 2, Section 8.2) | Reminder delivery log metric |
| NFR-09 | Availability | Production API is available | ≥ 99.5% per month after public launch | Uptime monitor |
| NFR-10 | Recoverability | Data can be restored | Daily backups kept 7 days; RPO ≤ 24 h; RTO ≤ 4 h | Quarterly restore drill |
| NFR-11 | Data integrity | Invalid records cannot be stored | Constraints for FK, enums, end > start, unique email | Migration review + tests |
| NFR-12 | Time handling | Timestamps are stored in UTC and shown in the user's IANA timezone, including recurrence across DST zones | Correct results for Africa/Johannesburg and a DST zone such as Europe/London | Unit tests |
| NFR-13 | Usability | A new user creates their first task quickly | < 60 s from first login, with no help needed, for 4 of 5 testers | Usability test |
| NFR-14 | Accessibility | Interfaces follow WCAG 2.2 AA | 0 critical axe violations; contrast ≥ 4.5:1; full keyboard navigation on web | axe + manual check |
| NFR-15 | Responsiveness | Web works from 360 px to 1920 px wide | No horizontal scroll; all actions reachable | Manual device matrix |
| NFR-16 | Compatibility | Supported clients | Last 2 versions of Chrome, Edge, Firefox and Safari; Android 10+; iOS 16+ | Device matrix test |
| NFR-17 | Maintainability | Modules are separated and code is tested | Backend line coverage ≥ 70% (services ≥ 85%); no module reads another module's repository | JaCoCo + ArchUnit test |
| NFR-18 | Maintainability | API is documented | 100% of endpoints in OpenAPI with examples | Swagger UI check in CI |
| NFR-19 | Observability | Errors are logged consistently | Structured JSON logs with a request ID; no personal data in logs | Log review |
| NFR-20 | Privacy (POPIA) | Personal data is minimised and deletable | Only name, email and the user's content collected; hard deletion within 30 days of account deletion | Deletion test + data inventory |
| NFR-21 | Scalability | Release 1.0 handles growth without redesign | 1,000 registered users and 100 concurrent users on one API instance | Load test |
| NFR-22 | Portability | The backend runs the same everywhere | Docker image runs locally, in CI and in production with only environment variables changing | CI pipeline |



---
[← Back to the Systems Analysis index](README.md)
