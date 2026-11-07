# 20. Support, maintenance and process improvement

After launch, DailyLife is maintained by one person. So support has to be cheap: good logs, automatic alerts, a clear way for users to report problems, and planned time for upkeep.

## 20.1 Maintenance types and how each is handled

| Type | DailyLife example | Handling |
| --- | --- | --- |
| Corrective | A reminder fires an hour late after a DST change | Bug issue with severity; S1 fixed and hot-fixed within 24 h, S2 within a week |
| Adaptive | A new Android version changes notification permissions; Expo SDK upgrade | Upgrade window every quarter; Dependabot PRs weekly |
| Perfective | Users ask for drag-to-reschedule on the calendar | Feature request → change control → release backlog |
| Preventive | Refactor the reminder scheduler before households add load | 20% of each sprint reserved for tech debt and refactoring |

## 20.2 Support operations

- **Channels:** an in-app "Report a problem" form (attaches app version, device and requestId, never content), plus a support email.
- **Monitoring:** Sentry for backend, web and mobile errors; an uptime monitor on /actuator/health; an alert if reminder delivery drops below 99% in an hour.
- **Logging:** structured JSON with requestId; logs kept 14 days; no personal content logged.
- **Backups:** daily managed DB backups kept for 7 days, with a quarterly restore drill.
- **Runbooks** in docs/runbooks: restore the database, rotate secrets, revoke all sessions, handle a data-breach, replay failed reminders.
- **Supportability:** feature flags for risky features, so a broken feature can be switched off without a redeploy.

## 20.3 Software process improvement

Improvement follows a simple plan–do–check–act loop on the personal process, inspired by the CMMI idea of moving from ad hoc to defined and then measured practice.

1. **Assess:** at each retrospective, review the metrics in Section 19 (effort variance, DRE, CI failures).
2. **Choose one change:** for example "write the ownership test before the endpoint" or "time-box spikes to 4 h".
3. **Apply it** for the next sprint.
4. **Check** whether the metric moved, then keep or drop the change. Changes that work are written into the Definition of Done or a template.

Target: by the end of Release 1.0 the process is *defined* (documented DoD, templates, CI gates). By 2.0 it is *measured* (estimates calibrated from real velocity and DRE).

## 20.4 Administrative operations

Release 1.0 has no admin console. Operator tasks run as versioned scripts in `ops/` (Spring Boot CLI runners or SQL), never as public API endpoints.

| Operation | How | Authorisation | Audit |
| --- | --- | --- | --- |
| Process a deletion request received by email | `ops/delete-account --email` | Run only by the operator from a machine with production database credentials (held in a password manager and CI secrets, MFA on the host account) | Writes an ADMIN\_AUDIT row: operator, action, target user ID (not email), time, reason |
| Unlock or disable an abusive account | `ops/set-account-status` | Same | Same |
| Replay failed reminders | `ops/replay-reminders --since` | Same | Same, plus count processed |
| Rotate the JWT secret (logs everyone out) | Update the env var + redeploy | Hosting account MFA | Change log entry in runbooks |
| Restore a backup | Provider console, then re-apply the deletion ledger | Hosting account MFA | Incident record |

The ADMIN\_AUDIT table is append-only: the application user cannot UPDATE or DELETE it. Every script prints a dry-run summary and asks for confirmation before it changes anything.



---
[← Back to the Systems Analysis index](README.md)
