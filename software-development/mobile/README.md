# DailyLife mobile app

Expo (SDK 58) + React Native + TypeScript, React Navigation, TanStack Query. It uses the same API as the web app in [`../web`](../web) and covers the same features: Today, Tasks, Calendar, Inbox, Notes, Goals, Habits, Bills and renewals, Plan my day, Weekly review, Notifications and Settings.

## Run it on your phone (Expo Go)

1. Install **Expo Go** from the Play Store or App Store. Phone and computer must be on the same Wi-Fi.
2. Start the database and the API on the computer (`docker compose up -d` in `../infrastructure`, `run-local.cmd` in `../backend`).
3. Find the computer's Wi-Fi address: run `ipconfig` and read "IPv4 Address" (for example 192.168.1.20).
4. In this folder, copy `.env.example` to `.env` and put that address in `EXPO_PUBLIC_API_URL`.
5. Then:

```
npm install
npx expo start
```

6. Scan the QR code with Expo Go (Android) or the Camera app (iPhone).

If the phone cannot reach the API, allow Java through Windows Firewall for private networks, or test the address in the phone's browser: `http://<address>:8090/actuator/health` should show `{"status":"UP"}`.

| Command | What it does |
| --- | --- |
| `npx expo start` | Development server; scan the QR code with Expo Go |
| `npm run typecheck` | Type-check the app |
| `npx expo export --platform android` | Build the JavaScript bundle (a quick check that everything resolves) |
| `eas build -p android --profile preview` | Build an installable APK (needs an Expo account; done in the deployment increment) |

## How it differs from the web app

- **Sign-in:** the refresh token is kept in the phone's secure storage (Keychain / Keystore) and sent in the request body; the access token stays in memory (spec 11.5). The app signs in silently when opened.
- **Reminders:** set on the phone as local notifications from your pending reminders each time the app loads them (DEC-13). They fire without the server. Remote push is not used.
- **Calendar:** a week strip and a day agenda instead of the web's time grid.
- **Repeat:** presets only (daily, weekdays, weekly, monthly). A custom rule made on the web is kept and shown.
- **Password reset and account restore links** open the web app.

## Layout

| Path | Contents |
| --- | --- |
| `App.tsx` | Navigation (tabs + stack), signed-in and signed-out shells, reminder sync |
| `src/api` | API client, response types and query hooks (types and hooks are shared with the web app) |
| `src/auth` | Session state |
| `src/screens` | One file per screen |
| `src/ui.tsx`, `src/theme.ts` | Shared controls and the design tokens (light and dark) |
| `src/lib` | Dates, repeat rules, local notifications |
