# Backup and restore

The Android app saves a full local backup as a human-readable PDF, TXT, or Excel
file. The user can open that file on the phone, read debts, payments, and goals,
and later restore from the same file.

## Formats

- **PDF** — a printable document with Cyrillic text. The app also stores the
  restore payload inside the PDF so the same file can be imported.
- **TXT** — UTF-8 text with sections for debts, payment history, and goals, plus
  a restore block used by the app.
- **Excel (`.xlsx`)** — sheets for Долги, История платежей, Цели, and Контакты,
  plus a restore sheet used by the app.

Files are written through the Android Storage Access Framework. After export the
user can open or share the saved file.

## Restore semantics

1. The app reads the selected PDF, TXT, or Excel file and shows a preview of
   record counts.
2. Confirmed restore runs under `SyncWriteGuard`.
3. Room business tables are replaced in one Room transaction. Local numeric IDs
   are regenerated and relationships are rebuilt from portable sync IDs.
   `sync_queue` and sync tombstones are cleared.
4. Portable preferences and the optional vision image are replaced. If apply
   fails, the app attempts to restore the exact prior Room state, preferences,
   sync state, and image.
5. Reminder, messaging, autopilot, weekly check-in, voice, widget, and calendar
   reconciliation runs afterward. A reconciliation failure is returned as a
   warning; it does not undo an otherwise successful restore.

Restore replaces local data; it does not merge with it.

## Included data

- Savings goals, debts, debt payments, transfers, expenses, and luck-diary entries.
- Portable user, privacy, gamification, autopilot, weekly check-in, advisor,
  goal-psychology, calendar-behavior, personal-debt notification, voice,
  language, currency, onboarding, and welcome preferences.
- Phone number and email stored on debt records.
- The current vision image, when valid and within the size limit.

## Delete behavior

**Delete all local data** clears local Room data, local preferences, the vision
image, sync device ID, backup status, schedules, notifications, and linked
calendar events where permission permits. Saved PDF, TXT, and Excel files on
disk are left untouched.
