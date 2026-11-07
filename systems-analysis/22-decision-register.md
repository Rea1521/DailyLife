# 22. Decision register and next steps

Every architectural decision is recorded here with its reason, so it is never buried in prose. Thirteen are decided; DEC-11 closes after a short spike on 10–11 Nov. Changing a decided item goes through change control (Section 17.3).

| ID | Question | Options | Selected | Reason | Status / date | Sections affected |
| --- | --- | --- | --- | --- | --- | --- |
| DEC-01 | Backend architecture | Modular monolith, microservices | Modular monolith | One developer; separation without distributed overhead | Decided 8 Nov 2026 | 11 |
| DEC-02 | Web token storage | localStorage, memory + httpOnly cookie | Memory + httpOnly cookie | Refresh token out of reach of XSS | Decided 8 Nov 2026 | 11.3, 11.5, 14 |
| DEC-03 | CSRF approach | Spring CSRF tokens, SameSite + custom header + Origin check | SameSite + X-CSRF + Origin | Only 2 cookie endpoints; simpler for a SPA | Decided 8 Nov 2026 | 11.5 |
| DEC-04 | Recurrence model | Materialise all occurrences, RRULE + rolling tasks / expanded events | RRULE, rolling tasks, expanded events | No backlog rows; standard format for later calendar sync | Decided 8 Nov 2026 | 8.3, 10 |
| DEC-05 | Reminder scheduling | Poll DB every 30 s, Quartz, in-memory next-due timer | In-memory next-due timer + hourly resync; rows still claimed with SKIP LOCKED | A 30 s poll keeps Neon awake 24/7 and would use the free 100 CU-hours by about day 17; the timer touches the database only when something is due | Decided 8 Nov 2026 (revised) | 8.2, 11 |
| DEC-06 | Search | PostgreSQL FTS, Elasticsearch | PostgreSQL FTS for tasks and notes | No extra service at this scale | Decided 8 Nov 2026 | 5.2, 10 |
| DEC-07 | Release sequencing | Web and mobile together, web first then mobile | Web first, separate gates | Find core problems before mobile work | Decided 8 Nov 2026 | 2.1, 15 |
| DEC-08 | Account deletion policy | Immediate hard delete, 30-day soft delete | 30-day soft delete, then hard delete | Allows recovery from mistakes; POPIA-compatible | Decided 8 Nov 2026 | 8.4, 14.3 |
| DEC-09 | Email provider | Resend, Brevo, Postmark, Amazon SES | Brevo (free tier) | Can send from a verified single sender without owning a domain; switch to Resend once a domain exists | Decided 8 Nov 2026 | 11.3, 8.4 |
| DEC-10 | Hosting | Vercel + Render, Render only, Railway, Fly.io | Render free web service (Docker) for the API, Render static site for the web app, Neon free PostgreSQL; both in Frankfurt; uptime monitor pings /actuator/health every 10 min | One platform for both apps; Frankfurt is the closest shared region to South Africa; the ping stops the 15-minute spin-down (one always-on service fits Render's 750 free hours) and never touches the database | Decided 8 Nov 2026 | 11.2, R-03, R-07 |
| DEC-11 | Recurrence library | ical4j, lib-recur (dmfs) | lib-recur unless the spike fails | Small and RRULE-focused; spike checks TC-R06–R09 | Open – close by 11 Nov 2026 | 8.3, 11.3 |
| DEC-12 | Mobile distribution | App stores, internal builds | No store release. Android: APK via EAS internal distribution. iOS: Expo Go opening an EAS Update link | Real users without store review or an Apple developer fee | Decided 8 Nov 2026 | 2.1, 15.5 |
| DEC-13 | Mobile reminders | Server push (FCM or Expo Push), on-device local notifications | On-device local notifications scheduled from the user's synced reminders; server push deferred to 1.0.1 | Remote push does not work in Expo Go on Android from SDK 53; local notifications work in Expo Go and fire even when the API is asleep | Decided 8 Nov 2026 | 5.5, 8.2, 11 |
| DEC-14 | Release date and scope | Full 1.0 in about 37 weeks, reduced 1.0 by 25 Nov 2026 | Reduced 1.0 on 25 Nov 2026 (Section 15.5) | Real users on a deployed system by that date; cut items move to 1.0.1 | Decided 8 Nov 2026 | 2, 15 |

## Next steps (Increment 0, Systems Analyst work)

- [ ] Review this document and mark changes as comments
- [ ] Send the survey (Section 4) to 20+ people and run 5 interviews
- [ ] Do the competitor walkthroughs and record findings
- [ ] Adjust FR priorities from the survey results
- [ ] Draw wireframes W-01 to W-12 in Figma
- [ ] Validate requirements with 2–3 testers using the wireframes
- [ ] Baseline SRS v1.0 and create the GitHub repo with docs/ and issues for every story
- [ ] Then start Increment 1: backend foundation and auth


---
[← Back to the Systems Analysis index](README.md)
