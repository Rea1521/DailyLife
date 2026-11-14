# infrastructure

| File | Purpose |
| --- | --- |
| `docker-compose.yml` | Local PostgreSQL 16 and Mailpit (catches outgoing email at http://localhost:8025) |
| `ci/backend-ci.yml` | GitHub Actions workflow: build and test the backend on every push and pull request. Lives in `.github/workflows/` |
| `ci/web-ci.yml` | GitHub Actions workflow: test and build the web app when `software-development/web` changes. Copy to `.github/workflows/` |

Production hosting (DEC-10): API on Render (Docker web service, Frankfurt), web app on Render static site, PostgreSQL on Neon (Frankfurt), email via Brevo SMTP.
