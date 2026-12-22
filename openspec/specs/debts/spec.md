# Debts Specification

## Purpose
Creating a debt, entering an amount, recording a payment, and sharing a person’s debt history stay short: a three-field add sheet, a pinned Save action, a tappable amount that restores the keypad, one swipe to pay, and one tap to share a PDF.

## Requirements

### Requirement: Three-field add-debt sheet
A new debt sheet SHALL show the direction switcher («Мне должны» / «Я должен»), the amount, and the name field with a contact picker. Extra fields MUST stay behind «+ Срок и детали» until the user expands them. Editing an existing debt MAY open with details already expanded.

#### Scenario: New debt starts collapsed
- GIVEN the user opens add debt
- WHEN the sheet appears
- THEN amount, name, and «+ Срок и детали» are visible
- AND due date, note, phone, email, currency, and loan category stay hidden until «+ Срок и детали» is tapped

#### Scenario: Details expand in place
- GIVEN a new-debt sheet
- WHEN the user taps «+ Срок и детали»
- THEN due-date chips, note, phone, email, and currency chips appear
- AND «Я должен» also shows loan-category chips

### Requirement: Save stays reachable
The add-debt sheet SHALL keep «Сохранить» in a footer outside the scrolling form body. «Сохранить» MUST remain displayed on a short screen and after details are expanded. The sheet MUST ask its dialog window to resize for the IME so keyboard insets can reach the sheet content. Focusing the name or note MUST hide the in-sheet amount keypad while the system keyboard is up.

#### Scenario: Save on a short screen
- GIVEN the add-debt sheet on a short display
- WHEN the user enters an amount and a name
- THEN «Сохранить» is displayed and can store the debt

#### Scenario: Save after expanding details
- GIVEN the add-debt sheet
- WHEN the user expands «+ Срок и детали»
- THEN «Сохранить» remains displayed

### Requirement: Amount tap restores the keypad
The large amount readout SHALL be tappable. Tapping it MUST clear text-field focus and hide the system keyboard so the amount keypad can return. After switching Name → Amount → Name → Amount, the previously typed amount MUST still be shown and the keypad MUST accept more digits.

#### Scenario: Switch from name back to amount
- GIVEN the user typed a name, which hid the amount keypad
- WHEN the user taps the amount readout
- THEN the keypad is shown again
- AND further digit taps append to the amount

### Requirement: One-swipe payment
An unpaid debt row SHALL accept a start-to-end swipe that starts payment. The swipe MUST NOT dismiss the row. Paid debts MUST NOT offer that payment swipe. End-to-start swipe MUST remind on an unpaid «Мне должны» debt and settle an unpaid «Я должен» debt.

#### Scenario: Swipe an unpaid debt
- GIVEN an unpaid debt in the debts list
- WHEN the user swipes the row from start to end
- THEN the payment flow opens
- AND the row stays in the list

### Requirement: Quick payment chips and undo
The quick payment sheet SHALL offer remainder and half chips when a remaining balance exists, plus fixed amount chips that are strictly less than the remaining balance. Saving a payment MUST show a confirmation with an undo action that reverses that payment.

#### Scenario: Chip fills the amount
- GIVEN a quick payment sheet with remaining balance above the chip value
- WHEN the user taps a smart chip
- THEN the amount field is filled with that chip’s amount

#### Scenario: Undo a saved payment
- GIVEN a payment was just saved
- WHEN the user taps undo on the confirmation
- THEN that payment is reversed

### Requirement: One-tap PDF history share
Debt history SHALL expose a PDF share action. One tap MUST build a PDF statement for that person and open the system share sheet with MIME type `application/pdf`.

#### Scenario: Share history as PDF
- GIVEN a debt history sheet
- WHEN the user taps the PDF share action
- THEN a PDF file is generated
- AND the Android share chooser opens for that PDF
