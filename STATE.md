# STATE.md

Short snapshot of where the Money project stands. Update it when a milestone or decision changes.

## Current status
- **Android app** (`app/`): Kotlin + Jetpack Compose, Room **v33**, encrypted with **SQLCipher** (key in Android Keystore). Offline-first.
- **Web** (`web/` + `packages/shared/`): React 19 + Vite standalone companion dashboard; stores data in browser `localStorage`; no sync with Android.
- **OpenSpec**: initialized (PR #101). Specs live in `openspec/specs/`.
- **Base**: `master @ 69f847f`. **Active branch**: `fix/architecture-audit-p1` (PR #102) — Batch 1 of the architecture audit fixes.

## Confirmed decisions
- **applicationId**: `com.finhome.money` (was placeholder `com.example.money`). Kotlin `namespace` stays `com.example.money`.
- **Play-restricted permissions removed**: `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` and `SCHEDULE_EXACT_ALARM`. Debt reminders use **WorkManager** only.
- **Web↔Android P2P sync removed** completely. Web is standalone; Android backup/export and Android↔Android local P2P are unchanged.
- **Layering**: `domain`, `data` and `di` must not import `ui.*`. `DebtTab`/`DebtorFilter`/`DebtorSort` → `domain.model`; onboarding/welcome prefs → `settings`; `Formatters` → `domain.util`.
- **Workflow**: work on Money locally on `DESKTOP-KDN2ELC` first (local Cursor / CLI); fall back to direct agent work only if local Cursor cannot handle it.

## Open items (Batch 2)
- Split oversized files: `HomeScreen.kt`, `BackupBundleCodec.kt`, `DebtorRepositoryImpl.kt`, `MoneyPreferencesStore.kt`, `Dashboard.tsx`.
- Move ~141 hardcoded Russian strings from Kotlin into `strings.xml` (`ru`/`en`).
- Add ktlint/detekt (Android) and ESLint/Prettier (web/shared) checks in CI.
- Clean up legacy `Finora` naming (e.g. `HomeFinora.kt`); unify screen suffixes (`NotesPage`, `ClientsScreens`).
- Remaining backwards `ui.*` imports in `notification`/`widget`/`autopilot` (`DebtReminderShare`, `NotificationPermissions`, theme colors).
- Play follow-ups: justify `READ_CONTACTS`, `READ_CALENDAR`, `WRITE_CALENDAR`.
