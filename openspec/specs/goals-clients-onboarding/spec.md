# Goals, Clients, and First-Run Specification

## Purpose
Goals and clients stay one-figure rows with a single quick action. First launch is two skippable screens, currency follows the device locale, and the app starts in personal mode. Work mode, Autopilot, and «Моя цель» live under «Дополнительные инструменты» on «Ещё».

## Requirements

### Requirement: One-figure goal rows
A goal list row SHALL show the goal name, a progress bar, and exactly one progress figure: the current amount for a money goal, or completed/total steps for an action goal. An incomplete goal with a contribute action MUST show a «+» button whose minimum height is 48 dp.

#### Scenario: Money goal row
- GIVEN an incomplete money goal
- WHEN the Goals tab lists it
- THEN the row shows the goal name, one current-amount figure, and «+»
- AND tapping «+» starts a contribution

#### Scenario: Completed goal has no plus
- GIVEN a completed goal
- WHEN the Goals tab lists it
- THEN the «+» button is omitted

### Requirement: One-figure client rows
A client row SHALL show the client name and one debt figure. When that debt is greater than zero, the row MUST also show «+ Платёж», which opens quick payment for that client’s open debt. Saving that payment MUST offer undo.

#### Scenario: Client with an open debt
- GIVEN a client whose debt is greater than zero
- WHEN the clients list is shown
- THEN the row shows the name, one debt amount, and «+ Платёж»

#### Scenario: Client with no debt
- GIVEN a client whose debt is zero
- WHEN the clients list is shown
- THEN «+ Платёж» is omitted

### Requirement: Two-screen skippable onboarding
First launch SHALL present two onboarding pages: a welcome page and a currency page. Both pages MUST offer «Пропустить». Completing or skipping MUST mark onboarding finished and MUST store personal mode.

#### Scenario: Skip from welcome
- GIVEN onboarding has not been completed
- WHEN the user taps «Пропустить» on the welcome page
- THEN onboarding ends
- AND the app is in personal mode

#### Scenario: Finish from currency
- GIVEN the user continued to the currency page
- WHEN the user taps «Начать»
- THEN the chosen currency is stored
- AND onboarding ends in personal mode

### Requirement: Locale currency on first launch
The onboarding currency draft SHALL default to the device locale’s ISO currency, falling back to USD when the locale has none. The currency page MUST show the current code and allow picking another currency before start.

#### Scenario: Locale currency is preselected
- GIVEN a device locale with a known currency
- WHEN the currency onboarding page is shown
- THEN that locale currency is the draft value

### Requirement: Personal mode by default
Until the user changes it, the app mode SHALL be personal. Missing or unknown stored mode MUST resolve to personal. Onboarding complete and skip MUST both write personal mode.

#### Scenario: Fresh install
- GIVEN no stored app mode
- WHEN the home shell loads
- THEN the mode is personal

### Requirement: Personal and business mode switcher on More
«Ещё» SHALL show a «Режим» section at the top, above «Данные и защита», with «Персональный» and «Бизнес». Personal mode is the default. Switching mode MUST persist across restarts. In business mode the debts surfaces MUST show only client debts, and new debts MUST be stored as business/client debts.

#### Scenario: Personal mode More page
- GIVEN personal mode
- WHEN the user opens «Ещё»
- THEN the «Режим» switcher is visible at the top
- AND «Персональный» is selected

#### Scenario: Business mode isolates client debts
- GIVEN the user switches to «Бизнес» from «Ещё»
- WHEN home, debts, search, totals, and trash are shown
- THEN only business/client debts appear
- AND switching back to «Персональный» shows only personal debts
