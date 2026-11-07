# 5. Functional requirements

Release 1.0 has 54 functional requirements: 44 Must, 8 Should and 2 Could. Each uses "The system shall…" and is testable. Release 1.1+ requirements are listed at feature level and are refined before their release starts.

## 5.1 Authentication and account (AUTH)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-AUTH-01 | The system shall let a guest register with name, email and password. | Must |
| FR-AUTH-02 | The system shall reject a registration whose email is already in use. | Must |
| FR-AUTH-03 | The system shall authenticate a user with email and password and issue an access token and a refresh token. | Must |
| FR-AUTH-04 | The system shall keep a user signed in across sessions by rotating refresh tokens. | Must |
| FR-AUTH-05 | The system shall let a user log out, revoking the current refresh token. | Must |
| FR-AUTH-06 | The system shall let a user request a password-reset link by email and set a new password with a single-use token that expires after 30 minutes. | Must |
| FR-AUTH-07 | The system shall let a user view and update their name, email and password. | Must |
| FR-AUTH-08 | The system shall let a user set timezone, theme and notification preferences (push, email, in-app). | Must |
| FR-AUTH-09 | The system shall let a user export all their data as JSON. | Should |
| FR-AUTH-10 | The system shall let a user delete their account after re-entering their password. | Must |
| FR-AUTH-11 | The system shall restrict every private resource to its owner (server-side check). | Must |
| FR-AUTH-12 | The system shall let a user log out of all devices. | Could |

## 5.2 Tasks (TASK)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-TASK-01 | The system shall let a user create a task with title (required), description, priority, status and due date-time. | Must |
| FR-TASK-02 | The system shall let a user edit and delete their tasks. | Must |
| FR-TASK-03 | The system shall support priorities LOW, MEDIUM and HIGH, defaulting to MEDIUM. | Must |
| FR-TASK-04 | The system shall support statuses TODO, IN\_PROGRESS, COMPLETED and CANCELLED. | Must |
| FR-TASK-05 | The system shall record the completion time when a task is completed and clear it if reopened. | Must |
| FR-TASK-06 | The system shall let a user create, rename, colour and delete task categories, and assign one per task. | Must |
| FR-TASK-07 | The system shall let a user create subtasks one level deep under a task. | Must |
| FR-TASK-08 | The system shall let a user make a task recurring (daily, weekly on chosen days, monthly, yearly, every N units, with an optional end). | Must |
| FR-TASK-09 | The system shall filter tasks by status, priority, category and due-date range, in any combination. | Must |
| FR-TASK-10 | The system shall search task titles and descriptions using PostgreSQL full-text search, the same mechanism as notes. | Should |
| FR-TASK-11 | The system shall show overdue tasks distinctly. | Must |
| FR-TASK-12 | The system shall list tasks in pages, sorted by due date, priority or creation date. | Must |

## 5.3 Calendar (CAL)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-CAL-01 | The system shall let a user create an event with title, start, end, optional description, location and all-day flag. | Must |
| FR-CAL-02 | The system shall let a user edit and delete events. | Must |
| FR-CAL-03 | The system shall show day, week and month views. | Must |
| FR-CAL-04 | The system shall let a user make an event recurring with the same rules as tasks. | Must |
| FR-CAL-05 | When a recurring event is edited or deleted, the system shall ask whether it applies to this occurrence, this and following, or all occurrences. | Should |
| FR-CAL-06 | The system shall let a user link tasks to an event and see them from either side. | Should |
| FR-CAL-07 | The system shall warn, without blocking, when a new or changed event overlaps an existing one. | Should |
| FR-CAL-08 | The system shall show tasks with due dates in the calendar views. | Must |
| FR-CAL-09 | The system shall display all times in the user's configured timezone. | Must |

## 5.4 Notes (NOTE)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-NOTE-01 | The system shall let a user create a note with title and content. | Must |
| FR-NOTE-02 | The system shall let a user edit and delete notes. | Must |
| FR-NOTE-03 | The system shall search note titles and content. | Must |
| FR-NOTE-04 | The system shall let a user organise notes into categories. | Should |
| FR-NOTE-05 | The system shall let a user pin notes, and list pinned notes first. | Must |
| FR-NOTE-06 | The system shall support basic formatting in note content (Markdown). | Could |

## 5.5 Reminders and notifications (REM)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-REM-01 | The system shall let a user add one or more reminders to a task or event, absolute or relative (e.g. 30 minutes before). | Must |
| FR-REM-02 | The system shall hand a reminder to each enabled channel's provider within 60 seconds of its scheduled time (provider acceptance, Section 8.2). | Must |
| FR-REM-03 | The system shall register and unregister a mobile device for push notifications. | Must |
| FR-REM-04 | The system shall show an in-app notification list with read/unread state. | Must |
| FR-REM-05 | The system shall cancel pending reminders when their task is completed or deleted, or their event deleted. | Must |
| FR-REM-06 | The system shall let a user snooze a reminder by 10 minutes, 1 hour or until tomorrow. | Should |
| FR-REM-07 | The system shall mark a reminder as missed if it could not be delivered within 15 minutes, and show it in-app. | Must |

## 5.6 Dashboard (DASH)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-DASH-01 | The dashboard shall show today's date and a greeting in the user's timezone. | Must |
| FR-DASH-02 | The dashboard shall list tasks due today and overdue tasks. | Must |
| FR-DASH-03 | The dashboard shall list the next events (today and tomorrow). | Must |
| FR-DASH-04 | The dashboard shall show today's completed vs remaining task counts. | Must |
| FR-DASH-05 | The dashboard shall show upcoming reminders and pinned notes. | Must |
| FR-DASH-06 | The dashboard shall offer quick actions to add a task, event, note or reminder. | Must |
| FR-DASH-07 | The dashboard shall let a user complete a task without leaving it. | Must |
| FR-DASH-08 | Empty dashboard sections shall show guidance for the first action. | Should |

## 5.7 Later releases (feature level)

| Release | Requirement group |
| --- | --- |
| 1.1 | FR-GOAL: goals with target date, milestones, progress %, linked tasks · FR-HAB: habits with daily or weekly target, check-ins, streaks, reminders · FR-INBOX: quick capture, convert to task, event, note or reminder on user confirmation · FR-REVIEW: weekly summary of completed, postponed and upcoming items |
| 2.0 | FR-SHOP: lists, items, quantities, categories, purchased flag, templates · FR-RESP: recurring life responsibilities with history and owner · FR-HH: households, invitations, roles, shared lists, chores · FR-ANL: completion trends, habit consistency, goal progress · FR-TIME: life timeline · FR-EVID: progress evidence and export · FR-DEC: decision journal with revisit reminders |
| 3.0 | FR-PLAN: suggested daily schedule needing approval · FR-AUTO: user-defined rules (trigger, condition, action) · FR-LINK: cross-module links · FR-BAL: life-area balance observations · FR-VAULT: encrypted document store with expiry reminders · FR-WHATIF: sandboxed scenarios · FR-SYNC: offline edits and conflict resolution |
| 4.0 | FR-AI: natural-language commands that show a preview and need confirmation · FR-CALSYNC: Google and Outlook calendar sync |



---
[← Back to the Systems Analysis index](README.md)
