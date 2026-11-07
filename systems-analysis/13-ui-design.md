# 13. UI design

The web app uses a left sidebar and the mobile app a bottom tab bar with a central quick-add button. Both share one design system, so a screen is designed once and adapted. Wireframes are drawn in Figma from the inventory below. The six wireframes in the Phase 1 spec cover screens W-03 to W-08.

## 13.1 Navigation

| Web sidebar (Release 1.0) | Mobile bottom tabs | Added later |
| --- | --- | --- |
| Dashboard · Tasks · Calendar · Notes · Notifications · Settings | Home · Tasks · (+) Quick add · Calendar · More (Notes, Notifications, Settings) | 1.1: Goals, Habits, Inbox · 2.0: Shopping, Household, Insights |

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

## 13.3 Design system

| Token | Value |
| --- | --- |
| Primary | Purple #7C6CF2 |
| Text / dark surface | Midnight #111827 |
| Light surface | Light grey #F3F4F6 |
| Success | #16A34A (also used for priority Low) |
| Warning / Danger | Amber for priority Medium, red for High and overdue (always paired with a label or icon, never colour alone) |
| Type | System font stack; 16 px base on mobile |
| Spacing and radius | 4 px grid; 8 px radius |
| Themes | Light, dark and system |

**Usability rules:** a task can be captured in 2 taps or one keyboard shortcut (N on web); destructive actions offer an undo for 5 seconds instead of a confirm dialog where possible; touch targets are at least 44 × 44 px.



---
[← Back to the Systems Analysis index](README.md)
