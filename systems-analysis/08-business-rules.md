# 8. Business rules

These rules are the decisions developers must not guess. Each is enforced in the service layer and, where possible, also by a database constraint.

## 8.1 Core rules

| ID | Area | Rule |
| --- | --- | --- |
| BR-01 | Ownership | Every private record has a user\_id taken from the authenticated token, never from the request body. A lookup of another user's record returns 404. |
| BR-02 | Tasks | Subtasks are one level deep. A subtask's parent must belong to the same user and cannot itself be a subtask. |
| BR-03 | Tasks | Completing a parent task does not auto-complete subtasks; the UI asks. A parent cannot be completed while a subtask is IN\_PROGRESS unless the user confirms. |
| BR-04 | Tasks | Deleting a task deletes its subtasks, reminders and task–event links. |
| BR-05 | Recurrence (tasks) | A recurring task is a single *series* record with an RFC 5545 RRULE. Only the next open occurrence exists as a task row. Completing or skipping it creates the next occurrence from the rule (a "rolling" model), so there is never a backlog of hundreds of future rows. Late, skipped and unfinished occurrences follow Section 8.3. |
| BR-06 | Recurrence (events) | Recurring events are stored once with an RRULE and expanded on read for the requested date window. Edits to a single occurrence are stored as exception rows (recurrence\_id = original start). "This and following" splits the series into two. |
| BR-07 | Recurrence | Occurrences are computed in the series' own timezone, so a 09:00 weekly event stays at 09:00 local time across DST changes. |
| BR-08 | Events | end\_at must be after start\_at; all-day events run from 00:00 to 24:00 local on their dates. |
| BR-09 | Events | Overlaps produce a warning and never block saving. |
| BR-10 | Reminders | A reminder belongs to exactly one task or one event (check constraint). Relative reminders are recalculated when the due time or start changes. |
| BR-11 | Reminders | The scheduler polls every 30 s for reminders due ≤ now with status PENDING, claims them with a row lock (SELECT … FOR UPDATE SKIP LOCKED), sends them, then marks them SENT or FAILED. |
| BR-12 | Reminders | Channel order: push → in-app is always recorded → email only if push is disabled or fails. Reminders not sent within 15 minutes become MISSED and are shown in-app only. |
| BR-13 | Reminders | Reminders for completed, cancelled or deleted items are cancelled. Reminders are not created in the past. |
| BR-14 | Categories | Deleting a category sets its tasks' category to none; it does not delete the tasks. Category names are unique per user. |
| BR-15 | Notes | Pinned notes sort first, then by updated\_at descending. |
| BR-16 | Dashboard | "Today" means 00:00–23:59 in the user's timezone. Overdue means due\_at < now and status not COMPLETED or CANCELLED. |
| BR-17 | Auth | Passwords need 10+ characters and must not appear on a common-password list. Emails are stored lower-cased. |
| BR-18 | Auth | A refresh token is single-use. Reuse of a spent token revokes the whole token family for that user. |
| BR-19 | Auth | A password change or reset revokes every refresh token for the user. |
| BR-20 | Account deletion | Account deletion follows the step-by-step policy in Section 8.4. |
| BR-21 | Timezone | The user's timezone lives only in USER\_SETTINGS (single source). The default is detected from the client at registration, falling back to Africa/Johannesburg. |
| BR-22 | Inbox | Captured text is never auto-filed. The system may suggest a type; the user confirms before anything is created. |
| BR-23 | Planner and AI | Suggested schedules or AI-created actions are previews; nothing changes the user's data without explicit confirmation. |

## 8.2 Reminder delivery guarantees

DailyLife can only guarantee what it controls: processing a reminder and handing it to a provider on time. Whether a phone shows the notification depends on the OS, battery saver and network, and is not always observable. NFR-08 and FR-REM-02 are therefore measured at stage 2 below.

| Stage | Meaning | Measured by | Target |
| --- | --- | --- | --- |
| 1 Processing | Scheduler picks up the due reminder | picked\_at − remind\_at | ≤ 30 s (one poll) |
| 2 Provider acceptance | FCM or the email API accepts the message (HTTP 2xx) | accepted\_at − remind\_at | ≥ 99% within 60 s (NFR-08) |
| 3 Device delivery | App receives the push (Android delivery receipt or an app-side "received" ping when the app is running) | Optional client ping | Monitored, no target |
| 4 User receipt | User actually saw it | Not observable; the in-app notification is always available as the fallback | — |

| Rule | Behaviour |
| --- | --- |
| Retries | Up to 5 attempts per channel, with exponential backoff of 30 s, 1 min, 2 min, 4 min and 8 min, all inside the 15-minute window |
| Permanent failures | FCM "unregistered" or "invalid token" deletes that DEVICE\_TOKEN and is not retried; an email hard bounce disables email for that user and shows a settings warning |
| Duplicate prevention | Claim with `FOR UPDATE SKIP LOCKED` and move to SENDING in the same transaction; unique (reminder\_id, channel) on NOTIFICATION; FCM message ID = reminder ID, so a retry after an unknown result is not shown twice |
| Backend unavailable | On restart the scheduler processes PENDING reminders whose remind\_at is ≤ 15 min old. Older ones are marked MISSED and appear in-app with "missed while offline" |
| Snooze and edits | Snoozing or editing a due time resets status to PENDING, attempts to 0 and recomputes remind\_at |

REMINDER gains `picked_at`, `accepted_at`, `next_attempt_at` and `last_error`; status gains SENDING.

