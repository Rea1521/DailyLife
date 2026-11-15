# 18. Quality assurance and test plan

Quality is built in through reviews, automated tests in CI and acceptance testing against each story. Verification asks "are we building it right?" (reviews, unit and integration tests). Validation asks "are we building the right thing?" (usability tests and UAT with real users).

## 18.1 SQA activities

| Activity | When | Standard |
| --- | --- | --- |
| Requirements review | End of Increment 0 | Each FR/NFR is clear, testable, prioritised and traceable |
| Design review | Before each increment | Diagram and API contract match the requirements |
| Code review | Every PR | Self-review checklist: ownership check, validation, tests, no secrets, no N+1 queries |
| Static analysis | Every CI run | Checkstyle/Spotless (Java), ESLint + Prettier + tsc (TS), SonarLint |
| Defect tracking | Continuous | GitHub issues labelled bug + severity (S1 critical … S4 cosmetic) |

## 18.2 Test levels

| Level | Scope | Tools | Target |
| --- | --- | --- | --- |
| Unit | Services, recurrence engine, mappers, validators | JUnit 5, Mockito, AssertJ | Services ≥ 85% line coverage |
| Integration | Controllers + real PostgreSQL + Flyway | Spring Boot Test, Testcontainers, MockMvc | Every endpoint: happy path, validation, 401, not-yours 404 |
| Architecture | Module boundaries | ArchUnit | No cross-module repository access |
| Web component | Forms, lists, state | Vitest, React Testing Library, MSW | Critical components |
| End-to-end | Key journeys on web | Playwright | Register → add task → complete → dashboard; recurring event; reminder in-app |
| Mobile | Screens and flows | Jest + React Native Testing Library; manual device matrix | Android 10+ and iOS 16+ devices |
| Security | IDOR, auth, rate limits, headers | Integration tests + OWASP ZAP baseline scan | 0 high findings |
| Performance | API under load | k6 | NFR-06, NFR-07 |
| Accessibility | Web screens | axe, keyboard-only pass | NFR-14 |
| Usability | 5 testers, scripted tasks | Observation + SUS questionnaire | SUS ≥ 70; NFR-13 |
| UAT | Every Must story | Testers follow acceptance criteria | All pass before Release 1.0 |

## 18.3 Release 1.0 test cases (core set)

| ID | Scenario | Expected result | Req |
| --- | --- | --- | --- |
| TC-001 | Register with valid details | 201; user created; password stored hashed | FR-AUTH-01 |
| TC-002 | Register with existing email (different case) | 409 | FR-AUTH-02, BR-17 |
| TC-003 | Register with 6-character password | 422, field error on password | BR-17 |
| TC-004 | Login with correct credentials | 200; access and refresh tokens issued | FR-AUTH-03 |
| TC-005 | Login wrong password 6 times in 1 minute | 401 × 5, then 429 | NFR-04 |
| TC-006 | Reuse a spent refresh token | 401; all tokens in the family revoked | BR-18 |
| TC-007 | Reset password with an expired token (31 min) | 400 "link expired" | FR-AUTH-06 |
| TC-008 | Forgot-password for an unknown email | 202, same response as a known email | FR-AUTH-06 |
| TC-009 | Create task with title only | 201; MEDIUM, TODO, owned by caller | FR-TASK-01, 03 |
| TC-010 | Create task with empty title | 422 "Title is required" | FR-TASK-01 |
| TC-011 | Complete task | COMPLETED; completedAt set; dashboard count +1 | FR-TASK-05 |
| TC-012 | Complete Monday occurrence of a Mon/Wed task | Wednesday occurrence created | FR-TASK-08, BR-05 |
| TC-013 | Create subtask under a subtask | 422 | BR-02 |
| TC-014 | Filter HIGH + TODO + category | Only matching tasks | FR-TASK-09 |
| TC-015 | Create event with end before start | 422 | BR-08 |
| TC-016 | Weekly 09:00 event across a DST change (Europe/London) | Still 09:00 local each week | BR-07, NFR-12 |
| TC-017 | Edit one occurrence of a recurring event | Only that date changes | FR-CAL-05, BR-06 |
| TC-018 | Create overlapping event | 201 with conflicts\[\] listing the overlap | FR-CAL-07 |
| TC-019 | Search notes for a word in the content | Matching notes returned, pinned first | FR-NOTE-03, BR-15 |
| TC-020 | Reminder due at 18:00, push enabled | Push received by 18:01; status SENT | FR-REM-02 |
| TC-021 | Complete a task before its reminder | Reminder CANCELLED; nothing sent | FR-REM-05 |
| TC-022 | Reminder not deliverable for 15 min | Status MISSED; shown in-app | FR-REM-07 |
| TC-023 | Dashboard at 23:30 Johannesburg time | "Today" uses the SAST date, not UTC | BR-16 |
| TC-SEC-01 | User B GETs, PATCHes and DELETEs user A's task, event, note, reminder | 404 for every call; data unchanged | FR-AUTH-11, NFR-01 |
| TC-SEC-02 | User B sends userId of A in a create body | Ignored; record owned by B | BR-01 |
| TC-SEC-03 | Credential stuffing simulation | Rate limit triggers; no account details leaked | NFR-04 |
| TC-SEC-04 | Read refresh token from JavaScript on web | Not accessible (httpOnly) | Section 11.3 |
| TC-SEC-05 | 20 forgot-password calls in a minute | 429 after limit | NFR-04 |
| TC-SEC-06 | Call /actuator/env | 404 or 401 | Section 14.2 |
| TC-SEC-07 | Note containing `<script>` rendered | Script not executed | Section 14.2 |
| TC-024 | Delete account, then try to log in | 401; data hard-deleted after 30 days | FR-AUTH-10, BR-20 |
| TC-025 | Export data | JSON with all tasks, events, notes, settings | FR-AUTH-09 |

