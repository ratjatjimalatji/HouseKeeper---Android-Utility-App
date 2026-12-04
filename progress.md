# HouseKeeper: Progress

Tracks every feature in the approved prototype (`design/prototype.html`) against the Android app.

**Before starting any feature:**
1. Read [`memory.md`](memory.md) for the decisions and conventions.
2. Find the feature here. Open its prototype screen (`design/prototype.html#<key>`) and the matching section of [`design/design-system.html`](design/design-system.html).
3. Branch with GitFlow from `develop`.
4. Update this file **in the same PR**: tick what's done and add the PR number.

**Status legend**

| Mark | Meaning |
| --- | --- |
| ✅ | Done: built in Compose, matches the design, merged to `develop` |
| 🟡 | Partly there: logic exists in the app, but not the new design or behaviour |
| ⬜ | Not started |
| ⛔ | Blocked: needs backend or a decision (see spec §9) |

Prototype keys open a screen directly, for example `design/prototype.html#gas`.

---

## 0. Foundations (do these first)

| # | Item | Design ref | Compose target | Status | PR |
| --- | --- | --- | --- | --- | --- |
| 0.1 | Amber Daylight colour tokens as `HkColors` (all hex values in `hk.css`), mapped onto Material 3; light only, dynamic colour off | DS › Colour | `ui/theme/Color.kt`, `Theme.kt` (`HouseKeeperTheme`, `HkTheme`) | ✅ | #13 |
| 0.2 | Type scale `HkType`: Roboto + Roboto Mono (readings, money, labels), mapped onto Material typography | DS › Typography | `ui/theme/Type.kt`, `res/font/roboto_mono_*.ttf` | ✅ | #13 |
| 0.3 | Shape, spacing, elevation and motion tokens (`HkRadius`, `HkShapes`, `HkSpacing`, `HkElevation`, `HkMotion`) | DS › Spacing | `ui/theme/Dimens.kt` | ✅ | #13 |
| 0.4 | `HkButton` (primary, secondary, tonal, ghost, danger; default, pressed, focused, disabled, loading; S/M/L). All 8 filled M3 `Button`s replaced. Remaining `TextButton`/`OutlinedButton`/`FilledTonalButton` already match ghost/tonal and move over as their screens are rebuilt. | DS › Buttons | `ui/components/HkButton.kt` | ✅ | #14 |
| 0.5 | Inputs: `HkTextField` + `HkReadingField` (label above, unit, leading icon, help/success/warning/error message, disabled, loading). Replaced the `OutlinedTextField`s in manual entry, the add-reading dialog and gas service details. The Settings model dropdown (→ radios, 7.4) and the dark scanner panel (→ 2.x) are left for their rows. | DS › Inputs | `ui/components/HkTextField.kt` | ✅ | #15 |
| 0.6 | `HkChip`, `HkSegmentedControl`, `HkSwitch`, `HkRadio`, plus `HkSwitchRow`/`HkRadioRow` setting rows. Replaced the gas status chips, Reports month chips, add-reading type chips and history filter bar (chips + segmented). The Reports utility toggle stays until 4.1 (tiles). | DS › Chips, Switches | `ui/components/HkSelectionControls.kt` | ✅ | #16 |
| 0.7 | `HkBadge` (+ `HkConfidenceBadge`, `HkSyncBadge`, `HkSeverityBadge`, `HkChangeBadge`), `HkTag` (roles, Finished, Sponsored), `HkAvatar` (initials, stable tone per member). Replaced the hand-built badges in the gas tracker, Reports and Settings. | DS › Badges | `ui/components/HkBadges.kt` | ✅ | #17 |
| 0.8 | `HkCard` (flush/pressable), `HkListRow` + `HkListValue` + `HkChevron`, `HkIconBadge` (utility/status tones), `HkUtilityTile` (Home: last logged, due, not tracked, disabled; Reports: `selected` + mono value). Home's `MeterNavigationCard` is rebuilt on `HkCard`. The tiles are adopted by 1.1 and 4.1. | DS › Cards, Tiles | `ui/components/HkCards.kt` | ✅ | #18 |
| 0.9 | `HkProgressBar` (determinate / indeterminate), `HkSpinner` (S16, L28; now inside `HkButton` and `HkTextField`), `Modifier.hkSkeleton()` + `HkSkeleton`, `HkSkeletonText`, `HkSkeletonListRow`, `HkSkeletonTile`. Settings model download uses `HkProgressBar` with a "Downloading… 62%" caption. Chart and hero skeletons come with 0.14 / 3.x. | DS › Loading & skeletons | `ui/components/HkLoading.kt` | ✅ | #19 |
| 0.10 | `HkSnackbarHost` + `showHkSnackbar` (icon, tone, 6 s with an action / 4 s without), `HkBanner` (offline, info, warning, danger, success; optional Retry link), `HkAlertCard` (dashed amber, label/meta/title/actions). Scanner, gas tracker and history snackbars moved over with the prototype's copy. `AnomalyAlertBanner` not restyled yet: anomalies become notifications (7.1), and its only screen is unreachable (2.10). | DS › Snackbars, banners, alerts | `ui/components/HkFeedback.kt` | ✅ | #20 |
| 0.11 | `HkBottomSheet` (bg surface, 24 dp corners, grab handle, scrim token, optional title/subtitle) and `HkConfirmDialog` (Ghost Cancel + Danger action named after what it does; loading locks the dialog). History's "Clear all records" now asks first; `WeatherScoreBottomSheet` uses `HkBottomSheet`. Both live on the unreachable history screen (2.10), so they're checked by build/tests only. `AddUtilityReadingDialog` is a form, so it should become a sheet with 2.10. | DS › Sheets & dialogs | `ui/components/HkOverlays.kt` | ✅ | #21 |
| 0.12 | `HkEmpty(icon, title, message, art Neutral/Amber, action)` (72 dp art, 16 sp title, 13 sp message ≤ 260 dp, one optional button). Adopted: Reports month with no readings ("Log a reading" opens that utility's scanner / gas tracker), gas history, history (first run + no filter matches). | DS › Empty states | `ui/components/HkEmpty.kt` | ✅ | #22 |
| 0.13 | `HkNavBar` (Home, Reports, Scan, Household, Settings; active tab Amber Text + filled icon) shown only on tab routes, with standard tab navigation (save/restore state). Scan opens the electricity scanner. Reports and Settings are tabs now (no back arrow); Home's gear is gone. Household is a placeholder (`HouseholdScreen`, `HkEmpty`) until 5.x. `HkAppBar` (plain title, optional back, actions) built and used on Household. The household switcher stays ⛔ (1.6). | DS › App bar & nav bar | `ui/components/HkNavigation.kt`, `AppNavHost.kt` | ✅ | #24 |
| 0.14 | `HkBarChart` / `HkBarChartCard` (normal, anomaly, hatched projected, selected, dashed average; loading skeleton; not-enough-data state). Reports uses it via `DailyUsageChart`, fed by `DailyUsageCalculator` (real readings only, no invented days). `ReportsLineGraph.kt` deleted. | DS › Charts & stats | `ui/components/HkBarChart.kt`, `reports/domain/util/DailyUsageCalculator.kt` | ✅ | #25 |
| 0.15 | `HkStatGrid` / `HkStat` / `HkDelta` (2-col hairline grid, mono number + unit, delta / note / confidence footer, faint "—", skeleton). Reports' 4 cells come from `ReportStatsCalculator` (real readings via `DailyUsage`; confidence 3–5 low, 6–9 medium, 10+ high; nothing under 3 readings). Cost says "Set a tariff" (no tariff yet). `ReportsProjectionCards` and the engine's fixed-number projections deleted. | DS › Charts & stats | `ui/components/HkStats.kt`, `reports/domain/util/ReportStatsCalculator.kt` | ✅ | #26 |
| 0.16 | Utility types match the design: Electricity, Water, Gas = LPG only (natural gas removed; legacy entries map to Propane) | Prototype tiles | `UtilityType.kt` + all `when` branches | ✅ | #12 |
| 0.17 | Dark theme: design it in the prototype first, then add a dark `HkColors` | — | `ui/theme/` | ⬜ (design first) | |
| 0.18 | `HkIconButton` (40 dp in a 48 dp target; default, red-dot badge, pressed, disabled, bare) and `HkScanFab` (60 dp amber, 6 dp `--bg` ring, pressed, disabled for viewers). Shared `hkFocusRing` now also used by `HkButton`. Home gear, every back arrow, gas top-bar actions, pager arrows and cylinder row actions converted. The Scan FAB is placed by the nav bar (0.13). | DS › Icon buttons & Scan | `ui/components/HkIconButtons.kt` | ✅ | #23 |

## 1. Home (`#home`)

| # | Feature | Spec | Compose target | Status | PR |
| --- | --- | --- | --- | --- | --- |
| 1.1 | Utility tiles (Electricity, Water, Gas) → scanner / gas tracker, with "last logged" ("Just now", "3 h ago", "Yesterday", "28 Oct"; gas "Swapped 30 Nov" / dashed "No cylinder") | 4.3 | `home/HomeScreen.kt` | ✅ | #27 |
| 1.2 | Electricity run-out hero: days left (red < 3, amber, green ≥ 7), kWh and rate, "lasts until about" date, 20-segment gauge, Log top-up; "Needs N more readings" under 3 readings; skeleton. Prepaid only (meter counts down), from real readings (`RunOutCalculator`); a meter that counts up keeps the electricity row. Log top-up opens the top-up form (2.9). **Buy electricity** waits for a preferred vendor (7.6). | 4.4, 4.6 | `home/RunOutCard.kt`, `reports/domain/util/RunOutCalculator.kt` | ✅ | #29 |
| 1.3 | Gas row: mini cylinder in its real colour/size filled to the projected level, colour name, % left, level bar, days left (urgency colour), order-by date | 4.8 | `home/HomeScreen.kt`, `gas/ui/MiniGasCylinder.kt` | ✅ | #27 |
| 1.4 | Water and electricity rows (last reading, when, recent units/day) ✅ #27. Month cost row ✅ #42: "December · Month-end est. R1 080", rand so far, "+4% vs Nov" only when last month was fully measured; shown once any utility has a tariff and enough data; opens Reports. | 4.4, 4.5 | `home/HomeScreen.kt`, `tariff/MonthCost.kt` | ✅ | #27, #42 |
| 1.5 | Recent activity **card** (last 3 readings, "You logged 3 732.8 kWh", when) ✅ #27. Other members, cylinder/top-up events and the full feed wait for households (5.x). | 4.2 | `home/HomeScreen.kt` | 🟡 | #27 |
| 1.6 | Household switcher in the app bar (sheet) | 4.2 | new | ⛔ backend | |
| 1.7 | Offline / syncing banner | 4.3, §6 | new | ⛔ backend | |

## 2. Log (`#scanE`, `#scanW`, `#manual`, `#topup`, `#history`)

| # | Feature | Spec | Compose target | Status | PR |
| --- | --- | --- | --- | --- | --- |
| 2.1 | Camera scan, electricity + water | 4.3 | `ui/camera/CameraScreen.kt` | 🟡 restyle | |
| 2.2 | Top bar shows the OCR model in use (tap to cycle) + torch | 4.3, 4.9 | `CameraScreen.kt`, `ocr/OcrModelManager.kt` | 🟡 | |
| 2.3 | Utility switch (Electricity / Water) on the scanner | 4.3 | `CameraScreen.kt` | 🟡 | |
| 2.4 | Digit-by-digit result; unsure digit highlighted; **tap a digit to fix it** | 4.3 | new `ReadingDigits` | ⬜ | |
| 2.5 | Sense check on the scanner ("+11.2 kWh · normal" / lower than last) | 4.3 | `MeterReadingParser.kt` + new | ⬜ | |
| 2.6 | Scanner states: scanning, reading found, nothing found (torch, type) | 4.3 | `CameraScreen.kt` | ⬜ | |
| 2.7 | "Type the reading" prefilled from the scan; live sense checks (lower, far above normal, invalid) via `HkReadingField` status/message | 4.3 | Scanner manual panel in `CameraScreen.kt`. ⚠️ `view/EnterElectricityReading.kt` (`EnterToDoDetails`) is never called: reuse or delete it here. | 🟡 | |
| 2.8 | Save → snackbar with UNDO | 4.3 | existing | ✅ (PR #3, restyle with 0.10) | |
| 2.9 | Log a top-up: amount paid (optional, R), units received (kWh), live preview (NOW / AFTER THIS TOP-UP with ~days and R per kWh), Save with UNDO snackbar. Stored in a new `top_ups` table (Room v2, `MIGRATION_1_2`); top-ups since the last reading add to the run-out balance on Home, Usage and the form; shown in Home activity. Opened from both heroes' Log top-up. | 4.3 | `topup/` | ✅ | #32 |
| 2.10 | Reading history (`history/{utility}`): Electricity / Water switch, every reading newest first ("Today 16:40", "Wed 28 Oct"), delete behind "Delete this reading?" (Danger "Delete reading", locks while deleting), CSV export from the app bar, empty + loading states. Opened from Usage's history icon and "See all". Old ledger screen and its 8 components deleted (they showed invented projections). Sync badges wait for sync (8.11); the prototype's ad strip isn't built (no ads yet). | 4.3 | `history/ReadingHistoryScreen.kt` | ✅ | #31 |
| 2.11 | Optional meter photo ("Keep a photo") | 4.3 | new | ⛔ S3 | |

## 3. Usage (`#usageE`, `#usageW`)

| # | Feature | Spec | Compose target | Status | PR |
| --- | --- | --- | --- | --- | --- |
| 3.1 | Electricity detail: run-out hero (prepaid) or per-day stats (meter counts up) + this month's daily bars with the biggest spike explained + latest 3 readings. Opened from Home's electricity row and the hero's Details. | 4.4 | `usage/UsageScreen.kt` (`usage/{utility}`) | ✅ | #30 |
| 3.2 | Water detail: per day (newest week, "Last 8 days" / "13 days to 28 Oct") and month-end use vs last month, instead of run-out | 4.4 | `usage/UsageScreen.kt` | ✅ | #30 |
| 3.3 | Tap a bar to inspect a day ("SUN 18 · 15.4", tap again to clear) on Reports and Usage | 4.4 | 0.14 | ✅ | #25, #30 |
| 3.4 | Daily usage spread between readings (count up or down) | 4.4 | `TrendsProjectionEngine.kt` | ✅ | |

## 4. Reports (`#reports`, `#period`, `#export`)

| # | Feature | Spec | Compose target | Status | PR |
| --- | --- | --- | --- | --- | --- |
| 4.1 | **Home utility tiles** as the utility picker: month-end (current month) or month use per utility, "—" without enough data, selected amber border, Tab role; skeleton tiles while loading | 4.5 | `ReportsScreen.kt` (`UtilityTiles`), `buildReportsState` | ✅ | #37 |
| 4.2 | Month chips ("Dec 2026", past 6 months) + Custom chip (opens the period sheet) | 4.5 | `ReportsScreen.kt` (`MonthChips`) | ✅ | #37 |
| 4.3 | Stat grid: next 7 days **with confidence**, month-end use, month-end cost, based on N readings. Gas: from cylinder swaps ("Based on N swaps", "At 0.30 kg/day"). | 4.4 | `ReportStatGrid.kt`, `GasReportCalculator.kt` | ✅ | #26, #37 |
| 4.4 | Daily usage as a **bar chart** with an explanation under it (unusual days / "Estimated from cylinder swaps" for gas, bars spread evenly between swaps) | 4.4 | `DailyUsageChart.kt` (`HkBarChartCard` footnote) | ✅ | #25, #37 |
| 4.5 | Tariffs sheet (Electricity / Water / Gas, flat rates): electricity from the last top-up's R ÷ kWh unless typed, water R/kL, gas refill price per 4/9/14/48 kg. Opened from Month-end cost ("Set a tariff") and Settings › Tariffs ("N of 3 set · costs in rand"); saved on the phone. Month-end cost "R1 080 · R642 so far" (past months "Month cost · At R2.89 / kWh"), Based on shows the rate. Block tariffs and household-shared tariffs come later. | `tariffSheet` | `tariff/` (`TariffStore`, `TariffMath`, `TariffSheet`), `ReportStatGrid.kt` | ✅ | #42 |
| 4.6 | Custom period sheet: Next 7 / Next 14 / Until month-end + Pick dates → expected use, confidence and what it's based on; expected cost "at R2.89 / kWh" once a tariff is set (#42). No weather adjustment yet. | 4.4 | `ReportsSheets.kt` (`CustomPeriodSheet`), `PeriodEstimator.kt` | ✅ | #37, #42 |
| 4.7 | Export sheet: PDF report (period, totals, daily chart, reading list) or CSV readings, via the share sheet ✅ #37. Copy link ⛔ backend (S3 links); household name and "logged by" wait for households; gas export waits for cylinder history in the file. | 4.5 | `ReportsSheets.kt` (`ExportSheet`), `export/ReportExporter.kt` | 🟡 | #37 |
| 4.8 | AI suggestion card with Helpful / Not relevant / Already doing this | 4.7 | new | ⛔ backend | |
| 4.9 | Weather context on anomalies | 4.4 | `WeatherCorrelationEngine.kt` | 🟡 | |
| 4.10 | Anomaly detection | 4.4 | `AnomalyDetector.kt` | ✅ | |

## 5. Share / Household (`#household`, `#share`, `#join`, `#activity`)

| # | Feature | Spec | Compose target | Status | PR |
| --- | --- | --- | --- | --- | --- |
| 5.1 | Join code card with QR, Share, New code (confirm dialog) | 4.2 | new `HouseholdScreen` | ⛔ backend | |
| 5.2 | Share sheet (WhatsApp, SMS, Copy, More) | 4.2 | new | ⛔ backend | |
| 5.3 | Join request card: approve / decline with UNDO | 4.2 | new | ⛔ backend | |
| 5.4 | Members list with role tags; member sheet to change role or remove | 4.2 | new | ⛔ backend | |
| 5.5 | Join with a code: validation, checking, waiting for approval | 4.2 | new | ⛔ backend | |
| 5.6 | Activity feed screen (grouped by day) | 4.2 | new | ⛔ backend | |

## 6. Gas (`#gas`, `#order`)

Rework of the existing `GasCylinderTrackerScreen`. Keep its behaviour and change the presentation.

| # | Feature | Spec | Compose target | Status | PR |
| --- | --- | --- | --- | --- | --- |
| 6.1 | Carousel: page 1 = dashed new cylinder; opens on the **active** cylinder (active first, then newest); status badge, arrows + "2/3", dots | 4.8 | `GasCylinderTrackerScreen.kt` (`CylinderHeroVisualCard`) | ✅ | #34 |
| 6.2 | Cylinder drawing in its own colour, **height by size** (4/9/14/48 → 190/225/265/305); new-cylinder decal and dashed outline in amber with the size | 4.8 | `PropaneGasCylinderComposable.kt` | ✅ | #34 |
| 6.3 | **Projected gas level** on the drawing (faded empty part + dashed line) | 4.8 | `PropaneGasCylinderComposable.kt` `level` | ✅ | #34 |
| 6.4 | Side panel: days left (urgency colour), % and kg left, empty date, past cylinders; new = "Starts full" + runs-out date; used up = "Lasted" + kg/day | 4.8 | `GasCylinderTrackerScreen.kt`, `GasHeroPanels` | ✅ | #34 |
| 6.5 | 14-day "gas left" projection bars (today in cylinder colour) | 4.8 | `GasLeftChart` on `HkBarChart` | ✅ | #34 |
| 6.6 | Projection from **past cylinders' kg/day** (average of size ÷ days lasted; a finished cylinder lasts until the next one's start; default from `CylinderSizeInfoList`) | 4.8 | `gas/model/GasProjection.kt` | ✅ (used on Home; tracker panel is 6.4) | #27 |
| 6.7 | Details card: Status segmented (Active / Used up) | 4.8 | `DynamicColorPaletteSection` | ✅ | #16 |
| 6.8 | Size options with mini cylinders at real proportions in the chosen colour (grey when not selected), prototype copy ("BBQ & patio") | 4.8 | `GasTrackerDetails.kt` (`SizeOption`) | ✅ | #36 |
| 6.9 | Colour swatch row (9 colours, white check + Text-coloured ring, colour name, 44 dp targets with TalkBack names) + tap cylinder to cycle | 4.8 | `GasTrackerDetails.kt` (`ColorSwatch`) | ✅ | #36 |
| 6.10 | Collapsible service dates & details (bought, started using, finished for used-up, in service / stored first, supplier, notes) | 4.8 | `GasTrackerDetails.kt` (`ServiceDatesSection`) | ✅ | #36 |
| 6.11 | Save / Update (large primary, names the size) + UNDO snackbar. No loading state: the save is local and instant. | 4.8 | `GasCylinderTrackerScreen.kt` | ✅ | #36 |
| 6.12 | History rows: **mini cylinder in its real colour and size** (active filled to its level), colour · supplier, dates · days, Active % / Finished, kg/day (est. for active), delete with UNDO; focused row tinted | 4.8 | `GasTrackerHistory.kt` | ✅ | #36 |
| 6.13 | Swap cylinder (under the hero for the active one) → new page; saving makes the old one finished on the new start | 4.8 | `GasCylinderTrackerScreen.kt`, `GasCylinderViewModel.kt` | ✅ | #36 |
| 6.14 | Order gas: size chips 4/9/14/48, supplier list (sponsored label), prices | 4.8 | new `OrderGasScreen` | ⛔ supplier data | |
| 6.16 | **Finished date** on used-up cylinders (Service dates; between start and today; Used up dates it today, Active clears it; a swap ends the old one on the new start). kg/day and "Lasted" use it, falling back to the next cylinder's start. Prototype updated first. | 4.8 | `GasCylinder.finishedDate`, `GasProjection.endOf` | ✅ | #35 |
| 6.15 | Supplier sheet → send on WhatsApp → "Order sent" card → Mark delivered = new active cylinder | 4.8 | new | ⛔ supplier data | |

## 7. Notifications & Settings (`#notifications`, `#notifsettings`, `#settings`)

| # | Feature | Spec | Compose target | Status | PR |
| --- | --- | --- | --- | --- | --- |
| 7.1 | Notification centre: Today / This week / Earlier, each alert opens its screen (usage, gas tracker, Reports); Home bell with an unread dot; tapping a system notification opens the same screen | 4.6 | `notifications/ui/NotificationsScreens.kt`, `AlertsEngine` | ✅ | #38 |
| 7.2 | Notification settings: five switches (apply at once), quiet hours with a two-step time picker, "Allow" banner when Android permission is off; Settings row "4 of 5 on · quiet 22:00–06:30". Thresholds are fixed (3 / 5 / 4 days) for now. | 4.6 | `NotificationSettingsScreen`, `AlertStore` | ✅ | #38 |
| 7.3 | Reminder and alert worker (local, every 12 h + after a save): buy electricity, gas low, log nudge, unusual usage, monthly summary; respects switches and quiet hours, never repeats an alert | 4.6 | `worker/UtilityAnomalyWorker.kt` → `AlertsService` | ✅ #38 (moves server-side later) | |
| 7.4 | Settings: App (Notifications), Scanner model radios (ML Kit / 7-segment / Slashed-zero; tap to download then use, progress caption + bar, remove a download), Privacy › Download my data (CSV share). Download stuck at "0%" fixed: the manager mutated the map it had put in the StateFlow, so no update after the first was emitted. Profile card, Units, Theme, Ad preferences and Delete account are not shown until accounts (5.x), a dark theme and ads exist. | 4.9 | `settings/ui/SettingsScreen.kt`, `ocr/OcrModelManager.kt` | ✅ | #19, #39 |
| 7.5 | OCR model download + selection | 4.9 | `ocr/OcrModelManager.kt` | ✅ (PR #4) | |
| 7.6 | Preferred prepaid vendor (bank app, retailer or site) for the critical hero's **Buy electricity** button and the buy reminder | spec › Buy electricity shortcut | new setting | ⬜ | |

## 8. Empty, loading and offline states

Each screen above is only done when these states are built too.

| # | State | Prototype key | Status |
| --- | --- | --- | --- |
| 8.1 | New household · Home ("Log your first reading") | `#eHome` | ✅ #27 (see 8.12) |
| 8.2 | Reports · not enough data (stat grid shows "—"). Done: stat grid shows "—" + "Not enough data" / "Needs 3 readings" (#26), chart shows "Not enough readings yet" (#25), list shows `HkEmpty` (#22). | `#eReports` | ✅ |
| 8.3 | Usage · needs 2 more readings (hero + "No daily usage yet"; "No readings in December yet" when the last reading is from an earlier month) | `#eUsage` | ✅ #30 |
| 8.4 | Household · only you | `#eHouse` | ⬜ |
| 8.5 | History · no readings ("No readings yet" + Scan button, per utility) | `#eHist` | ✅ #31 |
| 8.6 | Notifications · all caught up | `#eNotif` | ✅ #38 |
| 8.7 | Gas · no cylinder (info banner + new cylinder page + "No cylinders logged yet") | `#eGas` | ✅ #36 |
| 8.8 | Order · no suppliers near you | `#eOrder` | ⬜ |
| 8.9 | Scanner · can't find a reading | `#eScan` | ⬜ |
| 8.10 | Loading skeletons. Home: tiles, run-out hero, list rows (already matched, #29). Reports: tiles, three month-chip blocks, stat grid, chart; Custom period / Export buttons hidden until loaded. Household has nothing to load until 5.x (placeholder screen); add its skeleton (summary card + 4 member rows) with 5.4. | Data → Loading | ✅ #40 |
| 8.11 | Offline save → "waiting to sync" → synced | Network → Offline | ⛔ backend |
| 8.12 | Remove sample-data seeding: `ReportsViewModel` inserted fake readings into an empty database, so a new user lost the first-run state (8.1) once Reports opened, and saw made-up history. Removed; Reports shows skeletons until Room answers. | — | ✅ #28 |
| 8.13 | Installs that already opened Reports still hold the seeded readings (ids 1000–1041; Aug–Oct 2026, descriptions "Water [L]" / "Electricity [kWh]" / "Propane Gas [kg]"). Removing them deletes data, so it needs a decision: a one-off cleanup, or leave it to reinstall / Clear all (2.10). | — | ⛔ decision |

## 9. Platform & Play Store (from the spec, not in the prototype)

| # | Item | Spec | Status |
| --- | --- | --- | --- |
| 9.1 | Accounts, onboarding, create/join household | 4.1 | ⛔ spec §9 Q1–2 |
| 9.2 | API on EC2, database, S3 pre-signed URLs | §6 | ⛔ spec §9 Q1 |
| 9.3 | Room as offline cache + outbox sync; include `top_ups` (2.9) as well as readings | §6 | ⬜ |
| 9.4 | FCM push, server-side reminders | 4.6 | ⛔ backend |
| 9.5 | Rename package/applicationId off `de.yanneckreiss.*` | §7 | ⬜ (before first upload) |
| 9.6 | One app name (HouseKeeper vs House Check) | §7, §9 Q8 | ⛔ decision |
| 9.7 | Sample data only in debug builds (no build seeds data any more, #28) | §7 | ✅ |
| 9.8 | Privacy policy, data safety form, account deletion link, ads declaration | §7 | ⬜ |

---

## Change log

| Date | Change | PR |
| --- | --- | --- |
| 2026-12-04 | 4.5 done: Tariffs sheet (prototype updated first), costs in rand on Reports and the Custom period sheet, Settings › Tariffs row. 1.4 month cost row done. | #42 |
| 2026-12-03 | 8.10 done: Reports loading now matches the prototype (chip skeletons, no actions); Home already did; Household's skeleton waits for 5.4. | #40 |
| 2026-12-03 | 7.4 done: Settings restyled to #settings; model download progress fixed and models selected once downloaded; Download my data exports CSV. | #39 |
| 2026-12-03 | 7.1–7.3 and 8.6 done: local alerts engine and log, notification centre, settings with quiet hours, Home bell, Settings row; the worker now sends all five alert types. | #38 |
| 2026-12-03 | 4.1–4.4 and 4.6 done, 4.7 partly: Reports rebuilt from `#reports` with the Home tiles, month + Custom chips, gas from cylinder swaps, the custom period sheet and PDF/CSV export. Old readings list, `UtilityToggleRow`, `MonthSelectorRow` and `TrendsProjectionEngine` removed. | #37 |
| 2026-12-03 | 6.8–6.13 and 8.7 done: gas tracker details card, history rows, Swap cylinder and the no-cylinder state; screen split into hero / details / history files. | #36 |
| 2026-12-03 | 6.16 done (user request): finished date for used-up cylinders, added to the prototype first; kg/day uses it. | #35 |
| 2026-12-02 | 6.1–6.5 done: gas tracker hero with the projected level on the cylinder, side panel and 14-day bars. Fixed a first save archiving the unsaved default cylinder. | #34 |
| 2026-12-02 | 2.9 done: log a top-up; new `top_ups` table with the first real Room migration (v1→v2, readings kept); run-out adds top-ups since the last reading. | #32 |
| 2026-11-26 | Created from the approved prototype (Amber Daylight). Baseline status taken from `develop` after PR #10. | #11 |
| 2026-12-02 | 2.10 and 8.5 done: reading history rebuilt and reachable from Usage; old ledger screen removed. | #31 |
| 2026-12-02 | 3.1, 3.2, 3.3, 8.3 done: Usage screens for electricity and water; Home rows open them. History links held back (2.10 shows invented numbers). | #30 |
| 2026-12-02 | 1.2 done: electricity run-out hero from real prepaid readings. Added 7.6 (preferred vendor for Buy electricity). | #29 |
| 2026-12-02 | 8.12 done: no more sample readings; Reports shows a loading state. Added 8.13 (seeded rows on existing installs). | #28 |
| 2026-12-02 | Home rebuilt: tiles, gas/electricity/water rows, recent activity, first run, loading. Gas projection (6.6) in code. Found sample-data seeding (8.12). | #27 |
| 2026-12-01 | 0.15 done: stat grid from real readings; Reports no longer shows invented numbers (8.2). | #26 |
| 2026-12-01 | 0.14 done: daily bar chart on Reports from real readings; line graph and its invented trend points removed. | #25 |
| 2026-12-01 | 0.13 done: bottom nav with Scan FAB; Household placeholder tab (user's choice). | #24 |
| 2026-12-01 | 0.18 done: icon button and Scan FAB; app-bar and row icon buttons converted. | #23 |
| 2026-12-01 | 0.12 done: `HkEmpty`; Reports, gas and history empty states. Found Reports projecting numbers for months with no readings (8.2). | #22 |
| 2026-12-01 | 0.11 done: bottom sheet and destructive confirm dialog; clear-all asks first. | #21 |
| 2026-12-01 | 0.10 done: snackbars, banners, alert card. All app snackbars use `HkSnackbarHost`. | #20 |
| 2026-12-01 | 0.9 done: progress bar, spinner, skeletons. Button/field spinners and the Settings download bar use them. | #19 |
| 2026-11-30 | 0.8 done: cards, list rows, icon badges, utility tile. Home cards restyled. | #18 |
| 2026-11-30 | 0.7 done: badges, tags, avatars. New `--water-ink`/`--gas-ink` tokens so avatar initials pass AA. | #17 |
| 2026-11-30 | 0.6 done: chips, segmented control, switch, radio and setting rows. 6.7 done (gas status segmented). | #16 |
| 2026-11-30 | 0.5 done: `HkTextField`/`HkReadingField`. Found unreachable screens (`EnterToDoDetails`, `EntriesHistoryScreen`), noted on 2.7 and 2.10. | #15 |
| 2026-11-30 | 0.4 done: `HkButton` + pressed tokens (`--primary-soft-pressed`, `--danger-pressed`); the 8 brown M3 buttons are now amber. Added 0.18 (icon button + Scan FAB). | #14 |
| 2026-11-30 | 0.1–0.3 done: Amber Daylight tokens, Roboto Mono, shapes/spacing/elevation/motion. Added 0.17 (dark theme). Success token darkened to `#1C7943` for AA. | #13 |
| 2026-11-30 | Added 0.16: natural gas removed, utility types now match the prototype. | #12 |
| 2026-11-29 | `CLAUDE.md` now requires updating this file in every PR and sets the prototype as the source of truth. | #11 |
