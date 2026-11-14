# DailyLife web app

React + TypeScript + Vite + Tailwind CSS, TanStack Query for server data, React Hook Form + Zod for the account forms. Implements screens W-01 to W-12 of the specification (section 13) against the API in [`../backend`](../backend).

## Run it locally

1. Start the database and mail catcher: `docker compose up -d` in [`../infrastructure`](../infrastructure).
2. Start the API: `run-local.cmd` in [`../backend`](../backend) (port 8090).
3. Start the web app:

```
npm install
npm run dev
```

Open http://localhost:5173. Emails (password reset, account restore, reminders) appear in Mailpit at http://localhost:8025.

| Command | What it does |
| --- | --- |
| `npm run dev` | Development server with hot reload |
| `npm run build` | Type-check, then build the production site into `dist/` |
| `npm test` | Unit tests (repeat rules, dates, calendar layout) |
| `npm run typecheck` | Type-check only |

## How sign-in stays signed in

The browser must see the website and the API as **one address**, so the refresh cookie (`dl_refresh`, httpOnly, SameSite=Strict) is first-party:

- **Development:** Vite forwards `/api/*` to `http://localhost:8090` (see `vite.config.ts`).
- **Production (Render static site):** add these rules under *Redirects/Rewrites*, in this order:

| Source | Destination | Action |
| --- | --- | --- |
| `/api/*` | `https://<your-api-service>.onrender.com/api/*` | Rewrite |
| `/*` | `/index.html` | Rewrite |

The access token is kept in memory only. On every page load the app calls `POST /auth/refresh` once (the cookie travels with it) and gets a new access token, so a reload or a return visit within 30 days does not ask for the password again. All requests share one refresh call, so token rotation never trips reuse detection.

On the API service set `CORS_ALLOWED_ORIGINS` and `APP_WEB_BASE_URL` to the website's address and `COOKIE_SECURE=true`.

## Layout

| Folder | Contents |
| --- | --- |
| `src/api` | API client (tokens, refresh, errors), response types, TanStack Query hooks |
| `src/auth` | Session state: silent sign-in on load, login, logout |
| `src/components` | Sidebar layout, task and event editors, repeat picker, reminders, small UI pieces |
| `src/pages` | One file per screen: Today, Tasks, Calendar, Notes, Notifications, Settings, account pages |
| `src/lib` | Date helpers, repeat rules (RRULE), calendar layout, with unit tests |
| `src/index.css` | Design tokens (light and dark) and shared component classes |

Times are shown and entered in the browser's timezone. "Today" on the dashboard follows the timezone in Settings.
