# Settings UI guidelines (OneUI style)

Every settings screen in `app/src/main/java/io/github/soclear/oneuix/ui/category`
must follow these rules. `./gradlew :app:verifyOneUISettingsUi` (wired into
`preBuild`) fails the build when a pane breaks them.

## Rule 1 — one layout wrapper per pane

A `DetailPane*` composable starts with **either**:

- `OneUILayout(title = ..., modifier = modifier) { ... }` — panes with several
  sections or extra controls, or
- `OneUIPackagePane(title = ..., modifier = modifier) { ... }` — single-card
  package panes (Bixby, Galaxy Store, Health, My Files, NFC, Theme Store, …).

Never hand-roll a scrollable `Column` for a pane (the old `PackagePane` did
that and lost the OneUI header, padding, background and card styling). Do not
use `PackagePane`; it has been removed.

Extra panes hosted inside their own `Scaffold`/`TopAppBar` (`ExtraPane*`) use
`OneUICard` blocks inside a padded, scrollable `Column`.

## Rule 2 — every settings row lives inside a card

Rows (`SwitchItem`, `SelectItem`, `SimOperatorItem`, `ForceStopApp`,
`ChargingLimitItem`, `ListItem`) **must** be inside one of:

- `OneUICard { ... }` — a single card,
- `OneUISection(title) { ... }` — section header + card (use this instead of
  writing a title and a `OneUICard` separately), or
- `OneUIPackagePane(title) { ... }` — header + single card.

Do not wrap rows in a raw `Surface` with your own shape/colour; all card
styling lives in `ui/component/OneUISettings.kt` (`OneUICard`).

## Rule 3 — dividers and grouping

- Separate rows inside a card with `OneUICardDivider()`. Do not copy the
  `HorizontalDivider(padding(...), thickness = 0.5.dp, ...)` block around.
- A card is a single visual unit: never place a divider or another row between
  two cards. If two cards belong to the same group, merge them into one
  `OneUICard` and put `OneUICardDivider()` between the rows.
- Related rows belong in the same card; unrelated groups get separate
  `OneUISection`s or cards.

## Adding a new pane — checklist

1. Wrap with `OneUILayout` or `OneUIPackagePane`.
2. Put every row inside `OneUICard` / `OneUISection` / `OneUIPackagePane`.
3. Use `OneUICardDivider()` between rows; no stray dividers between cards.
4. Run `./gradlew :app:verifyOneUISettingsUi` (or any build, which runs it via
   `preBuild`).

The shared primitives live in
`app/src/main/java/io/github/soclear/oneuix/ui/component/OneUISettings.kt`.
