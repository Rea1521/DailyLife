# DailyLife — Systems Analysis

This folder holds the analysis and design baseline for DailyLife: the **Systems Analysis & Design Specification (SADS)**, split into one file per section so each can be reviewed, linked from issues and changed through pull requests.

| Item | Value |
| --- | --- |
| Version | 0.4 — working draft (not yet the SRS v1.0 baseline) |
| Owner | Reabetswe Mahlangu — Systems Analyst / Developer |
| Standards | ISO/IEC/IEEE 29148-style requirements · UML 2.5 · RFC 5545 · OWASP ASVS Level 1 |
| Change control | Section 17.3 — raise a Change Request issue; never edit a baselined requirement without one |

## Inception and scope

- [0. Document control](00-document-control.md)
- [1. Project proposal](01-proposal-and-feasibility.md)
- [2. Scope and release plan](02-scope-and-release-plan.md)
- [3. Stakeholders, users and personas](03-stakeholders-and-personas.md)

## Requirements (SRS)

- [4. Requirements engineering plan](04-requirements-engineering-plan.md)
- [5. Functional requirements](05-functional-requirements.md)
- [6. Non-functional requirements](06-non-functional-requirements.md)
- [7. User stories and acceptance criteria](07-user-stories.md)
- [8. Business rules](08-business-rules.md)

## Analysis and design models

- [9. System models](09-system-models.md)
- [10. Data design](10-data-design.md)
- [11. Architecture](11-architecture.md)
- [12. API specification](12-api-specification.md)
- [13. UI design](13-ui-design.md)
- [14. Security and privacy](14-security-and-privacy.md)

## Project management

- [15. Project plan](15-project-plan.md)
- [16. Risk management](16-risk-register.md)
- [17. Software configuration management](17-configuration-management.md)

## Quality, operations and traceability

- [18. Quality assurance and test plan](18-test-plan.md)
- [19. Metrics](19-metrics.md)
- [20. Support, maintenance and process improvement](20-support-and-maintenance.md)
- [21. Requirements traceability matrix](21-traceability-matrix.md)
- [22. Decision register and next steps](22-decision-register.md)

## Diagrams

All diagrams except the two images are [Mermaid](https://mermaid.js.org) sources; GitHub renders them inline in the section files, and the standalone `.mmd` copies in [`diagrams/`](diagrams) can be opened in any Mermaid editor.

| Diagram | File | Section |
| --- | --- | --- |
| Use case diagram | [use-case-diagram.png](diagrams/use-case-diagram.png) | 9.1 |
| Conceptual class diagram | [class-diagram.mmd](diagrams/class-diagram.mmd) | 9.2 |
| Activity: reset password | [activity-reset-password.mmd](diagrams/activity-reset-password.mmd) | 9.3a |
| Activity: complete task | [activity-complete-task.mmd](diagrams/activity-complete-task.mmd) | 9.3b |
| Sequence: register | [sequence-register.mmd](diagrams/sequence-register.mmd) | 9.4a |
| Sequence: deliver reminder | [sequence-deliver-reminder.mmd](diagrams/sequence-deliver-reminder.mmd) | 9.4b |
| State: task | [state-task.mmd](diagrams/state-task.mmd) | 9.5 |
| State: reminder | [state-reminder.mmd](diagrams/state-reminder.mmd) | 9.5 |
| ERD (Release 1.0) | [erd-release-1.mmd](diagrams/erd-release-1.mmd) | 10 |
| Component view | [component-view.mmd](diagrams/component-view.mmd) | 11.1 |
| Deployment view | [deployment-view.mmd](diagrams/deployment-view.mmd) | 11.2 |
| Release 1.0 schedule | [release-1-schedule.png](diagrams/release-1-schedule.png) | 15.4 |

## Baseline status

- [x] SADS v0.3 drafted, reviewed and re-planned for 25 Nov 2026
- [x] SADS v0.4: six features brought into Release 1.0 (DEC-15), 15 Nov 2026
- [ ] Survey (20+) and interviews (5) completed — Section 4
- [ ] Wireframes W-01 to W-12 — Section 13
- [ ] Open decisions DEC-09 to DEC-12 closed — Section 22
- [ ] Requirements validated with testers
- [ ] Tagged `srs-v1.0` (gate G0)
