# 12. API specification

Release 1.0 exposes 85 endpoints under /api/v1. All bodies are JSON, all times are ISO-8601 with offset, and all protected endpoints need `Authorization: Bearer <access token>`. The full request and response schemas will live in the generated OpenAPI document. This section is the contract summary.

Refresh-token handling differs by client: a cookie on web, the request body on mobile (Section 11.5).

## 12.1 Conventions

- **Pagination:** `?page=0&size=20&sort=dueAt,asc`. The response wraps results as `{ "items": [...], "page": 0, "size": 20, "totalItems": 57 }`. The maximum size is 100.
- **Partial updates:** PATCH with only the changed fields. PUT is used only for the idempotent task–event link; full-replace PUT on resources is dropped, so each resource has a single update method.
- **Concurrency:** responses carry an `ETag`. A PATCH may send `If-Match`; a stale version returns 412. This prepares for offline sync in 3.0.
- **Status codes:** 200, 201 (+ Location), 204, 400 malformed, 401 unauthenticated, 403 forbidden action, 404 not found or not yours, 409 conflict, 412 precondition failed, 422 validation, 429 rate limit, 500.
- **Errors:** `{ timestamp, status, error, message, details[{field, message}], path, requestId }`.

## 12.2 Endpoints

| Module | Method | Path | Purpose |
| --- | --- | --- | --- |
| Auth | POST | /auth/register | Create account |
| Auth | POST | /auth/login | Issue tokens |
| Auth | POST | /auth/refresh | Rotate refresh token, new access token |
| Auth | POST | /auth/logout | Revoke current refresh token |
| Auth | POST | /auth/logout-all | Revoke all sessions |
| Auth | POST | /auth/forgot-password | Send reset email (always 202) |
| Auth | POST | /auth/reset-password | Set new password with token |
| User | GET | /users/me | Current profile |
| User | PATCH | /users/me | Update name or email |
| User | POST | /users/me/password | Change password (needs current) |
| User | GET | /users/me/settings | Preferences |
| User | PATCH | /users/me/settings | Update preferences |
| User | GET | /users/me/export | Download all data (JSON) |
| User | DELETE | /users/me | Request deletion (password in body) |
| Devices | POST | /devices | Register FCM token |
| Devices | DELETE | /devices/{id} | Unregister device |
| Tasks | GET | /tasks | List: status, priority, categoryId, dueFrom, dueTo, q, parentId, page |
| Tasks | POST | /tasks | Create (optional rrule, reminders\[\]) |
| Tasks | GET | /tasks/{id} | Get with subtasks, reminders, linked events |
| Tasks | PATCH | /tasks/{id} | Update |
| Tasks | POST | /tasks/{id}/complete | Complete (rolls a recurring series) |
| Tasks | POST | /tasks/{id}/reopen | Undo completion |
| Tasks | POST | /tasks/{id}/skip | Skip this occurrence |
| Tasks | DELETE | /tasks/{id} | Delete (scope=occurrence or series) |
| Tasks | POST | /tasks/{id}/subtasks | Create subtask |
| Categories | GET | /task-categories | List |
| Categories | POST | /task-categories | Create |
| Categories | PATCH | /task-categories/{id} | Rename or recolour |
| Categories | DELETE | /task-categories/{id} | Delete (tasks uncategorised) |
| Events | GET | /events?from=&to= | Occurrences in a window (expanded) |
| Events | POST | /events | Create (optional rrule, reminders\[\]); returns conflicts\[\] |
| Events | GET | /events/{id} | Get |
| Events | PATCH | /events/{id}?scope=this\|following\|all&occurrence= | Update |
| Events | DELETE | /events/{id}?scope=this\|following\|all&occurrence= | Delete |
| Links | PUT | /events/{id}/tasks/{taskId} | Link a task to an event |
| Links | DELETE | /events/{id}/tasks/{taskId} | Unlink |
| Notes | GET | /notes?q=&categoryId=&pinned= | List and search |
| Notes | POST | /notes | Create |
| Notes | GET | /notes/{id} | Get |
| Notes | PATCH | /notes/{id} | Update (incl. pinned) |
| Notes | DELETE | /notes/{id} | Delete |
| Note categories | GET, POST, PATCH, DELETE | /note-categories\[/{id}\] | Manage |
| Reminders | GET | /reminders?status=PENDING | Upcoming reminders |
| Reminders | POST | /reminders | Add to taskId or eventId |
| Reminders | DELETE | /reminders/{id} | Remove |
| Reminders | POST | /reminders/{id}/snooze | Snooze (minutes) |
| Notifications | GET | /notifications?unread=true | In-app inbox |
| Notifications | POST | /notifications/{id}/read and /notifications/read-all | Mark read |
| Dashboard | GET | /dashboard/today | Aggregated daily overview |

