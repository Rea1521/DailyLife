# 7. User stories and acceptance criteria

Release 1.0 is delivered as 18 user stories in 6 epics. Each story becomes a GitHub issue. Acceptance criteria are written as Given–When–Then, and each criterion becomes at least one test case. Story points use a Fibonacci scale (1, 2, 3, 5, 8) and feed the estimate in Section 15.

| Story | As a… I want… so that… | Pts | Requirements |
| --- | --- | --- | --- |
| US-AUTH-01 Register | guest, create an account, to keep my data private | 3 | FR-AUTH-01, 02 |
| US-AUTH-02 Log in / out | user, sign in and out securely and stay signed in | 5 | FR-AUTH-03, 04, 05 |
| US-AUTH-03 Reset password | user, recover access when I forget my password | 5 | FR-AUTH-06 |
| US-AUTH-04 Profile & settings | user, set my timezone, theme and notifications | 3 | FR-AUTH-07, 08 |
| US-AUTH-05 Export & delete | user, take my data or remove my account | 5 | FR-AUTH-09, 10 |
| US-TASK-01 Create & edit task | user, record what I need to do | 3 | FR-TASK-01–05 |
| US-TASK-02 Categories & subtasks | user, organise and break down tasks | 5 | FR-TASK-06, 07 |
| US-TASK-03 Recurring task | user, not re-enter routine tasks | 8 | FR-TASK-08 |
| US-TASK-04 Filter & search | user, focus on what matters now | 3 | FR-TASK-09–12 |
| US-CAL-01 Create event | user, plan appointments | 3 | FR-CAL-01, 02, 09 |
| US-CAL-02 Calendar views | user, see my day, week and month | 8 | FR-CAL-03, 08 |
| US-CAL-03 Recurring event | user, add a weekly lecture once | 8 | FR-CAL-04, 05 |
| US-CAL-04 Link & conflicts | user, connect tasks to events and spot clashes | 5 | FR-CAL-06, 07 |
| US-NOTE-01 Notes | user, save, find and pin information | 5 | FR-NOTE-01–06 |
| US-REM-01 Set reminder | user, be reminded before a task or event | 5 | FR-REM-01, 05 |
| US-REM-02 Receive reminder | user, get reminders on my phone, email or in-app | 8 | FR-REM-02, 03, 04, 06, 07 |
| US-DASH-01 Daily overview | user, see my day at a glance | 5 | FR-DASH-01–05, 08 |
| US-DASH-02 Quick actions | user, add or complete things from the dashboard | 3 | FR-DASH-06, 07 |

Total: 90 story points.

## Acceptance criteria (key stories)

**US-AUTH-01 Register**

- Given a valid name, a unique email and a password of 10+ characters, when I submit, then my account is created, I receive 201, and the password is stored only as a hash.
- Given an email that already exists, when I submit, then I receive 409 and a message that does not reveal account details beyond "email in use".
- Given a missing or invalid field, when I submit, then I receive 422 with a per-field error.

**US-AUTH-02 Log in / out**

- Given correct credentials, when I log in, then I receive an access token (≤ 15 min) and a refresh token.
- Given a wrong password, when I log in, then I receive 401 with a generic message; the 6th attempt within a minute receives 429.
- Given I log out, when the old refresh token is used, then it is rejected.
- Given a refresh token that was already used once, when it is reused, then all of that user's refresh tokens are revoked (theft detection).

**US-AUTH-03 Reset password**

- Given any email, when I request a reset, then the response is the same whether or not the account exists.
- Given a valid token under 30 minutes old, when I set a new password, then the password changes, the token cannot be used again, and all sessions are revoked.

**US-TASK-01 Create & edit task**

- Given a title, when I save, then the task belongs to me, defaults to MEDIUM and TODO, and appears in my list.
- Given an empty title, when I save, then I receive 422 "Title is required".
- Given I complete a task, then status = COMPLETED, completedAt is set, and dashboard counts update.
- Given another user's task ID, when I request, update or delete it, then I receive 404 (no existence leak).

**US-TASK-03 Recurring task**

- Given a task repeating "weekly on Mon and Wed", when I complete Monday's occurrence, then Wednesday's occurrence appears with the same title, priority and category.
- Given a recurrence with an end date, when the end date passes, then no new occurrences are created.

**US-CAL-01 Create event**

- Given an end before the start, when I save, then I receive 422.
- Given I set my timezone to Africa/Johannesburg and create an event at 09:00, then it is stored as 07:00 UTC and shown at 09:00.

**US-CAL-04 Link & conflicts**

- Given an event overlapping an existing one, when I save, then it is saved and the response includes a conflict warning listing the overlapping event.

**US-REM-02 Receive reminder**

- Given a reminder at 18:00 with push enabled and a registered device, then a push arrives by 18:01.
- Given push fails and email is enabled, then an email is sent instead.
- Given the task is completed before 18:00, then no reminder is sent.

**US-DASH-01 Daily overview**

- Given I have 3 tasks due today (1 completed) and 1 overdue, then the dashboard shows 4 tasks to look at and "1 of 3 done today".
- Given a new account with no data, then each section shows a prompt to create the first item.



---
[← Back to the Systems Analysis index](README.md)
