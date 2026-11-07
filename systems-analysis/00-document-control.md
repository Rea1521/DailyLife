# 0. Document control

This specification is the analysis and design baseline for DailyLife. Development (Part 2) starts only after it is reviewed. It merges ChatGPT's concept, Phase 1 spec, unique-features list and two Systems Analyst plans with the IFM03B3 (Pressman) gaps: estimation, risk, configuration management, quality, metrics, support and process improvement.

| Item | Value |
| --- | --- |
| Product | DailyLife — personal life-management platform |
| Document | Systems Analysis & Design Specification (SRS + design + project plan) |
| Version | 0.3 (working draft, not yet the SRS v1.0 baseline) |
| Analyst / developer | Reabetswe Mahlangu (solo) |
| Method reference | Pressman & Maxim, *Software Engineering: A Practitioner's Approach* (IFM03B3) |

**How to use it.** Sections 1–8 say *what* the system must do (requirements). Sections 9–14 say *how* it will be built (design). Sections 15–20 say *how the project is run* (management, quality, support). Section 21 links every requirement to its design and test.

**Assumptions taken where the source plans disagreed:**

- Release 1.0 is the Phase 1 core: accounts, dashboard, tasks, calendar, notes and reminders. Goals, habits, the Life Inbox and the weekly review (pulled into v1 by the later plans) become Release 1.1, not dropped.
- Shopping lists move out of the mobile phase and into Release 2.0, where the scope tables put them.
- Web is built first; mobile reaches parity on the same API before Release 1.0 ships.
- Requirement IDs use the module-prefixed style (FR-TASK-01), not FR-001, because it scales across modules.

**Revision history**

| Version | Date | Change |
| --- | --- | --- |
| 0.3 | 8 Nov 2026 | Release 1.0 moved to 25 Nov 2026 with reduced scope (15.5, DEC-14); hosting on Render + Neon in Frankfurt (DEC-10); Brevo email (DEC-09); in-memory reminder timer (DEC-05); Expo internal distribution and on-device reminders (DEC-12, DEC-13); deployment and component views redrawn |
| 0.2 | 8 Nov 2026 | Review fixes: decision register (22), reminder delivery guarantees (8.2), recurrence edge cases (8.3, TC-R), deletion and retention (8.4), web/mobile auth flow (11.5), Release 1.0 gates (2.1), dashboard degradation, task full-text search, admin operations (20.4), differentiation metrics (19); effort baseline set at 454 h |
| 0.1 | 8 Nov 2026 | First complete draft |



---
[← Back to the Systems Analysis index](README.md)
