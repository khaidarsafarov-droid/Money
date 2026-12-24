# STATE.md

Short snapshot of where the Money project stands. Update it when a milestone or decision changes.

## Current status
- **Android app** (`app/`): Kotlin + Jetpack Compose, Room **v33**, encrypted with **SQLCipher** (key in Android Keystore). Offline-first.
- **Web** (`web/` + `packages/shared/`): React 19 + Vite standalone companion dashboard; stores data in browser `localStorage`; no sync with Android.
- **OpenSpec**: initialized (PR #101). Specs live in `openspec/specs/`.
- **Completed**: Batch 1 merged on `master` (PR #102, `9b9c6fb`). **Active branch**: `fix/architecture-audit-p2` — Batch 2 of the architecture audit fixes.

## Confirmed decisions
- **applicationId**: release/Play uses `com.finhome.money`; debug installs keep `com.example.money` so local Debug builds update the existing phone app. Kotlin `namespace` stays `com.example.money`.
- **Play-restricted permissions removed**: `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` and `SCHEDULE_EXACT_ALARM`. Debt reminders use **WorkManager** only.
- **Web↔Android P2P sync removed** completely. Web is standalone; Android backup/export and Android↔Android local P2P are unchanged.
- **Layering enforced by CI test**: `ArchitectureLayerTest` fails if `domain`, `data`, or `di` imports `com.example.money.ui.*`.
- **Legacy `Finora` cleanup**: renamed `Finora.kt` → `MoneyVisuals.kt`, `HomeFinora.kt` → `HomeOverviewSections.kt`, and all `Finora*` symbols.
- **Oversized files split**: `HomeScreen.kt`, `BackupBundleCodec.kt`, `DebtorRepositoryImpl.kt`, `MoneyPreferencesStore.kt`, and `web/src/pages/Dashboard.tsx`.
- **UI strings & style**: `IncomeIdeasDialog` strings moved to `strings.xml` (`ru`/`en`); added `.editorconfig` and `.prettierrc`.
- **Workflow**: work on Money locally on `DESKTOP-KDN2ELC` first (local Cursor / CLI); fall back to direct agent work only if local Cursor cannot handle it.

## Remaining follow-ups
- Add ktlint/detekt (Android) and ESLint (web/shared) CI gates once formatting baseline is agreed.
- Unify legacy screen suffixes (`NotesPage`, `ClientsScreens`) and remaining `ui.*` imports in `notification`/`widget`/`autopilot`.
- Play follow-ups: justify `READ_CONTACTS`, `READ_CALENDAR`, `WRITE_CALENDAR`.
