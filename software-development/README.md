# DailyLife — Software Development

Implementation of the design in [`../systems-analysis`](../systems-analysis). Nothing here should contradict the specification; if the code needs to differ, raise a Change Request first.

| Folder | Stack | Spec reference |
| --- | --- | --- |
| [`backend/`](backend) | Java 21, Spring Boot, Spring Security, JPA, Flyway, PostgreSQL | Sections 10, 11, 12 |
| [`web/`](web) | React + TypeScript, Vite, Tailwind, TanStack Query | Sections 11.5, 13 |
| [`mobile/`](mobile) | React Native + Expo, expo-secure-store, FCM | Sections 11.5, 13 |
| [`infrastructure/`](infrastructure) | Docker Compose (PostgreSQL, Mailpit), deployment config | Sections 11.2, 17 |

## Definition of Done

- [ ] Acceptance criteria for the story pass
- [ ] Unit and integration tests green in CI
- [ ] Ownership (not-yours → 404) test added for any new endpoint
- [ ] OpenAPI updated
- [ ] Merged by pull request; deployed to staging

Status: **Backend, web app and mobile app written, including the six features added on 14 Nov 2026 (spec v0.4). Next: local testing on a phone, then deployment.**
