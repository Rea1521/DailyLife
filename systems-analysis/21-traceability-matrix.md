# 21. Requirements traceability matrix

Every Release 1.0 requirement traces forward to a use case, a design element, a code module and at least one test. The matrix is grouped by requirement; the Status column is updated as work completes and is checked in the release audit (Section 17.4).

| Requirements | Use case | Design | Module | Tests | Status |
| --- | --- | --- | --- | --- | --- |
| FR-AUTH-01, 02 | UC-01 Register | Seq. diagram 9.4a; APP\_USER, USER\_SETTINGS | auth | TC-001–003 | Not started |
| FR-AUTH-03, 04, 05, 12 | UC-02 Log in, UC-03 Log out | REFRESH\_TOKEN; token decision 11.3 | auth | TC-004–006, TC-SEC-04 | Not started |
| FR-AUTH-06 | UC-04 Reset password | PASSWORD\_RESET\_TOKEN; activity 9.3a | auth | TC-007, 008 | Not started |
| FR-AUTH-07, 08 | UC-05 Manage profile and settings | USER\_SETTINGS; W-10 | user | Integration tests | Not started |
| FR-AUTH-09, 10 | UC-06 Export or delete account | BR-20; W-10 | user | TC-024, 025, TC-R17 | Not started |
| FR-AUTH-11 | All UCs | BR-01; ownership in repositories | all | TC-SEC-01, 02 | Not started |
| FR-TASK-01–05, 11, 12 | UC-07 Manage tasks, UC-08 Complete task | TASK; state diagram 9.5; W-04, W-05 | tasks | TC-009–011 | Not started |
| FR-TASK-06, 07 | UC-07, UC-11 Manage categories | TASK\_CATEGORY; BR-02, BR-14 | tasks | TC-013 | Not started |
| FR-TASK-08 | UC-09 Manage recurring task | BR-05, BR-07; W-11 | tasks + common/recurrence | TC-012, TC-R10–R14 | Not started |
| FR-TASK-09, 10 | UC-10 Filter and search tasks | Index (user\_id, status, due\_at) | tasks | TC-014 | Not started |
| FR-CAL-01, 02, 09 | UC-12 Manage events | EVENT; BR-08; W-07 | calendar | TC-015 | Not started |
| FR-CAL-03, 08 | UC-13 View calendar | Event expansion BR-06; W-06 | calendar | E2E calendar journey | Not started |
| FR-CAL-04, 05 | UC-12 | BR-06, BR-07 | calendar + common/recurrence | TC-016, 017, TC-R01–R09 | Not started |
| FR-CAL-06, 07 | UC-14 Link task to event | TASK\_EVENT\_LINK; BR-09 | calendar | TC-018 | Not started |
| FR-NOTE-01–06 | UC-15 Manage notes | NOTE, NOTE\_CATEGORY; BR-15; W-08 | notes | TC-019, TC-SEC-07 | Not started |
| FR-REM-01, 05, 06 | UC-16 Set reminder | REMINDER; BR-10, BR-13 | notifications | TC-021 | Not started |
| FR-REM-02, 07 | UC-17 Deliver reminder | Seq. diagram 9.4b; BR-11, BR-12 | notifications | TC-020, 022, TC-R15, R16 | Not started |
| FR-REM-03 | UC-20 Register device | DEVICE\_TOKEN | notifications | Integration tests | Not started |
| FR-REM-04 | UC-18 View notifications | NOTIFICATION; W-09 | notifications | Integration tests | Not started |
| FR-DASH-01–08 | UC-19 View dashboard | DashboardService facade; BR-16; W-03 | dashboard | TC-023, TC-R18, E2E dashboard journey | Not started |
| NFR-01–05 | — | Section 14 | security config | TC-SEC-01–07 | Not started |
| NFR-06, 07, 21 | — | Indexes, no N+1 | all | k6 load test | Not started |
| NFR-08 | — | Scheduler design | notifications | Delivery metric | Not started |
| NFR-12 | — | TIMESTAMPTZ + IANA zones | common | TC-016, 023 | Not started |
| NFR-13–16 | — | Section 13 | web, mobile | Usability, axe, device matrix | Not started |
| NFR-17–19, 22 | — | Sections 11, 17 | all | CI gates | Not started |

**Features added in version 0.4**

| Requirements | Story | Design | Module | Tests | Status |
| --- | --- | --- | --- | --- | --- |
| FR-INBOX-01–04 | US-INBOX-01 | INBOX\_ITEM; W-13; BR-22 | inbox | TC-L01, L02 | Backend and web written; awaiting local test |
| FR-GOAL-01–06 | US-GOAL-01 | GOAL, GOAL\_MILESTONE, TASK.goal\_id; W-14; BR-24, 25 | goals, tasks | TC-L03–L05 | Backend and web written; awaiting local test |
| FR-HAB-01–05 | US-HAB-01 | HABIT, HABIT\_LOG; W-15, W-03; BR-26, 27 | habits | TC-L06–L08 | Backend and web written; awaiting local test |
| FR-RESP-01–06 | US-RESP-01 | RESPONSIBILITY, RESPONSIBILITY\_HISTORY; W-16; BR-28; DEC-17 | responsibilities, tasks, notifications | TC-L09–L11 | Backend and web written; awaiting local test |
| FR-PLAN-01–06 | US-PLAN-01 | TASK.estimated\_minutes; W-17; BR-23, 29 | planner, tasks, calendar | TC-L12, L13 | Backend and web written; awaiting local test |
| FR-REVIEW-01–04 | US-REVIEW-01 | Computed, no table; W-18; BR-30 | review | TC-L14 | Backend and web written; awaiting local test |



---
[← Back to the Systems Analysis index](README.md)
