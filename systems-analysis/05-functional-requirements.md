# 5. Functional requirements

Release 1.0 has 85 functional requirements: 65 Must, 18 Should and 2 Could. Each uses "The system shall…" and is testable. Release 1.1+ requirements are listed at feature level and are refined before their release starts.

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

## 5.7 Life Inbox (FR-INBOX)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-INBOX-01 | The system shall let a user capture a thought as one line of text (up to 1000 characters). | Must |
| FR-INBOX-02 | The system shall list unsorted items newest first and show how many are waiting. | Must |
| FR-INBOX-03 | The system shall turn an item into a task, an event or a note only when the user chooses the type, and then remove it from the inbox. | Must |
| FR-INBOX-04 | The system shall let a user edit or delete an unsorted item. | Should |

## 5.8 Goals (FR-GOAL)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-GOAL-01 | The system shall let a user create, edit and delete a goal with a title, a description and an optional target date. | Must |
| FR-GOAL-02 | The system shall let a user add, tick off and remove milestones on a goal. | Must |
| FR-GOAL-03 | The system shall let a user link and unlink existing tasks, and create a new task directly under a goal. | Must |
| FR-GOAL-04 | The system shall show each goal's progress as a percentage (BR-24). | Must |
| FR-GOAL-05 | The system shall let a user mark a goal active, achieved or archived. | Should |
| FR-GOAL-06 | Deleting a goal shall keep its linked tasks (BR-25). | Must |

## 5.9 Habits (FR-HAB)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-HAB-01 | The system shall let a user create a habit that is done every day or a set number of days a week (1 to 7). | Must |
| FR-HAB-02 | The system shall let a user check a habit in, or undo the check-in, for today or a past day (BR-26). | Must |
| FR-HAB-03 | The system shall show each habit's current and best streak (BR-27). | Must |
| FR-HAB-04 | The system shall let a user archive, restore and delete a habit. | Should |
| FR-HAB-05 | The dashboard shall show active habits with the last seven days for check-in. | Should |

## 5.10 Life Responsibilities Tracker (FR-RESP)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-RESP-01 | The system shall let a user record a responsibility with a name, category, optional amount, notes, next due date and optional repeat rule. | Must |
| FR-RESP-02 | Each responsibility shall be backed by a task, so it appears in the task list, on the dashboard and in reminders (DEC-17). | Must |
| FR-RESP-03 | Marking a responsibility done shall record a history entry and move a repeating one to its next due date. | Must |
| FR-RESP-04 | Completing or skipping the backing task from the task list shall be recorded in the same history (BR-28). | Must |
| FR-RESP-05 | The system shall let a user set a reminder 0 to 7 days before the due date when creating a responsibility. | Should |
| FR-RESP-06 | A finished one-off responsibility shall be schedulable again with a new due date; deleting a responsibility shall remove its open task. | Should |

## 5.11 Smart Daily Planner (FR-PLAN)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-PLAN-01 | The system shall suggest a time for each open task that is due on the day or overdue, using the free time between the day's events (BR-29). | Must |
| FR-PLAN-02 | The system shall place tasks by priority and then due time, finish a task before its due time when a gap allows, and flag it as late when none does. | Must |
| FR-PLAN-03 | The system shall report tasks that do not fit instead of dropping or overlapping them. | Must |
| FR-PLAN-04 | The system shall save nothing until the user accepts; each accepted block becomes a calendar event linked to its task (BR-23). | Must |
| FR-PLAN-05 | The system shall let a user set the time a task needs (5 to 480 minutes); tasks without it count as 30 minutes. | Should |
| FR-PLAN-06 | A task that already has time blocked on the day shall not be suggested again. | Should |

## 5.12 Weekly life review (FR-REVIEW)

| ID | Requirement | Priority |
| --- | --- | --- |
| FR-REVIEW-01 | The system shall summarise a week (BR-30): tasks completed, completed per day, and the change from the week before. | Must |
| FR-REVIEW-02 | The review shall list open overdue tasks, and the tasks, events and responsibilities coming in the next week. | Must |
| FR-REVIEW-03 | The review shall show each habit's count against its target with its streak, each active goal's progress, and the number of inbox items waiting. | Should |
| FR-REVIEW-04 | The system shall let a user view earlier weeks. | Should |

## 5.13 Later releases (feature level)

| Release | Requirement group |
| --- | --- |
| 1.1 | FR-HAB-06: habit reminders · FR-REVIEW-05: weekly summary email · FR-INBOX-05: suggested type for a captured item · FR-PLAN-07: planning hours as a user setting |
| 2.0 | FR-SHOP: lists, items, quantities, categories, purchased flag, templates · FR-HH: households, invitations, roles, shared lists, chores · FR-ANL: completion trends, habit consistency, goal progress · FR-TIME: life timeline · FR-EVID: progress evidence and export · FR-DEC: decision journal with revisit reminders |
| 3.0 | FR-AUTO: user-defined rules (trigger, condition, action) · FR-LINK: cross-module links · FR-BAL: life-area balance observations · FR-VAULT: encrypted document store with expiry reminders · FR-WHATIF: sandboxed scenarios · FR-SYNC: offline edits and conflict resolution |
| 4.0 | FR-AI: natural-language commands that show a preview and need confirmation · FR-CALSYNC: Google and Outlook calendar sync |



---
[← Back to the Systems Analysis index](README.md)
