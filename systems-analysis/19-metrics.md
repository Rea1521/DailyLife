# 19. Metrics

Metrics are chosen with Goal–Question–Metric (GQM), so each number answers a question someone acts on. They are collected automatically where possible (CI, GitHub, logs) and reviewed at each retrospective.

| Goal | Question | Metric | Source | Target |
| --- | --- | --- | --- | --- |
| Deliver Release 1.0 predictably | Are we on schedule? | Velocity (points per sprint); effort variance = (actual − estimate) / estimate | GitHub Projects; time log | Variance within ±20% |
|  | Is scope stable? | Change requests accepted per increment; % of sprint scope changed | CR issues | ≤ 2 accepted CRs per increment |
| Ship high-quality software | Are defects caught early? | Defect removal efficiency = E / (E + D), where E = defects found before release and D = after | Bug labels | DRE ≥ 0.85 |
|  | Is the code well tested? | Line and branch coverage; mutation score on the recurrence engine (PIT) | JaCoCo, PIT | ≥ 70% overall, ≥ 85% services |
|  | Is the code staying maintainable? | Cyclomatic complexity per method; duplicated lines | Sonar or PMD | No method > 10 without a reason |
|  | How dense are defects? | Defects per KLOC after release | Bugs ÷ size | < 1 per KLOC in the first 3 months |
| Run a reliable service | Is the API fast and up? | p95 latency; error rate (5xx %); monthly uptime | Logs, uptime monitor | < 500 ms; < 1%; ≥ 99.5% |
|  | Do reminders work? | % delivered within 60 s; MISSED count | REMINDER table | ≥ 99%; MISSED near 0 |
|  | How fast do we recover? | Mean time to restore (MTTR) | Incident log | < 4 h |
| Deliver value to users | Do people stick with it? | Week-2 and week-4 retention of beta users; weekly active users | Login and activity timestamps (aggregated) | ≥ 40% active in week 4 |
|  | Is it easy? | Time to first task; SUS score | Usability test | < 60 s; ≥ 70 |
|  | Which features matter? | Share of active users using each module weekly | Aggregated counts, no content | Guides the 1.1 priorities |

**Differentiation metrics.** DailyLife claims its value is integration and one dashboard. These measures test that claim during the beta; if they miss, the dashboard and linking design are revisited before Release 1.1.

| Claim | Metric | Target |
| --- | --- | --- |
| The dashboard is where the day is run | Share of task completions, quick-adds and reminder opens that happen on the dashboard | ≥ 50% of all actions |
| Actions don't need module switching | Number of core actions available from the dashboard (complete, add task, event, note or reminder; open, snooze) | ≥ 6; usability test: 4 of 5 testers finish a scripted morning routine without leaving it |
| Capture is faster than the old habit | Median time from tapping quick-add to a saved task | ≤ 10 s on mobile |
| Information connects | Share of active users with at least one task linked to an event, or a task with a reminder | ≥ 30% by week 4 |
| One place for everything | Interview question: "Did you still use another app for tasks or calendar this week?" | ≤ 50% say yes by week 4 |
| It becomes a habit | Days active per week among week-4 users | Median ≥ 4 |

Product analytics count events per module; they never read task, event or note content.



---
[← Back to the Systems Analysis index](README.md)
