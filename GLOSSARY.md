# GLOSSARY.md

Canonical product and domain terms for Money, plus naming rules.

## Terms (code name ↔ Russian UI)
| Code | Russian UI | Notes |
|---|---|---|
| `Debtor` / debts | Долги (app name «Долги») | A debt record; `DebtTab.OwesMe` = «Мне должны», `DebtTab.IOwe` = «Я должен» |
| Creditor / debtor (`DebtType`) | Кредитор / должник | Person on the other side of a debt |
| Payment | Оплата / платёж | Money paid toward a debt |
| Advance | Добавил к долгу | Amount added to an existing debt |
| `Goal` | Цели | Savings or action goals; steps = «Шаги к цели» |
| `Client` | Клиенты | Professional-mode counterpart |
| `Note` (`FinanceNote`) | Заметки | Regular («Обычная») or financial («Финансовая») notes |
| `Trash` | Корзина | Soft-deleted items, kept 30 days |
| Home | Главная / «Финансы» | Main screen |
| Calendar | Календарь | Debt due-date calendar tab |
| Backup | Резервные копии | Local PDF, TXT, or Excel file the user can open and read |
| Mode: `PERSONAL` | Личный | Default mode (`AppMode`) |
| Mode: `PROFESSIONAL` | Профессиональный / «Работа» | Client work mode |
| `Finora` | — | Legacy name; do not use for new code |

## Naming rules
- Full-screen composables end in `Screen` (avoid new `*Page` / plural `*Screens`).
- Modal bottom sheets end in `Sheet`; dialogs end in `Dialog`.
- No new `Finora` references.
- No `ui.*` imports in `domain`, `data` or `di`; shared models go in `domain.model`, preferences in `settings`, non-UI helpers in `domain.util` / `util`.
- User-facing text goes into `strings.xml` (`values`, `values-ru`, `values-en`), not hardcoded in Kotlin.
- Code identifiers are English; Russian only in string resources.
