# HouseKeeper: Project memory

Decisions, conventions and quirks that aren't obvious from the code. **Read this and [`progress.md`](progress.md) before starting any work.** Keep it current: every PR that adds or changes a decision, convention or fact updates this file and adds a line to the decision log. See `CLAUDE.md` for the full working agreement.

## Where things live

| What | File |
| --- | --- |
| Feature specification (what and why) | `HouseKeeper-Feature-Spec.md` |
| Feature tracker (what's built) | `progress.md` |
| Design tokens + components (single source of truth) | `design/hk.css` |
| Gas cylinder drawing + projection maths (port of the Compose Canvas) | `design/hk-cylinder.js` |
| Design system reference (every component, every state) | `design/design-system.html` |
| Clickable prototype (deep links: `prototype.html#gas`, `#reports`, …) | `design/prototype.html` |
| Earlier explorations (not current) | `design/variants.html`, `design/light-variants.html` |

The design pages open straight from disk in a browser. There is no build step.

## Design decisions

- **Direction: Amber Daylight.** Light theme. Its layout comes from exploration B ("Meter Display"), with the Home utility icon tiles taken from C.
- **Amber is a fill, not a text colour.** `#FFB020` is used for primary buttons, the Scan button, switches and selected states, always with `#241800` ink on top. Amber as text or icons uses `#8F5600`, because `#FFB020` on white is only 1.8:1.
- **Fonts:** Roboto for words. Roboto Mono for anything read off a meter: readings, units, rand, countdowns, join codes and uppercase labels.
- **Utility colours** are separate from brand and status colours: electricity `#B86E00`, water `#0A7C96`, gas `#C9402A`. They pass only 3:1, so use them for icons, charts and large numbers, never small text.
- **Ink shades:** small text on the water and gas soft backgrounds uses `--water-ink` `#09728A` and `--gas-ink` `#B93B27`. The base water/gas colours are only 4.2 and 4.1:1 there.
- **Success is `#1C7943`** (was `#1E7F47`, which was 4.31:1 on its soft background, below AA for badge text).
- **Daily usage is always a bar chart**, never a line graph. Grey bars are normal days, gas-red are anomalies, hatched are projected days, ink is the selected day, with a dashed average line.
- **Utility tiles are one component used twice.** On Home they open the scanner and show "last logged". On Reports they pick the utility, show the month-end value, and the selected tile gets a 2 dp amber border.
- **Scan button**: a raised amber button in the centre of the bottom nav on every tab. Four tabs: Home, Reports, Household, Settings.
- **The scanner shows** the OCR model in use, the utility switch, a Type option, and a digit-by-digit result where an unsure digit can be tapped to fix.
- **Activity is shown in a card** (avatar, action, mono value, when), never as loose text.
- **Gas cylinders always appear in their own colour and size proportions**, including list rows and the Home gas row. Never use a generic gas icon for a cylinder.
- **Report stats**: next 7 days with a confidence badge, month-end use, month-end cost, and what it's based on.
- **Every screen designs its empty, loading and error states.** An empty state says what's missing and why it matters, and gives one action.
- **Undo over confirm.** Saves show a snackbar with UNDO. When the screen closes on save (top-up), the snackbar is shown by the app-level `HkSnackbarHost` in `AppNavHost`'s Scaffold, and UNDO goes through an activity-scoped ViewModel. Only irreversible actions open a confirmation dialog, and its button names the action.

## Utility types (`entry/data/local/UtilityType.kt`)

- Only **ELECTRICITY, WATER, PROPANE** (LPG cylinders). Natural gas (`UtilityType.GAS`, m³) was removed. The prototype only has LPG, and it wins over the spec's "natural gas" meter type.
- An entry's utility is **inferred from its description text** (`Entry.utilityType` → `UtilityType.fromString`). Legacy "gas"/"natural"/"🔥" descriptions map to PROPANE, and "m³"/"m3" maps to WATER. Never let an unknown gas entry fall through to ELECTRICITY, or it distorts electricity reports.

## Theme tokens in code (`ui/theme/`)

- Wrap UI in **`HouseKeeperTheme`** (in `MainActivity`). Read tokens with **`HkTheme.colors`**, `HkTheme.type`, `HkSpacing`, `HkRadius`, `HkElevation` and `HkMotion`. Names mirror `design/hk.css` one to one: change both together, design first.
- **Material mapping gotcha:** `MaterialTheme.colorScheme.primary` is **amber *text*** (`#8F5600`), because about 40 existing screens tint text and icons with it. The amber **fill** is `colorScheme.primaryContainer` / `HkTheme.colors.primary`. So stock M3 `Button`s render brown until `HkButton` (progress 0.4) replaces them. New components use `HkTheme.colors`, not `colorScheme`.
- `surfaceTint` = surface (white), so elevated cards and nav bars don't get a brown tonal tint.
- **Light only, dynamic colour off.** Dark mode is designed in the prototype first (progress 0.17).
- **Fonts:** Roboto = system sans. Roboto Mono is bundled as static `res/font/roboto_mono_regular.ttf` and `roboto_mono_medium.ttf` (400/500 only; Apache 2.0, see `THIRD_PARTY_NOTICES.md`). Static files avoid the experimental variable-font API in Compose BOM 2023.06. The mono `label` style is uppercase by design: callers pass `text.uppercase()`.
- **`R` lives in `de.yanneckreiss.cameraxtutorial.R`** (the Gradle `namespace`), not the source package `de.yanneckreiss.mlkittutorial`.
- **Buttons:** use `HkButton(text, onClick, variant, size, leadingIcon, enabled, loading, loadingText)`. Never use stock M3 `Button`: it renders brown because of the mapping above. Pick one Primary per area; Danger only behind a confirmation dialog. Loading keeps the colours and ignores taps; feedback is the pressed colour, not a ripple. State colours live in the pure function `hkButtonColors()`, which `HkButtonColorsTest` covers.
- **Text inputs:** use `HkTextField` (label always above, never placeholder-only) or `HkReadingField` (mono 24 digits, unit on the right, decimal keypad). Show validation through `status` (None / Success / Warning / Error) plus one `message`. Warning means "looks wrong but can save" (sense checks); Error blocks saving. Don't use `OutlinedTextField`. State colours live in `hkFieldColors()`, covered by `HkFieldColorsTest`.
- **Selection controls:**
  - `HkChip` filters or picks from a short list. Selected chips show a check by default, and `trailing` holds extras such as the "NOW" tag.
  - `HkSegmentedControl` (with `HkSegment(value, label, icon)`) switches a view or picks one of 2–4 options.
  - `HkSwitchRow` and `HkRadioRow` make the whole row the touch target, so the inner `HkSwitch`/`HkRadio` gets `onCheckedChange = null` / `onClick = null`. Switches apply immediately, with no Save.
  - Don't use M3 `FilterChip`, `Switch` or `RadioButton`. Colours live in pure functions covered by `HkSelectionColorsTest`.
- **Badges, tags, avatars:**
  - Use `HkBadge(text, tone)` or the presets: `HkConfidenceBadge`, `HkSyncBadge` (`compact` = icon only), `HkSeverityBadge` and `HkChangeBadge`.
  - In `HkChangeBadge`, usage going **up is Danger** by default. Keep the label short ("vs Oct"); badges are one line with an ellipsis, so put details in a caption.
  - `HkTag` is the uppercase mono label (roles; OWNER = Accent; Finished; Sponsored).
  - `HkAvatar(name)` shows initials with a stable tone from `avatarToneFor(id)`, never other members' photos.
- **Cards and rows:**
  - Use `HkCard` (white, 1 dp border, never a shadow; `onClick` makes it pressable). Use `contentPadding = PaddingValues(0.dp)` with `HkListRow`s, setting `showDivider` on all but the last row.
  - Show values with `HkListValue` (mono), icons with `HkIconBadge(icon, tone)` and navigation with `HkChevron()`.
  - Utilities map through `UtilityType.icon()`, `.iconTone()` and `.shortName()`; PROPANE shows as "Gas" with `PropaneTank`.
- **`HkUtilityTile` is the one tile for Home and Reports.** Without `selected` it's a button (Home, "last logged"). With `selected = true/false` it's a Tab-role picker (Reports, `supportingIsValue = true` for the mono month-end value).
- **Loading (`HkLoading.kt`):**
  - First loads show skeletons in the content's shape (`HkSkeletonListRow`, `HkSkeletonTile`, `HkSkeletonText`, or `Modifier.hkSkeleton()` for anything else). Cached data shows straight away; refresh quietly.
  - A loading screen shows no actions (the prototype's Home and Reports loading states have none): hide buttons until the data arrives.
  - Spinners (`HkSpinner`) only inside the busy control. `HkProgressBar(null)` is the indeterminate bar for sync/uploads.
  - Always pair `HkProgressBar` with a caption giving the amount ("Downloading… 62%"): amber on `surface2` is under 3:1, so the bar alone isn't enough.
  - Skeleton blocks are hidden from TalkBack; give the containing block one `contentDescription` ("Loading readings").
  - All loading animations stop when the system animator scale is 0 ("Remove animations").
  - The shimmer highlight `#F8F9FA` was hard-coded in `hk.css`; it's now the `--sk-highlight` / `skeletonHighlight` token (same value).
- **Feedback (`HkFeedback.kt`):**
  - Snackbars confirm what the user just did: `snackbarHost = { HkSnackbarHost(state) }`, then `state.showHkSnackbar(message, actionLabel = "UNDO", icon, tone)`. Don't use M3 `SnackbarHost`/`showSnackbar`.
  - The host times snackbars (6 s with an action, 4 s without, longer when TalkBack asks), so `HkSnackbarVisuals` is always `Indefinite`.
  - Copy follows the prototype: "Reading saved · 3 733.4 kWh", "Logged new 9 kg cylinder", "Deleted 9 kg cylinder log". No exclamation marks.
  - Banners (`HkBanner`) describe state and stay until it changes (offline, syncing, synced, failed + Retry). Alert cards (`HkAlertCard`) ask the household to act.
  - The alert label uses `warning`, not `elec` as drawn: `elec` text on `elecSoft` is under 4.5:1.
  - Snackbar icon colours `#6FD49A` / `#F2B8B5` were hard-coded in the design system; they're now `--success-on-inverse` / `--danger-on-inverse` (same values).
- **Sheets and dialogs (`HkOverlays.kt`):**
  - Short tasks that keep context (export, share code, log a top-up) go in `HkBottomSheet(onDismissRequest, title, subtitle) { … }`. Don't use M3 `ModalBottomSheet` directly, and don't expose `SheetState` (it's experimental in M3 1.1 and forces opt-ins on callers).
  - Dialogs are only for destructive actions that **can't be undone**: `HkConfirmDialog(title = "Delete this reading?", message, confirmLabel = "Delete reading", …)`. The button names the action, never "OK".
  - If it can be undone, delete straight away and offer UNDO in a snackbar instead (as the gas and history deletes do).
  - While `loading`, the dialog can't be cancelled or dismissed; dismiss it when the work finishes.
  - Forms go in sheets, not M3 `AlertDialog`.
- **Empty states (`HkEmpty.kt`):**
  - Three parts: what's missing, why it matters, one action that fixes it. Never a dead end, never a made-up number. Errors ("Couldn't load…" + Try again) use the same component.
  - `art = HkEmptyArt.Amber` and a Primary button only for first-run invitations (first reading, share household); otherwise Neutral art and a Secondary button.
  - Put it in `HkCard(contentPadding = PaddingValues(0.dp))`. Skip the button only when the fixing action is directly on screen (gas history sits under the save button).
  - To log a reading from elsewhere, navigate with `UtilityType.logRoute()` in `AppNavHost` (electricity and water open the scanner, gas opens the tracker).
- **Icon buttons and Scan (`HkIconButtons.kt`):**
  - `HkIconButton(icon, contentDescription, onClick)` is bordered white for app-bar actions. Use `bare = true` for back arrows, pager arrows and row actions; `showBadge = true` for unread (say so in the description).
  - Icons are `text2`, not amber; pass `tint` only for a real state (e.g. the cylinder being edited uses `primaryText`). Don't use M3 `IconButton`.
  - Descriptions are short and specific ("Back", "Delete 9 kg cylinder log").
  - `HkScanFab` is the only amber-filled element besides primary buttons. It belongs in the centre of the nav bar (0.13), disabled for viewers.
  - Focus rings come from `Modifier.hkFocusRing(focused, tokens.focus, radius)`; reuse it for any new pressable control.
- **Navigation (`HkNavigation.kt`, `AppNavHost.kt`):**
  - Tabs are Home (`METER_SELECTION`), Reports, Household and Settings, with `HkScanFab` in the middle. The bar shows only on those four routes (`TabRoutes`); scanner, gas tracker and other inner screens hide it.
  - Switch tabs with `navController.navigateToTab(tab)` (pop to start with saveState, launchSingleTop, restoreState). Never `navigate(REPORTS)` directly.
  - Tab screens take `onNavigateBack = null` and show no back arrow.
  - Scan opens the electricity scanner (it has its own utility switch).
  - `HkType.label` is **mono**; use `type.body.copy(...)` for Roboto labels such as tab names.
  - New screens use `HkAppBar(title, onBack, actions)` instead of M3 `TopAppBar`.
- **Daily usage chart (`HkBarChart.kt`, `DailyUsageCalculator.kt`):**
  - Daily usage is always bars: grey normal, gas-red anomaly, hatched projected, ink selected, dashed average. Labels/readouts use the mono uppercase label style.
  - Values come from **consecutive meter readings** (change ÷ days between them, spread over those days), not the stored `unitsConsumedSinceLastVisit` / `daysElapsedSinceLastReading`, which manual and water saves fill wrongly (always 1 day, sometimes the whole meter value).
  - Days with no covering pair of readings get **no bar**. Future days in the current month are projected from the measured average, only if there is one.
  - Meter direction isn't stored yet: if most changes go down it's a prepaid countdown (a rise = top-up, skipped); otherwise cumulative (a fall = reset, skipped). Replace with the real meter type when meter setup exists.
  - Anomaly bars use `AnomalyDetector.isSpike` (>1.75 σ and >55% above the mean), so red bars and anomaly alerts agree.
- **Stat grid (`HkStats.kt`, `ReportStatsCalculator.kt`):**
  - Cells are `HkStat(label, value, unit, footer)`; `value = null` shows a faint "—". Footers: `Delta` (up = danger, down = success for usage), `Note`, or `Confidence` (null = "Not enough data").
  - Reports figures come only from real readings: no estimate under 3 readings in the month; confidence 3–5 low, 6–9 medium, 10+ high. Month use = measured days + average for the rest ("est."). Change vs last month only when both months have enough data.
  - Current month shows "Next 7 days"/"Month-end use"; past months show "Per day"/"Month use".
  - Cost stays "—" / "Set a tariff" until a tariff is set (Tariffs sheet, 4.5). Don't add default prices.
- **Tariffs (#42, `tariff/`):**
  - `TariffStore` keeps them as JSON in `tariff_prefs` SharedPreferences (like `AlertStore`), so no Room migration. Moves to household settings on the server later.
  - `TariffMath.rateFor` gives rand per default unit (kWh, L, kg). Electricity: typed rate, else the newest top-up with an amount (R ÷ kWh). Saving the same value as the top-up rate stores nothing, so new top-ups keep updating it. Water: R/kL ÷ 1000. Gas: the active cylinder's size price, else the smallest priced size.
  - "So far" is use on measured days only (`measuredUse`), not projected days.
  - Home's month cost row adds up every priced utility. "vs last month" needs every one of them comparable: meters use the Reports rule (`changeVsPrevious` non-null); gas needs last month covered by cylinders day by day. Without this, a cylinder that started on 30 Nov gave "+2900% vs Nov".
  - Money: `formatRand` gives "R1 080" (space thousands) and two decimals under R100; rates use `formatRate` "R2.89". Home already has a different `formatRand` ("350", no R) for top-ups: import the tariff one under an alias, or the explicit import wins and the top-ups show "RR350".
- **Settings (#39):**
  - Rows the prototype shows but the app can't back yet (profile card, Units & currency, Theme, Ad preferences, Delete account) are left out rather than shown as dead rows. Add each with its feature (accounts 5.x, dark theme, ads).
  - Scanner models: tapping one that isn't on the phone downloads it, and it's selected only when the download completes. Downloads go to `<file>.part` and are renamed when complete, so a half file never counts as downloaded.
  - Gotcha: never put a `MutableMap` in a `StateFlow` and mutate it. StateFlow compares by equality, so later updates aren't emitted. That's why the download showed "0%" forever. Use `_flow.update { it + (k to v) }`.
  - Model names follow the prototype ("ML Kit", "7-segment model", "Slashed-zero model"); sizes are the real downloads (2.3 MB, 4.1 MB). Ids and filenames are unchanged, so saved selections and downloads still work.
- **Notifications (#38), local until the backend sends push (spec §6 "Server-side scheduling"):**
  - `AlertsEngine.check` (pure) decides what's due: buy electricity (prepaid, ≤3 days, id per day so it repeats daily until a top-up), gas low (active cylinder ≤5 days, once per cylinder), log nudge (≥4 days since the last electricity/water reading, once per last reading), unusual usage (warning/critical spikes from the last 14 days, once per reading; not "Propane Gas [kg]" readings), monthly summary (first week of the month, once per month; use only, no rand).
  - The alert **id is the de-duplication key**; `AlertStore.add` drops ids already logged. Keep ids stable when changing copy.
  - `AlertStore` keeps the log (newest 100) and settings as JSON in `notification_prefs` SharedPreferences, like the gas cylinders: no Room table or migration. Defaults follow the prototype: everything on except the nudge, quiet 22:00–06:30.
  - `AlertsService.refresh()` logs only (the centre and app start call it); `refreshAndPost()` also posts unread, unposted alerts from the last 2 days, unless it's quiet hours or permission is missing. `UtilityAnomalyWorker` keeps its name (scheduled unique work) and now just calls `refreshAndPost()` through a Hilt `@EntryPoint`.
  - Leaving the centre marks everything read (clears the bell dot). A tapped system notification carries `alert_target`; `MainActivity` → `AppNavHost(openTarget)` opens the screen.
  - POST_NOTIFICATIONS is asked for from a banner on Notification settings ("Permissions on demand"), not at launch.
  - Not built yet: join requests (need households), per-alert thresholds, per-household settings.
- **Stat cells can be tappable** (`HkStat.onClick`) and have a `Link` footer (primary-text "Set a tariff"), as in the prototype's `.link`.
- **Reports screen (#37)** follows `#reports`: tiles, month chips + Custom, stat grid, chart with a footnote, Custom period / Export buttons. The old "Logged readings" list is gone (not in the prototype; History has the readings), along with `TrendsProjectionEngine`, `UtilityToggleRow` and `MonthSelectorRow`.
  - `buildReportsState` (in `ReportsViewModel.kt`) is a pure function so tile values, gas and period figures are unit-tested.
  - **Gas on Reports comes from cylinders, not readings** (`GasReportCalculator`): each day gets the kg/day of the cylinder in use that day (a finished one's own rate, the active one's household average), hatched ahead in the current month. Needs one used-up cylinder; confidence 1–2 low, 3–5 medium, 6+ high. The old "Propane Gas [kg]" readings are ignored.
  - **Custom period** (`PeriodEstimator`): presets start today, picked dates are inclusive. Readings use `RunOutCalculator.rateWindow`; gas uses `GasProjection.kgPerDay`. A rate always shows at least Low confidence (it rests on 2+ readings), and the caption says what it's based on and up to when. Expected cost appears once a tariff is set ("at R2.89 / kWh"). No weather adjustment yet, unlike the prototype copy.
  - **Export** (`ReportExporter`): PDF via `PdfDocument` (A4, period, totals, daily bars, reading list) or CSV `date,reading,change_since_previous,unit`, shared from `cache/exports` through the FileProvider. Not offered for gas yet. No household name, "logged by" or Copy link until households and the backend exist.
  - `HkBarChartCard` has a `footnote` slot; `CylinderDatePickerDialog` takes an optional `title`.
  - Month chips are a scrolling `Row`, not a `LazyRow`: a keyed LazyRow jumped to "Custom" when the months loaded.
- **Compose 1.5 gotcha:** never `return@Column` / `return@Row` (early return inside an inline layout lambda) in a composable. It corrupts the composer's group stack and crashes at launch (`ArrayIndexOutOfBoundsException` in `IntStack.peek2`). Split into composables and use `if`/`when`.
- **Home (`home/`):** `HomeViewModel` combines all readings with `GasCylinderRepository.cylinderHistory` through the pure `buildHomeState` (unit-tested). "Has a cylinder" = an `isActive` cylinder in history (the repository's `activeCylinder` is a default 9 kg one when nothing is saved, so don't use it for that). Rows and the hero's Details open the Usage screen for that utility.
- **Run-out hero (`home/RunOutCard.kt`, `RunOutCalculator`):**
  - Prepaid only: shown when the electricity meter counts down (same majority rule as the bar chart). A meter that counts up isn't prepaid, so Home keeps the plain electricity row. With a hero, the electricity row is hidden (prototype `#home`).
  - Needs 3 readings on different days; before that the hero says "Needs N more readings" with an `n of 3` bar.
  - Rate = usage over the newest intervals adding up to at least 7 days (top-ups skipped). Units left today = last reading − rate × days since it, never below 0; when it hits 0 the caption says "Probably ran out around …". Readings 2+ days old add "Estimated from your 28 Oct reading · scan to update".
  - Urgency: < 3 days danger number + gas-red gauge; ≥ 7 success; otherwise electricity amber. Gauge = round(days ÷ 14 × 20), 1–20 segments.
  - "Log top-up" opens the electricity scanner until the top-up flow (2.9) exists. "Buy electricity" isn't shown until there's a preferred vendor (7.6).
- **Usage screens (`usage/`, route `usage/{ELECTRICITY|WATER}`):**
  - Top: run-out hero for prepaid electricity; "Needs N more readings" under 3 reading days; otherwise a 2-cell stat grid (Per day, Month-end use vs last month).
  - Per day everywhere (Home row, Usage, hero) is `RunOutCalculator.rateWindow`: the newest intervals covering at least a week. Name the window's end when it's old ("13 days to 28 Oct"), never imply it's current.
  - Chart = this month's `DailyUsageChart`; the highest red bar is explained under it. With no data this month but older readings, say "No readings in December yet · Your last reading was 28 Oct".
  - Latest 3 readings use `HkListRow(monoTitle = true)`. No sync badge: everything is local until sync exists.
  - The history icon and "See all" open `history/{utility}` for the same utility.
- **Reading history (`history/`, route `history/{ELECTRICITY|WATER}`):**
  - Own `ReadingHistoryViewModel` on `IEntryRepository` (not the old `EntryViewModel` filters). Gas isn't offered: cylinders have their own tracker.
  - Times follow the prototype: "Today 16:40", "Yesterday 19:05", "Wed 28 Oct", plus the year when it isn't this year; the time only when the app recorded one.
  - Deleting a reading is irreversible in the design (it removes it for the household), so it uses `HkConfirmDialog` "Delete this reading?" / "Delete reading", locked while deleting. This is the one place the design picks a dialog over UNDO.
  - Export (app bar) shares this utility's readings through the existing `UtilityExportManager` CSV; the export sheet is 4.7.
  - One card in a scrolling column, not a `LazyColumn`, so the card border stays whole. Fine for hundreds of readings; revisit with paging if it gets slow.
  - No sync badges (no sync yet) and no ad strip (no ads yet).
- `HkTokensTest` checks exact values, WCAG contrast (4.5:1 text, 3:1 utility graphics) and the Material mapping. Keep it passing when changing tokens.

## Gas cylinder model (keep in sync with `gas/model/GasCylinder.kt`)

- **Sizes** 4 / 9 / 14 / 48 kg, with default durations of 20 / 50 / 85 / 240 days (`CylinderSizeInfoList`). There is **no 19 kg size**.
- **Drawing heights**: 190 / 225 / 265 / 305 dp (`PropaneGasCylinderComposable`).
- **Colours** (`DefaultGasCylinderColors`): Propane Red `#D32F2F`, Industrial Blue `#1976D2`, Charcoal Slate `#37474F`, Camping Green `#2E7D32`, Safety Orange `#F57C00`, Steel Silver `#78909C`, Caution Yellow `#FBC02D`, Deep Teal `#00796B`, Plum Purple `#6A1B9A`.
- **Projection (in code: `gas/model/GasProjection.kt`, #27):**
  - A used-up cylinder ends on its **finished date** (`GasCylinder.finishedDate`, #35), or else the next cylinder's usage start (`GasProjection.endOf`). Data saved before #35 has no finished date and uses the fallback; never invent one.
  - Finished-date rules (`withStatus`, `withUsageStart`, `withFinishedDate`, from the prototype's `cylStatus`): Used up dates it today unless it has a date, Active clears it, it stays between the usage start and today, and a swap (`logNewExchange`) ends the old cylinder on the new one's start. Stored as an optional ISO string in the SharedPreferences JSON (`GasCylinderDto.finishedDate`); old JSON without it loads as null, so no migration.
  - Rate: kg/day = the average of `size ÷ days lasted` (start → end above) over finished cylinders.
  - Level = (size − rate × days in use) ÷ size.
  - Days left = kg left ÷ rate.
  - Fallback with no history: size ÷ the default duration.
  - Days-left colour: under 5 days Danger, under 10 Electricity amber, otherwise Success.

- **Tracker hero (`GasHeroPanels`, `CylinderHeroVisualCard`, #34):**
  - Carousel pages come from **saved history only** (`carouselOrder`: active first, then newest start). The repository's `activeCylinder` is a default when nothing is saved, so it is never a page. The pager opens on the focused (active) cylinder via `initialPage`, and focus follows `settledPage`, not `currentPage` (mid-swipe pages used to reset the draft).
  - The focused page draws the form's draft, so size/colour/status edits preview live.
  - The unsaved new cylinder is kept in `GasCylinderViewModel.newCylinderDraft` while the user looks at saved cylinders, so its size and colour survive swiping away and back (the user asked for this). It's cleared once saved.
  - A used-up cylinder's "Lasted" = until its finished date or the next cylinder's start. With neither it shows "—", never a made-up end.
  - New-cylinder caption says "at your X kg/day" only with a learned rate; otherwise "at a typical X kg/day".
  - The new-cylinder page keeps the chosen colour (the prototype greys it), because the caption asks the user to pick a colour and the drawing is the preview.
  - 14-day bars reuse `HkBarChart` (`height`, `gap`, per-bar `HkBar.color` for today in the cylinder colour; empty days are short gas-red bars).
  - `gasDaysLeftColor` lives in `gas/ui/MiniGasCylinder.kt`, shared by Home and the tracker.
- **Tracker screen files (#36):** `GasCylinderTrackerScreen.kt` (scaffold, snackbars, date pickers), `GasTrackerHero.kt`, `GasTrackerDetails.kt` (details card, size options, swatches, service dates, `CylinderDatePickerDialog`), `GasTrackerHistory.kt`. History lists saved cylinders in carousel order; the empty state (`#eGas`) is an info banner plus "No cylinders logged yet".
  - **Order gas is left out** next to Swap cylinder until supplier data exists (6.14), the same call as Buy electricity.
  - **No invented defaults:** a new cylinder starts with an empty supplier and notes (it used to say "Gas Depot" / "Standard 9kg propane cylinder…"). Saved cylinders keep what they have.
  - Date pickers limit choices: bought ≤ today, started between bought and today, finished between started and today.
  - `HkCard` now clips to its rounded shape, so pressed or selected rows in flush cards stay inside the corners.
  - First save fix: saving a brand-new cylinder while no active cylinder is saved now saves it as the active one instead of `logNewExchange`, which archived the default as a fake finished cylinder (skewing kg/day).

## Repo and Git conventions

- **GitFlow** (use the `/gitflow` skill): branch from `develop` as `feature/` or `chore/`; open a PR into `develop`. Never commit straight to `main` or `develop`.
- **`origin`** is the fork `ratjatjimalatji/HouseKeeper---Android-Utility-App`. **`upstream`** is `YanneckReiss/JetpackComposeMLKitTutorial`.
- **`gh` defaults to the upstream repo.** Always pass `--repo ratjatjimalatji/HouseKeeper---Android-Utility-App`, or the PR or issue goes to the wrong project.
- **Issues are turned off on the fork.** Branches have no issue number (`chore/design-docs-progress-tracking`), and the PR description carries the problem statement and acceptance criteria. If issues get turned on, go back to `type/<issue>-<slug>`.
- **Conventional Commits** with a body explaining what and why.
- **Merge PRs with a merge commit** (not squash) when a branch carries several features, so each commit stays traceable.
- **Every feature PR updates `progress.md`.**

## App facts

- Kotlin, Jetpack Compose, Material 3, MVVM with `StateFlow`, Hilt, Room, CameraX, ML Kit. `minSdk 28`, `targetSdk 34`.
- **Package** `de.yanneckreiss.mlkittutorial`, **applicationId** `de.yanneckreiss.cameraxtutorial`. Both must be renamed before the first Play Store upload (progress 9.5).
- The app is still branded "House Check". The final name is an open decision (spec §9 Q8).
- **Unreachable code:** `EnterToDoDetails` in `view/EnterElectricityReading.kt` is never called (progress 2.7). The old `EntriesHistoryScreen` ledger and its components were deleted in #31.
- **No sample data, in any build** (#28). Screens show the household's own readings or their empty state. `ReportsViewModel` used to insert ~42 fake readings (ids 1000–1041, Aug–Oct 2026) into an empty database; installs that opened Reports before #28 still have them (progress 8.13). The emulator's Home data is that seed, not real readings. `IEntryRepository.seedSampleData()` / `EntryViewModel.seedDemoData()` are leftover no-ops.
- **Room schema changes need a hand-written `Migration`** (#32). The database is version 2 (`top_ups` added by `MIGRATION_1_2`). There is no `fallbackToDestructiveMigration` any more, because it would wipe every reading. Open the database only through `AppDatabase.build(context)` (Hilt and the anomaly worker both do), bump the version, add the migration there, and copy the `CREATE TABLE` SQL Room expects exactly.
- **Top-ups** (`topup/data/TopUp.kt`, table `top_ups`: date, timestamp, `units_kwh`, nullable `amount_rand`) are electricity only. They are separate from readings, so a prepaid meter's jump up isn't counted as use. `RunOutCalculator.outlook(readings, today, topUps)` steps from the last reading through each later top-up to today at the recent rate, never below 0, so a top-up after running out starts from 0. A top-up on the last reading's day counts if logged after that reading, or if the reading has no time.
- Backend features (accounts, households, sync, push, AI suggestions, supplier orders) are blocked on spec §9 Q1–Q5. Build the UI against fake repositories behind interfaces so it can be wired up later.

## Decision log

| Date | Decision |
| --- | --- |
| 2026-12-04 | Tariffs built (#42). Home's month cost compares with last month only when every priced utility has a fair comparison (a partly covered gas month gave +2900%). |
| 2026-12-04 | Design change (user's call): the prototype had costs but nowhere to set a tariff. Added a **Tariffs** sheet to `design/prototype.html`: opened from Reports' Month-end cost cell ("Set a tariff") and Settings › Tariffs, with an Electricity / Water / Gas switch. Electricity defaults to R ÷ kWh from the latest top-up with an amount, unless the person types their own rate; water is R per kL; gas is the price of a refill per cylinder size. Flat rates only (no block tariffs yet). Saved on the phone until household settings exist (spec §5). |
| 2026-12-03 | Settings shows only rows that work today; profile, units, theme, ads and delete account come with their features. |
| 2026-12-03 | Notifications built locally (7.1–7.3): a pure alerts engine with stable ids, a SharedPreferences log and settings instead of a Room table, so the server can take over without a migration to undo. Notification permission is asked for from the settings banner. /advisor isn't available in this environment; the choice is reversible and recorded here. |
| 2026-12-03 | Reports rebuilt from `#reports` (4.1–4.4, 4.6, 4.7 partly). Gas reports estimated from cylinder swaps. Custom period has no cost or weather adjustment, and export has no Copy link, household name or gas, until tariffs, the backend and households exist. |
| 2026-11-26 | Chose Amber Daylight (layout B + C's tiles) out of three explorations and three light themes. |
| 2026-11-26 | Daily usage uses bar charts. Report utility picker reuses the Home tiles. Activity goes in a card. |
| 2026-11-26 | Gas tracker keeps the existing behaviour (carousel, row pickers, dynamic sizing) and adds a projected level, history-based kg/day, and real-colour mini cylinders. |
| 2026-11-26 | Merged `docs/issue-7-readme-showcase-screenshots` into `develop` (PR #10) as the baseline before the redesign. |
| 2026-12-02 | Rebuilt reading history from the prototype instead of restyling the old ledger, and deleted the ledger with its 8 components (analytics cards, velocity card, filter bar, table, weather sheet, add-reading dialog, anomaly banner, line chart): they were only used there and showed invented numbers. Clear-all and the manual anomaly scan went with it (not in the design). |
| 2026-12-02 | Usage screens built. Home's per-day number switched to the same week-based rate as Usage, so the two screens agree. Didn't link the history screen: wiring it showed invented numbers, which is worse than no link. |
| 2026-12-02 | Run-out hero built for prepaid meters only, from real readings, with the estimate aged by the days since the last reading. "Buy electricity" is left out until a vendor setting exists, rather than a button that only shows a message. |
| 2026-12-02 | Removed sample-data seeding (8.12) instead of limiting it to debug builds (9.7): it hid the first-run state and mixed made-up readings into real history. Existing seeded rows are left alone; deleting them needs the user's call (8.13). |
| 2026-12-02 | Home rebuilt in slices: this PR has tiles, rows, activity and first run; the electricity run-out hero (1.2) is next. Until the hero exists, electricity gets a row like water. Activity is the user's own readings only ("You") until households exist. |
| 2026-12-01 | Stat grid built from real readings. Confidence thresholds (3/6/10 readings this month) chosen to match the prototype's examples (14 → high, 6 → medium, 2 → low/none); cost waits for a tariff instead of using a default price. |
| 2026-12-01 | Bar chart built from real readings only. The old line graph's in-between days were invented (a `variationFactor` zigzag), which the design forbids, so the chart doesn't reuse `TrendsProjectionEngine.generateReportGraphPoints`; the engine still feeds the stat cards until 0.15/8.2. |
| 2026-12-01 | Bottom nav built. The user chose a **placeholder Household tab** ("Households are coming", no fake data) over dropping or disabling it, so the bar matches the design now; the real screen replaces it in 5.x. Home's settings gear was removed because Settings is a tab. |
| 2026-12-01 | Icon buttons and Scan FAB built. Icon buttons are grey (`text2`) per the design, so the amber/red tinted M3 icons in app bars and cylinder rows went neutral. The FAB waits for the nav bar. |
| 2026-12-01 | Empty states built. Reports for a month with no readings still shows projections and a trend line; that breaks "never a made-up number" and is tracked on 8.2, not fixed here. |
| 2026-12-01 | Sheets and dialogs built. Dialogs are only for irreversible actions; the history screen's "Clear all records" deleted everything with no confirmation and now asks first. |
| 2026-12-01 | Feedback components built. Snackbars are timed by `HkSnackbarHost` (4 s / 6 s per the design) instead of M3's durations; the alert-card label uses `warning` for contrast. |
| 2026-12-01 | Loading components built. Skeletons, spinners and bars stop animating when animations are off. The Settings download bar keeps a % caption because the amber bar is below 3:1 on its track. |
| 2026-11-30 | Cards built. Home keeps its list-style cards (now `HkCard`) until the tile-based Home (1.1). Reports tiles wait for per-utility month-end values (4.1). |
| 2026-11-30 | Badges built. Water and gas avatar initials failed AA (4.21, 4.08), so new ink tokens were added to the design first. A stable trend now shows a neutral badge instead of green. Long change labels are split into badge + caption. |
| 2026-11-30 | Selection controls built. The Reports "NOW" month tag (not in the prototype) is kept as a small outlined mono label inside the chip. |
| 2026-11-30 | `HkTextField`/`HkReadingField` built. Warning borders use electricity amber, but warning text uses the darker `warning` token, because `elec` is only 3.99:1 on white. |
| 2026-11-30 | `HkButton` built. Pressed colours for tonal (`#FFE3A6`) and danger (`#8C1D18`) were hard-coded in `hk.css` and are now tokens, added to the design first. Closing a sheet uses Secondary, not Primary. |
| 2026-11-30 | Design tokens in Compose: light only, no dynamic colour, Material `primary` = amber text and `primaryContainer` = amber fill, Roboto Mono bundled as static files. Success darkened to `#1C7943` in `hk.css` first, for AA. |
| 2026-11-30 | Removed natural gas as a utility. Gas means LPG cylinders only. Legacy gas descriptions map to Propane, and sample data seeds Water instead (PR: feature/remove-natural-gas-utility). |
| 2026-11-29 | `design/prototype.html` (+ design system) is the source of truth for UI and behaviour. The spec guides scope and rules. `/advisor` is consulted for architecture, prototype/spec conflicts and high-risk steps. `/gitflow` is used for every change. |
| 2026-12-02 | Top-ups get their own `top_ups` table (user's choice over storing them as readings), with the first real Room migration (v1→v2) and no destructive fallback. Run-out adds top-ups since the last reading. Verified on the emulator: 40 readings survive the upgrade. |
| 2026-12-02 | Gas tracker hero built from the prototype (6.1–6.5). The carousel lists saved cylinders only, opens on the active one, and the new-cylinder page keeps the chosen colour instead of the prototype's grey so colour picks preview. |
| 2026-12-03 | User asked for a completed date on cylinders. Added a "Finished" date to the prototype's Service dates first (it already had `end` in its data), then built it. kg/day prefers it over "next cylinder's start", which can include days with no cylinder in use. |
| 2026-12-03 | Gas tracker details and history rebuilt from the prototype (6.8–6.13, 8.7). Swap cylinder is built; Order gas waits for supplier data. Dropped the made-up supplier/notes defaults on new cylinders. |
