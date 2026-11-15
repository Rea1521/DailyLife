# 13. UI design

The web app uses a left sidebar and the mobile app a bottom tab bar with a central quick-add button. Both share one design system, so a screen is designed once and adapted. The dashboard, task and calendar screens were designed and approved on 12 November 2026 (DEC-16); the other screens follow the same design.

## 13.1 Navigation

| Web sidebar (Release 1.0) | Mobile bottom tabs | Added later |
| --- | --- | --- |
| Today · Inbox · Tasks · Calendar · Notes · Goals · Habits · Bills and renewals · Weekly review · Notifications · Settings | Home · Tasks · (+) Quick add · Calendar · More (Inbox, Notes, Goals, Habits, Bills and renewals, Weekly review, Notifications, Settings) | 2.0: Shopping, Household, Insights |

## 13.2 Screen inventory

| ID | Screen | Key elements | Stories |
| --- | --- | --- | --- |
| W-01 | Register | Name, email, password with strength hint, terms and privacy link | US-AUTH-01 |
| W-02 | Login / Forgot / Reset | Email, password, forgot link; reset form | US-AUTH-02, 03 |
| W-03 | Dashboard | Greeting and date; Tasks today (done/remaining); Overdue; Upcoming events; Reminders; Pinned notes; quick-add bar | US-DASH-01, 02 |
| W-04 | Task list | Status tabs, filters (priority, category, due), search, grouped by Overdue / Today / Upcoming / No date, checkbox to complete | US-TASK-01, 04 |
| W-05 | Task editor (drawer on web, full screen on mobile) | Title, description, priority, due, category, repeat picker, reminders, subtasks, linked events | US-TASK-01–03, US-REM-01 |
| W-06 | Calendar | Day, week and month toggle; tasks shown as chips; selected-day list | US-CAL-02 |
| W-07 | Event editor | Title, start, end, all-day, location, repeat, reminders, linked tasks, conflict banner | US-CAL-01, 03, 04 |
| W-08 | Notes list and editor | Search, category filter, pinned section, Markdown editor | US-NOTE-01 |
| W-09 | Notifications | Unread / all, snooze, open the source item | US-REM-02 |
| W-10 | Settings | Profile, timezone, theme, notification channels, devices, export, delete account | US-AUTH-04, 05 |
| W-11 | Repeat picker (shared component) | Presets (daily, weekdays, weekly, monthly) + custom (every N, days, end on or after) | US-TASK-03, US-CAL-03 |
| W-12 | Empty and error states | First-run prompts, offline banner, "session expired" | US-DASH-01 |

**Screens added in version 0.4**

| ID | Screen | Key elements | Stories |
| --- | --- | --- | --- |
| W-13 | Inbox | One-line capture box; waiting items with Task, Event, Note and Delete; count in the sidebar | US-INBOX-01 |
| W-14 | Goals | Add goal with target date; Active, Achieved and Archived tabs; progress bar; milestones; linked tasks (add, link, unlink) | US-GOAL-01 |
| W-15 | Habits | Add habit with how often; last seven days as check-in buttons; current and best streak; archive | US-HAB-01 |
| W-16 | Bills and renewals | List with category, amount, next due or overdue, Mark done, Reminders, history; editor with repeat picker and reminder | US-RESP-01 |
| W-17 | Plan my day (panel opened from the dashboard) | Suggested blocks with times, priority, overdue and late flags; tick boxes; list of tasks with no room; Add to my calendar | US-PLAN-01 |
| W-18 | Weekly review | Week switcher; four totals; completed-by-day chart; Slipped; Coming next week; Habits; Goals; Completed | US-REVIEW-01 |

The task editor (W-05) gains "Time needed" and "Goal"; the dashboard (W-03) gains the Plan my day button and a Habits card.

## 13.3 Design system

| Token | Value |
| --- | --- |
| Primary | Blue #2F4AC0 (#3D58D6 on dark) |
| Text / dark surface | Ink #171A21 (also the sidebar) |
| Light surface | Light grey #F4F5F7 with white cards |
| Success | Not used as a colour in 1.0; completed items are struck through and muted |
| Warning / Danger | Burnt orange #8F3A0A on #FCEEE4 for overdue items, high priority and destructive actions (always paired with a label, never colour alone) |
| Type | Inter for text and Space Grotesk for headings, falling back to the system font; 16 px base on mobile |
| Spacing and radius | 4 px grid; 10 px radius on controls, 14 px on cards |
| Themes | Light, dark and system |

**Usability rules:** a task can be captured in 2 taps or one keyboard shortcut (N on web); destructive actions offer an undo for 5 seconds instead of a confirm dialog where possible; touch targets are at least 44 × 44 px.



---
[← Back to the Systems Analysis index](README.md)
