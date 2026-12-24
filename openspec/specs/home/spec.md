# Home Specification

## Purpose
Phone home is a 1–1–1 dashboard: two debt totals, a short nearest-debt list, and one goal preview. Amounts can be masked from the top bar. Tablet home uses a separate combined balance card and is outside this phone-home contract except where noted.

## Requirements

### Requirement: Two equal debt cards
The phone home screen SHALL show two equal-width cards labeled «Мне должны» and «Я должен». Each card MUST display exactly one money figure: the remaining total for that direction.

#### Scenario: Totals on a populated home
- GIVEN unpaid debts in both directions
- WHEN the user opens phone home
- THEN the left card shows «Мне должны» and one remaining total
- AND the right card shows «Я должен» and one remaining total

#### Scenario: Card opens the matching debt list
- GIVEN phone home with no overdue debts in that direction
- WHEN the user taps «Мне должны» or «Я должен»
- THEN the app opens the Debts tab filtered to that direction and active debts

### Requirement: Overdue dots on home cards
Each home debt card SHALL show a small error-colored dot in the top-end corner when that direction has at least one unpaid debt with a due date that is already overdue. Paid debts and debts with no due date MUST NOT raise the dot.

#### Scenario: Only one direction is overdue
- GIVEN an overdue unpaid «Мне должны» debt and a future «Я должен» debt
- WHEN phone home is shown
- THEN the «Мне должны» card shows the overdue dot
- AND the «Я должен» card does not

#### Scenario: Overdue card opens overdue debts
- GIVEN a home card that currently shows the overdue dot
- WHEN the user taps that card
- THEN the app opens overdue debts

### Requirement: Privacy eye in the top bar
The home top bar SHALL include a visibility toggle. When amounts are hidden, money figures that honor privacy MUST render as the masked amount. The toggle tooltip MUST be «Скрыть суммы» while amounts are visible and «Показать суммы» while they are hidden.

#### Scenario: Hide amounts from the top bar
- GIVEN amounts are visible
- WHEN the user taps the top-bar eye
- THEN home debt cards, nearest-debt amounts, and the goal preview amount are masked

### Requirement: At most three nearest debts
When phone home is not in the first-run empty state, it SHALL list unpaid debts under «Ближайшие», sorted by the app’s due-date order, and MUST show at most three rows. Each row MUST show the person name, remaining amount, and a short due status when one exists.

#### Scenario: More than three unpaid debts
- GIVEN four or more unpaid debts
- WHEN phone home is shown
- THEN exactly three nearest unpaid debts appear in «Ближайшие»
- AND «Все» opens the Debts tab

### Requirement: One goal preview
When at least one incomplete goal exists, phone home SHALL show one goal preview under «Цели». The preview MUST be the incomplete goal with the highest progress fraction; equal progress prefers the later deadline, treating a missing deadline as last. The preview MUST show the goal name, one current-amount figure, and a progress bar.

#### Scenario: Several incomplete goals
- GIVEN two or more incomplete goals
- WHEN phone home is shown
- THEN only one goal preview is visible
- AND tapping it opens that goal

#### Scenario: No incomplete goals
- GIVEN every goal is completed, or there are no goals, and at least one unpaid debt exists
- WHEN phone home is shown
- THEN the «Цели» preview section is omitted

### Requirement: First-run empty add card
When there are no unpaid debts and no incomplete goal, phone home SHALL replace the nearest-debt list with an empty-state card. The card MUST include the «+ Добавить» action, and that action MUST start the add-debt flow.

#### Scenario: Empty home
- GIVEN no unpaid debts and no incomplete goals
- WHEN phone home is shown
- THEN the empty-state card is visible
- AND tapping «+ Добавить» opens add debt

### Requirement: Phone home quick actions
Below the nearest debts, phone home SHALL show quick actions «+ Долг», «Платёж», and «+ Цель». In personal mode the fourth action MUST be «Расход». In business mode the fourth action MUST be «Фото» when photo import is available; otherwise the personal fourth action MAY remain. Home debt totals MUST include only debts of the active mode.

#### Scenario: Personal mode actions
- GIVEN the app is in personal mode
- WHEN phone home is shown
- THEN the fourth quick action is «Расход»