**Endpoints added in version 0.4**

| Module | Method | Path | Purpose |
| --- | --- | --- | --- |
| Auth | POST | /auth/restore-account | Restore an account within the 30-day grace period, using the emailed token (8.4) |
| Inbox | GET | /inbox | Items waiting to be sorted, newest first |
| Inbox | POST | /inbox | Capture text |
| Inbox | PATCH | /inbox/{id} | Edit the text |
| Inbox | DELETE | /inbox/{id} | Delete |
| Inbox | POST | /inbox/{id}/convert | Turn into TASK (optional dueAt), EVENT (startAt, endAt) or NOTE; 409 if already sorted |
| Goals | GET | /goals?status= | List with milestones, linked tasks and progress |
| Goals | POST | /goals | Create |
| Goals | GET | /goals/{id} | Get |
| Goals | PATCH | /goals/{id} | Update title, description, target date or status |
| Goals | DELETE | /goals/{id} | Delete (linked tasks are kept) |
| Goals | POST | /goals/{id}/milestones | Add a milestone |
| Goals | PATCH | /goals/{id}/milestones/{milestoneId} | Rename or tick off |
| Goals | DELETE | /goals/{id}/milestones/{milestoneId} | Remove |
| Goals | POST | /goals/{id}/tasks | Create a task under the goal |
| Goals | PUT | /goals/{id}/tasks/{taskId} | Link an existing task |
| Goals | DELETE | /goals/{id}/tasks/{taskId} | Unlink |
| Habits | GET | /habits?archived= | List with streaks, this week's count and recent days |
| Habits | POST | /habits | Create (DAILY, or WEEKLY with targetPerWeek) |
| Habits | PATCH | /habits/{id} | Update or archive |
| Habits | DELETE | /habits/{id} | Delete with its history |
| Habits | PUT | /habits/{id}/logs/{date} | Check in for a day (idempotent; 422 for a future day) |
| Habits | DELETE | /habits/{id}/logs/{date} | Undo a check-in |
| Responsibilities | GET | /responsibilities | List, soonest due first, with history |
| Responsibilities | POST | /responsibilities | Create with dueAt, optional rrule and reminderDaysBefore |
| Responsibilities | GET | /responsibilities/{id} | Get |
| Responsibilities | PATCH | /responsibilities/{id} | Update; a new dueAt reschedules a finished one |
| Responsibilities | POST | /responsibilities/{id}/done | Mark done; 409 if nothing is scheduled |
| Responsibilities | DELETE | /responsibilities/{id} | Delete with its open task |
| Planner | GET | /planner/day?date= | Suggested schedule: blocks and unscheduled tasks; saves nothing |
| Planner | POST | /planner/day/accept | Save chosen blocks as events linked to their tasks |
| Review | GET | /review/weekly?date= | Weekly review for the week containing the date (default: this week) |

Tasks also accept and return estimatedMinutes, and return goalId.

## 12.3 Example: dashboard response

```json
{
  "date": "2026-11-08",
  "timezone": "Africa/Johannesburg",
  "tasks": { "dueToday": 3, "completedToday": 1, "overdue": 1 },
  "todayTasks": [{ "id": "…", "title": "Submit assignment report", "priority": "HIGH", "dueAt": "2026-11-08T16:00:00+02:00", "status": "TODO" }],
  "upcomingEvents": [{ "id": "…", "title": "Study session", "startAt": "2026-11-08T09:00:00+02:00", "endAt": "2026-11-08T11:00:00+02:00" }],
  "upcomingReminders": [],
  "pinnedNotes": [{ "id": "…", "title": "Important information" }]
}
```

## 12.4 Example: recurring task create

```json
{
  "title": "Gym",
  "priority": "MEDIUM",
  "dueAt": "2026-11-09T06:00:00+02:00",
  "rrule": "FREQ=WEEKLY;BYDAY=MO,WE,FR;UNTIL=20270228T000000Z",
  "reminders": [{ "offsetMinutes": 30 }]
}
```



---
[← Back to the Systems Analysis index](README.md)
