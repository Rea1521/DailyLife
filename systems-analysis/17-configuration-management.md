# 17. Software configuration management

Everything that defines DailyLife is a versioned configuration item in one GitHub monorepo: code, migrations, this specification and the OpenAPI contract. Nothing reaches production except through a reviewed pull request and a green CI run.

## 17.1 Configuration items

| SCI | Location | Baseline when |
| --- | --- | --- |
| SRS and design (this document, exported to docs/) | docs/requirements, docs/architecture | SRS v1.0 approved at the end of Increment 0 |
| OpenAPI contract | backend (generated) + docs/api | Each increment's API freeze |
| Database schema | backend/src/main/resources/db/migration (Flyway V1\_\_…) | Every merged migration; applied migrations are never edited |
| Backend, web and mobile source | backend/, web/, mobile/ | Each release tag |
| Infrastructure | docker-compose.yml, Dockerfiles, .github/workflows, infrastructure/ | Each release tag |
| Test plans and cases | docs/testing + test source | Each increment |

## 17.2 Version control and branching

- **Trunk-based with short feature branches:** `main` is always deployable. Branches are named `feat/TASK-12-recurrence` or `fix/REM-3-missed-status` and merged by pull request with squash.
- **Protected main:** CI must pass (build, unit and integration tests, coverage gate, ArchUnit, dependency scan, lint); no direct pushes.
- **Commits:** Conventional Commits (`feat:`, `fix:`, `docs:`, `chore:`), referencing the issue.
- **Versions:** Semantic Versioning, e.g. v1.0.0. Tags trigger production deploys; the mobile build number increments on every store build.
- **Environments:** merge to main → staging automatically; tag → production after a manual approval.

## 17.3 Change control

1. Anyone (tester, user, Rea) raises a **change request** as a GitHub issue using the CR template: what, why, affected requirements.
2. The analyst evaluates the impact on scope, schedule, risk and affected SCIs, and estimates effort.
3. Decision: **accept into the current release** (only if Must and it fits the contingency), **defer** to a later release, or **reject**. The decision and reason are recorded on the issue.
4. If accepted: update the SRS and RTM, implement, test, and close with a link to the PR.

## 17.4 Status accounting and audit

- CHANGELOG.md is generated from Conventional Commits at each release.
- Before each release, a **configuration audit** checks that every Must requirement in the RTM has passing tests, the OpenAPI document matches the deployed API, and all migrations applied on staging match the repo.



---
[← Back to the Systems Analysis index](README.md)
