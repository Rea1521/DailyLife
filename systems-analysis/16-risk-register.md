# 16. Risk management

The three largest exposures are scope creep, the solo-developer time budget, and reminder delivery. Each risk has a probability (P) and an impact (1 = negligible, 4 = catastrophic), plus a mitigation, monitoring and management (RMMM) plan. Exposure = P × impact; R-01 to R-04 (exposure ≥ 1.5) get attention every sprint.

| ID | Risk | Category | P | Impact | Exposure | Mitigation | Monitoring trigger | Contingency |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| R-01 | Scope creep: features from later releases pulled into 1.0 | Project | 0.7 | 3 | 2.1 | Frozen scope table; change requests only (Section 17) | Any issue without a FR ID entering a sprint | Move it to the next release's backlog |
| R-02 | Not enough developer hours (new job, exams, life) | Project | 0.6 | 3 | 1.8 | 12 h/week plan with 20% contingency; vertical slices so each increment is usable | Velocity < 70% of plan for 2 sprints | Ship web-only 1.0; move mobile to 1.0.1 |
| R-03 | Reminders delivered late or not at all (sleeping free-tier host, email delays, app not synced) | Technical | 0.5 | 3 | 1.5 | Uptime ping every 10 min; on-device local notifications on mobile; delivery log; resync on restart | Delivery metric < 99% within 60 s | Increase poll frequency; add a second channel; alert on failures |
| R-04 | Recurrence and timezone bugs (DST, edits to single occurrences) | Technical | 0.5 | 3 | 1.5 | Use a proven RRULE library; table-driven tests incl. DST zones | Any recurrence defect in review | Limit 1.0 to simple rules; hide "this and following" |
| R-05 | Data breach or cross-user data exposure | Security | 0.2 | 4 | 0.8 | Ownership checks, IDOR tests on every endpoint, dependency scans | Failed security test; Dependabot critical alert | Incident response: revoke tokens, patch, notify users and Regulator |
| R-06 | React Native / Expo learning curve slows mobile | Technical | 0.5 | 2 | 1.0 | Spike in Sprint 1; Expo managed workflow | Mobile spike takes > 10 h | Responsive PWA as an interim mobile option |
| R-07 | Free-tier limits: Render 750 h and \~1 min cold start; Neon 100 CU-hours a month | Technical | 0.5 | 2 | 1.0 | One always-on service only; timer design lets Neon sleep; health check never touches the DB; Docker keeps the host portable | Neon CU-hours > 60 by mid-month, or Render hours alert | Move host (portable container) |
| R-08 | App-store rejection (privacy labels, account deletion rules) | Business | 0.3 | 2 | 0.6 | In-app account deletion and privacy policy from day one | Store review feedback | Fix and resubmit; web stays available |
| R-09 | Low adoption: users return to their old apps | Business | 0.4 | 2 | 0.8 | Survey-led priorities; first-task-in-60-s target; beta feedback | < 40% of beta testers active in week 2 | Re-prioritise around the most-used feature |
| R-10 | POPIA non-compliance | Legal | 0.2 | 3 | 0.6 | Section 14.3 checklist; privacy notice before public launch | Pre-launch review | Delay public launch, keep private beta |
| R-11 | Data loss (bad migration, DB failure) | Technical | 0.2 | 4 | 0.8 | Flyway-only schema changes, backups, staging migration rehearsal | Failed migration on staging | Restore from backup (RTO 4 h) |
| R-12 | Burnout or loss of motivation | People | 0.3 | 3 | 0.9 | Small wins every sprint; realistic hours | Two skipped sprints | Pause and re-plan the scope rather than abandon |

Risks are reviewed at every sprint retrospective; new risks get the next R-ID.



---
[← Back to the Systems Analysis index](README.md)