**Recurrence test cases** (table-driven unit tests on the recurrence engine plus API integration tests; rules in Section 8.3)

| ID | Scenario | Expected result |
| --- | --- | --- |
| TC-R01 | Edit the title of one occurrence of a weekly event | Only that date changes; exception row created |
| TC-R02 | Edit the time of the whole series | Future occurrences move; past exceptions unchanged |
| TC-R03 | "This and following" from week 5 of a 10-week series | Series A ends after week 4; series B starts week 5 with the new values |
| TC-R04 | Delete one occurrence | That date disappears (EXDATE); the rest remain |
| TC-R05 | Change the series timezone from Africa/Johannesburg to Europe/London | Future occurrences keep 09:00 local in London; past ones unchanged |
| TC-R06 | Daily 02:30 event in Europe/London on the spring-forward day | Occurrence shown at 03:30 that day only |
| TC-R07 | Daily 01:30 event in Europe/London on the fall-back day | Exactly one occurrence, at the first 01:30 |
| TC-R08 | Monthly on day 31, Jan–Jun | Occurs in Jan, Mar, May only; "last day of month" option gives Jan 31, Feb 28, Mar 31, Apr 30, May 31, Jun 30 |
| TC-R09 | Yearly on 29 Feb starting 2028 | Occurs in 2028 and 2032, not in 2029–2031 |
| TC-R10 | Weekly with UNTIL = Fri; completed on Fri | No new occurrence; series shown as ended |
| TC-R11 | COUNT=3 with one skip | Ends after the third completed or skipped occurrence |
| TC-R12 | Daily task completed 3 days late | Exactly one new occurrence, due tomorrow; no backlog |
| TC-R13 | Daily task left overdue for 3 days | Still one open occurrence, marked overdue; nothing new created |
| TC-R14 | Skip an occurrence | Marked skipped; next occurrence created; reminders moved to it |
| TC-R15 | Reminder retried after an unknown FCM result | User receives one notification (same message ID) |
| TC-R16 | Backend down from 17:55 to 18:20, reminders at 18:00 and 18:10 | 18:10 sent at restart; 18:00 marked MISSED and shown in-app |
| TC-R17 | Account deletion requested with 3 pending reminders | All 3 cancelled at once; refresh and device tokens revoked |
| TC-R18 | Events module fails during a dashboard call | 200 with partial: true; tasks and notes sections still returned |

**Test cases for the features added in version 0.4**

| ID | Scenario | Expected result | Req |
| --- | --- | --- | --- |
| TC-L01 | Capture three inbox items; convert one each to a task, an event and a note | Each target exists with the captured text; the inbox is empty | FR-INBOX-01–03 |
| TC-L02 | Convert an item that was already sorted; convert to an event without times | 409; 422 | FR-INBOX-03 |
| TC-L03 | Goal with 2 milestones and 1 task; tick one milestone, complete the task | Progress 33%, then 67% | FR-GOAL-04, BR-24 |
| TC-L04 | Link a task, then delete the goal | 204; the task remains with no goal | FR-GOAL-06, BR-25 |
| TC-L05 | Link another user's task to my goal; open another user's goal | 404; 404 | FR-AUTH-11 |
| TC-L06 | Check a daily habit in for today and yesterday, then undo today | Streak 1, then 2, then 1; a second check-in for the same day changes nothing | FR-HAB-02, 03, BR-26 |
| TC-L07 | Check in for tomorrow | 422 | BR-26 |
| TC-L08 | Streak rules, table-driven: today pending, missed yesterday, weekly target met and missed, week starts Monday | Values match BR-27 | BR-27 |
| TC-L09 | Monthly responsibility with a reminder 1 day before; mark done | Backing task and reminder exist; history has 1 entry; next due is a month later; the reminder follows the new task | FR-RESP-01–05 |
| TC-L10 | Skip the backing task from the task list; then delete the responsibility | History gains a skipped entry; the open task is deleted | FR-RESP-04, 06, BR-28 |
| TC-L11 | One-off responsibility: mark done twice; then set a new due date | Second attempt 409; it is scheduled again | FR-RESP-06 |
| TC-L12 | Planner rule, table-driven: around events, before a due time, late flag, no room, ended day | Placements match BR-29; nothing overlaps | FR-PLAN-01–03, BR-29 |
| TC-L13 | Suggest a plan with a lecture 09:00–11:00 and a 60-minute task; accept it; suggest again | Block is 60 minutes and clear of the lecture; nothing saved before accepting; afterwards an event is linked to the task and it is not suggested again | FR-PLAN-01, 04, 06 |
| TC-L14 | Weekly review after completing 1 task, with a habit, a goal, an inbox item and a responsibility due | Completed 1; per-day counts sum to 1; each section lists its item; the week before shows 0 and is not current | FR-REVIEW-01–04, BR-30 |

## 18.4 Exit criteria for Release 1.0

- All Must test cases pass, with no open S1 or S2 defects.
- NFR-01 to NFR-08 and NFR-14 verified.
- UAT signed off by at least 3 testers, with SUS ≥ 70.



---
[← Back to the Systems Analysis index](README.md)
