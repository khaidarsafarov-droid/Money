# Motion, Accessibility, and Battery Specification

## Purpose
Motion uses shared spring physics, stays one-shot, and stops when the system animator or transition scale is zero. Touch targets that declare a minimum size use 48 dp. Idle screens do not run looping background animation.

## Requirements

### Requirement: Shared spring motion
Interactive motion SHALL use the app motion tokens: spatial springs for movement, critically damped springs for opacity and color, a light press scale, and snap animations when motion is disabled.

#### Scenario: Motion on
- GIVEN animator and transition scales are greater than zero
- WHEN a spatial transition runs
- THEN it uses the shared spatial spring

#### Scenario: Motion off snaps
- GIVEN motion is disabled
- WHEN a motion spec is requested
- THEN the animation snaps with no spring travel

### Requirement: Liquid pill indicators
Segmented switchers SHALL move a filled pill to the selected segment with the spatial spring while motion is on. The pill MUST snap when motion is off. Selecting a segment MUST expose tab semantics.

#### Scenario: Switch debt direction
- GIVEN the add-debt direction switcher
- WHEN the user selects the other direction
- THEN the pill moves to that segment

### Requirement: Depth behind sheets
While a modal sheet is open and motion is on, the underlying screen SHALL scale down and round its corners. Nested sheets MUST keep a single depth host. When motion is off, the underlying screen MUST stay at full scale.

#### Scenario: Open a sheet
- GIVEN motion is on
- WHEN a modal sheet opens
- THEN the screen behind it scales down

### Requirement: One-shot staggered list entrances
Goal, debt, and client lists SHALL play a staggered entrance once per list key: later rows delay by a fixed step, capped after a fixed number of rows, then the entrance finishes. Recycled or later appearances MUST NOT replay that entrance. When motion is off, rows MUST appear immediately.

#### Scenario: First visit to a list
- GIVEN motion is on and the list has not finished its entrance
- WHEN rows appear
- THEN they fade and rise in a short stagger, then stay put

### Requirement: Peak-end celebrations
Completing a debt or a goal SHALL show a one-shot celebration overlay that ends on its own or when tapped. With motion on, the overlay MAY include a short particle burst. With motion off, the overlay MUST skip particles and finish after a short static display.

#### Scenario: Goal completed
- GIVEN a goal becomes completed
- WHEN the celebration appears
- THEN it dismisses itself after the celebration window or immediately on tap

### Requirement: Minimum touch targets
Controls that set an explicit minimum size SHALL use at least 48 dp. Amount keypad keys MUST be at least 58 dp. Goal «+», client rows, quick-payment chips, and the phone dock MUST meet the 48 dp minimum.

#### Scenario: Goal plus button
- GIVEN an incomplete goal row
- WHEN the «+» button is shown
- THEN its height is 48 dp

### Requirement: Reduce Motion and animator scale
Motion MUST be treated as disabled when either the system animator duration scale or the transition animation scale is 0. In that state, springs, shared bounds, list entrances, sheet depth, press scale, and celebrations MUST NOT travel.

#### Scenario: Animator scale zero
- GIVEN animator duration scale is 0 and transition scale is 1
- WHEN the UI checks motion
- THEN motion is disabled

#### Scenario: Transition scale zero
- GIVEN animator duration scale is 1 and transition scale is 0
- WHEN the UI checks motion
- THEN motion is disabled

### Requirement: No looping idle animation
The Android UI MUST NOT run continuous or looping idle background animations. Decorative motion MUST be tied to a user action, a one-shot entrance, a sheet, or a celebration that ends.

#### Scenario: Idle home
- GIVEN phone home is visible and the user is not interacting
- WHEN the screen sits idle
- THEN no looping background animation continues
