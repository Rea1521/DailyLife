# 0. Document control

This specification is the analysis and design baseline for DailyLife. It defines the product, its requirements and design, and how the project is planned, controlled, tested and supported. Development starts only after the baseline is approved at gate G0.

| Item | Value |
| --- | --- |
| Product | DailyLife — personal life-management platform |
| Document | Systems Analysis & Design Specification (SRS + design + project plan) |
| Version | 0.4 (working draft, not yet the SRS v1.0 baseline) |
| Analyst / developer | Reabetswe Mahlangu (solo) |
| Standards applied | *ISO/IEC/IEEE 29148-style requirements · UML 2.5 models · RFC 5545 recurrence · OWASP ASVS Level 1* |

**How to use it.** Sections 1–8 say *what* the system must do (requirements). Sections 9–14 say *how* it will be built (design). Sections 15–20 say *how the project is run* (management, quality, support). Section 21 links every requirement to its design and test.

**Key scope decisions:**

- Release 1.0 is the daily core: accounts, dashboard, tasks, calendar, notes and reminders. On 14 November 2026 the Life Inbox, goals, habits, the Life Responsibilities Tracker, the Smart Daily Planner and the weekly review were brought into Release 1.0 (DEC-15).
- Shopping lists, households and analytics are scheduled for Release 2.0.
- Web is built first; mobile reaches parity on the same API before Release 1.0 ships.
- Requirement IDs are module-prefixed (FR-TASK-01) so they stay stable as modules are added.

**Revision history**

| Version | Date | Change |
| --- | --- | --- |
| 0.4 | 15 Nov 2026 | Six features brought into Release 1.0 (DEC-15): Life Inbox, goals, habits, Life Responsibilities Tracker, Smart Daily Planner, weekly review. New requirements (5.7–5.12), stories, business rules (8.6), tables (10.1), endpoints (12.2), screens W-13 to W-18, test cases (18.3) and traceability rows; visual design updated to the approved design (DEC-16); responsibilities backed by tasks (DEC-17); one origin for web and API (DEC-18); plan impact in 15.5 |
| 0.3 | 8 Nov 2026 | Release 1.0 moved to 25 Nov 2026 with reduced scope (15.5, DEC-14); hosting on Render + Neon in Frankfurt (DEC-10); Brevo email (DEC-09); in-memory reminder timer (DEC-05); Expo internal distribution and on-device reminders (DEC-12, DEC-13); deployment and component views redrawn |
| 0.2 | 8 Nov 2026 | Added decision register (22), reminder delivery guarantees (8.2), recurrence edge cases (8.3, TC-R), deletion and retention (8.4), web/mobile auth flow (11.5), Release 1.0 gates (2.1), dashboard degradation, task full-text search, admin operations (20.4), differentiation metrics (19); effort baseline set at 454 h |
| 0.1 | 8 Nov 2026 | First complete draft |



---
[← Back to the Systems Analysis index](README.md)