**Timer design (DEC-05).** On startup the service loads the earliest PENDING remind\_at and schedules one in-memory wake-up for it. Creating, editing or cancelling a reminder updates that wake-up in the same request. When it fires, the service claims every due reminder with SKIP LOCKED, sends them, and schedules the next one. A resync every 60 minutes and on every restart covers anything missed. The database is touched only when something is due or changes, so Neon can scale to zero in between.

**Release 1.0 channels (DEC-13).** Email (Brevo) and in-app notifications are sent by the server. On mobile, the app schedules on-device local notifications for the user's next 60 reminders each time it syncs. iOS allows 64 pending local notifications per app. Server push through the Expo Push Service follows in 1.0.1 with a development build.

## 8.3 Recurrence edge cases

| Case | Rule |
| --- | --- |
| Completed late | The next occurrence is the first rule date after the *completion time*, not after the old due date, so a daily task completed 3 days late does not create 3 overdue copies |
| Overdue and unfinished | The current occurrence stays open and shows as overdue. No new occurrence is created until it is completed or skipped, so at most one open occurrence exists per series |
| Skipped | The occurrence is set CANCELLED with skipped = true (kept for history and the weekly review), and the next occurrence is created |
| Edit one occurrence | Tasks: a due-date change moves only this occurrence (the series keeps its anchor); title, description, priority and category changes apply to this and later occurrences. Events: an exception row with recurrence\_id = original start |
| Edit the whole series | Changes apply to the series and to the open or future occurrences; past completed tasks and past event exceptions are not changed |
| Edit this and following (events) | The original series gets UNTIL = the day before; a new series starts on the chosen occurrence |
| Delete one occurrence | Events: an exception row with cancelled = true (EXDATE). Tasks: same as skip |
| Delete series | Removes the series, open occurrences and pending reminders; completed task history is kept unless the user chooses "delete history too" |
| Change the series timezone | Future occurrences keep their local wall-clock time in the new zone; past ones are not changed |
| Daylight-saving transitions | Occurrences are generated in local time. A time that does not exist (spring forward) moves forward by the gap; a time that occurs twice (fall back) uses the first instance |
| Day 29–31 monthly | RFC 5545 behaviour: months without that day are skipped. The repeat picker offers "last day of the month" (BYMONTHDAY=-1) and warns when day > 28 |
| 29 February yearly | Occurs only in leap years; the picker warns and offers "28 Feb or last day of Feb" |
| End date or count | UNTIL is inclusive in the series timezone; COUNT counts completed and skipped occurrences. When the series ends, no new occurrence is created and the UI shows "series ended" |

## 8.4 Account deletion and retention

| Step | When | What happens |
| --- | --- | --- |
| Request | Day 0 | User re-enters password. Status = PENDING\_DELETION; all refresh tokens and device tokens revoked at once; all PENDING reminders cancelled; confirmation email sent with a cancel link |
| Grace period | Days 0–30 | Login blocked except through the cancel link. No reminders or emails are sent. Data is not visible to anyone |
| Cancel | Any time in the 30 days | Cancel link (single-use, 30-day expiry) plus password sign-in restores the account to ACTIVE. Reminders are not re-enabled automatically; the user is told to review them |
| Hard delete | Day 30 (nightly job) | All rows for the user deleted in one transaction (cascades). FCM tokens were already removed. The email provider's contact record is deleted through its API, and the suppression entry is kept as a one-way hash only |
| Backups | Days 30–37 | Deleted data survives only in daily backups, which expire after 7 days. If a backup is restored, a deletion ledger is re-applied before the service resumes |
| Retained | After day 30 | A deletion-ledger row: SHA-256 of the email + deletion date, kept 12 months, used only to re-apply deletion after a restore and to answer "was my data deleted?". Aggregated, non-identifying metrics are kept. Nothing else |

## 8.5 Dashboard degradation

The dashboard calls each module separately and never fails as a whole. If one module errors or takes longer than 800 ms, its section returns `{ "status": "unavailable" }`, the other sections still render, and the client shows "Couldn't load events – retry" in place of that card. The response is 200 with a `partial: true` flag; it is 503 only if authentication or the database itself is down.

## 8.6 Rules for goals, habits, responsibilities, the planner and the weekly review

| ID | Area | Rule |
| --- | --- | --- |
| BR-24 | Goal progress | Progress = (finished milestones + completed linked tasks) ÷ (all milestones + linked tasks), rounded to a whole percentage. Cancelled tasks are not counted. A goal with no milestones or tasks shows 0%. |
| BR-25 | Goal links | A task belongs to at most one goal. Deleting a goal removes the link and never deletes the task. |
| BR-26 | Habit check-ins | At most one check-in per habit per day. A check-in for a future day is rejected. "Today" is the day in the user's timezone. |
| BR-27 | Streaks | Daily habit: consecutive days done; today not yet done does not break the streak. Weekly habit: consecutive weeks (Monday to Sunday) that reached the target; the current week does not break the streak until it ends. |
| BR-28 | Responsibilities | A scheduled responsibility has exactly one open backing task. Completing or skipping that task, from either screen, writes a history entry and moves a repeating responsibility to the next occurrence. Deleting only the task leaves the responsibility unscheduled. |
| BR-29 | Planner | Planning hours are 07:00 to 21:00 in the user's timezone; for today the plan starts at the next quarter hour. Blocks never overlap a timed event. A task without a set length counts as 30 minutes. Order: priority, then due time. |
| BR-30 | Weekly review | A week runs Monday 00:00 to the following Monday 00:00 in the user's timezone. "Slipped" means open tasks past their due time, as of now for the current week and as of the week's end for earlier weeks. |



---
[← Back to the Systems Analysis index](README.md)
