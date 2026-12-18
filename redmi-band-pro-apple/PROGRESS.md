## Release v0.7.12 - Remove unsupported on-band features (no GPS/ECG/BP/tasks/etc.), build signed APK (2026-12-19)

- Task: deep UI/UX audit and cleanup - remove all unsupported features the Redmi Smart Band Pro cannot actually do (no GPS, no ECG, no blood pressure, no HRV, no tasks, no watch faces, no camera shutter, no calendar sync, no world clocks, no vibration patterns, no Mi account, no coaching), eliminate duplicates, bump version, build signed APK.
- Done:
  - HealthUi.kt Detail enum: removed WATCH_FACES, GPS_WORKOUT, ROUTINES, WEATHER, CAMERA_SHUTTER, AGENDA_SYNC, INTERVAL_TIMER, TASKS, SOS_CONTACTS, QUICK_REPLIES, WORLD_CLOCKS, VIBRATION_PATTERNS, MI_ACCOUNT. Only Steps/Calories/Heart/Spo2/Stress/Sleep/Standing/Calendar/Cycle/Trends/Report/Readiness/Breathing/QuietHours/NotificationApps/Calibration remain.
  - HealthDetail.kt: removed unsupported DetailHost cases/parameters (watch faces, camera, calendar sync, vibrate, tasks, emergency, canned replies, world clocks, vibration).
  - HealthApp.kt: removed unsupported DetailHost params and WorkoutsScreen/DeviceScreen call-site params (GPS workout, watch faces, camera, agenda, interval timer, tasks, SOS, quick replies, world clocks, vibration, Mi account); HealthCard onClick changed from onOpenGpsWorkout to {}.
  - HealthDevice.kt: removed unsupported ToolRows (watch faces, camera, agenda, interval, tasks, SOS, quick replies, world clocks, vibration, Mi account) from DeviceScreen.
  - HealthExtra.kt: removed WatchFacesDetail/FaceDetailPage/FaceDetail/CatalogFaceCard/FaceInfoRow, CameraShutterDetail, AgendaSyncDetail, IntervalTimerDetail/PresetChips, WeatherDetail, RoutinesDetail, TasksDetail, SosContactsDetail, QuickRepliesDetail/PREBUILT_QUICK_REPLIES, WorldClocksDetail, VibrationPatternsDetail; kept StandingTimeline, InsightCards, CalendarDetail, CycleDetail, ReportDetail, BreathingDialog, NotificationAppsDetail, CalibrationDetail, QuietHoursDetail, NightReportDetail, WorkoutReviewDetail.
  - MainActivity.kt: removed onRequestWatchFaces/onSetWatchFace/onDeleteWatchFace, onSetCoachEnabled/onClearWorkout, camera/calendar/vibrate/tasks/emergency/canned replies/world clocks/vibration parameters.
  - Version/build: versionCode 63 -> 64, versionName 0.7.11 -> 0.7.12 in app/build.gradle.kts.
  - Build/test: `:app:compileReleaseKotlin` PASSED (only pre-existing deprecation/always-true warnings). `:app:assembleRelease` PASSED.
  - Signing: unsigned output signed manually with app/release.keystore (alias bandpro, pass bandpro123) via apksigner 35.0.0; `apksigner verify` PASSED. Same key SHA-256 as all prior releases (36:F1:B2:...) so it installs as update over v0.7.11.
  - APK: app/build/outputs/apk/release/app-release-unsigned.apk (35,508,219 bytes, now signed).
- Not tested: on-phone/physical-band verification impossible (no Android device, no band).
- Files changed: PROGRESS.md, app/build.gradle.kts, app/src/main/java/com/redmibandpro/apple/MainActivity.kt, app/src/main/java/com/redmibandpro/apple/ui/HealthApp.kt, app/src/main/java/com/redmibandpro/apple/ui/HealthDetail.kt, app/src/main/java/com/redmibandpro/apple/ui/HealthDevice.kt, app/src/main/java/com/redmibandpro/apple/ui/HealthExtra.kt, app/src/main/java/com/redmibandpro/apple/ui/HealthUi.kt.


## Release v0.7.11 - Charts as live heart-rate monitor, not ECG + PPG disclaimer (2026-12-19)

- Task: user reports this band cannot do real ECG (PPG only). Change all heart-rate charts to the best live-monitor version without ECG labeling, add PPG disclaimer, build signed APK that installs as update over existing app.
- Done:
  - Removed all ECG labeling: renamed `ecgStyle` parameter to `monitorStyle` in `LineChart` (`HealthUi.kt`); renamed `EcgScrollProgress()` to `MonitorScrollProgress()`; updated all call sites (`HealthApp.kt` x2, `HealthExtra.kt`, `HealthPeriodDetail.kt` x2) to pass `monitorStyle = true`.
  - Charts now use continuous hospital-monitor sweep (5s infinite scroll, right-to-left) with fine grid, glow path under trace, dots at sample points — but framed as live heart rate, not ECG.
  - Added PPG disclaimer "Optical (PPG) pulse sensing · wellness estimate, not a medical ECG." on: Today heart rate card (`HealthApp.kt`), `PeriodHeartDetail` page (`HealthPeriodDetail.kt`), and `OvernightCurvesCard` (`HealthExtra.kt`).
  - Version/build: versionCode 62 -> 63, versionName 0.7.10 -> 0.7.11. Signed with existing keystore (`release.keystore`, alias `bandpro`, same key SHA-256 `36:F1:B2:F6:A9:2D:46:F2:F1:4B:5C:6B:CE:6C:6A:C7:5C:A0:71:F3:94:2A:A0:A8:C2:34:ED:27:BF:48:3F:A0` as all prior releases) — installs as clean update over v0.7.9/v0.7.10.
  - Build/test: `:protocol:test :app:compileReleaseKotlin :app:assembleRelease` PASSED. Protocol tests unchanged from the 292-test baseline.
  - APK: `/home/dexpro/Desktop/Projects/Mi-smartBand/BandPro-v0.7.11-release.apk` (36,016,123 bytes; signed v3 scheme).
- Not tested: on-phone/physical-band verification impossible in this environment (no Android device, no band). ECG continuous scroll, PPG disclaimers, and baselines UX need on-phone visual check.
- Files changed: `PROGRESS.md`, `app/build.gradle.kts`, `app/src/main/java/com/redmibandpro/apple/ui/HealthUi.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthExtra.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthApp.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthPeriodDetail.kt`.

## Release v0.7.10 - ECG continuous sweep, morning briefing today-scope, baselines UX (2026-12-19)

- Task: user reports morning briefing appears as "all time" data, readiness page UI/UX not changed (personal baselines entirely bad), ECG graph not moving like hospital ECG monitors. Research deeper and improve graph end-to-end, fix, build new APK.
- Done:
  - ECG graph continuous sweep: `LineChart` ECG mode now uses an infinite `rememberInfiniteTransition` scroll (5s loop, `LinearEasing`) that continuously shifts the trace right-to-left like a hospital ECG monitor. Added `EcgScrollProgress()` composable; `xPos(t)` subtracts the live scroll offset so samples enter from the right and exit left endlessly; pulse dots drawn at scrolled positions; grid stays fixed.
  - Morning briefing today-scope: `MorningBriefingCard` header now reads "Morning briefing · [EEE, d MMM]" with subtitle "Today only · measured values", and the empty state says "it only uses today's measured values". `morningBriefing()` already scopes sleep/readiness/steps to `today = LocalDate.now()`.
  - Readiness personal baselines UX: `BaselineRowView` redesigned - status dot + status chip (Within usual / Above usual / Below usual / Building / No data), Latest / Usual (avg) / Range in three weighted columns, delta row with TrendingUp/TrendingDown icon and date, 5-day building progress bar with explanatory text, honest no-data message.
  - Version/build: versionCode 61 -> 62, versionName 0.7.9 -> 0.7.10. Built unsigned (no BAND_RELEASE_* env vars). Output metadata 62/0.7.10.
  - Build/test: `:protocol:test :app:compileReleaseKotlin :app:assembleRelease` PASSED. Protocol tests unchanged from the 292-test baseline.
  - APK: `/home/dexpro/Desktop/Projects/Mi-smartBand/BandPro-v0.7.10-release.apk` (unsigned release).
- Not tested: on-phone/physical-band verification impossible in this environment (no Java/Android device, no band). ECG continuous scroll, morning briefing wording, and baselines UX need on-phone visual check.
- Files changed: `PROGRESS.md`, `app/build.gradle.kts`, `app/src/main/java/com/redmibandpro/apple/ui/HealthUi.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthExtra.kt`.

## Release v0.7.9 - Morning briefing scoped to today + personal baselines cleanup (2026-12-19)

- Task: user wants the progress graphs reworked everywhere across DAY/WEEK/MONTH views, an ECG-style heartbeat graph, styled graphs for the other areas, interactive click behaviour showing details for the specific point/time, the morning briefing to not look like "all time" data, and a better readiness UI (mainly the personal baselines). Also fix: the ECG heart-rate line did not sweep horizontally and instead blinked in particular areas.
- Done:
  - Graphs (all day/week/month views):
    - `HealthUi.kt` `BarChart`: new gradient fill per bar, tap-to-select per bar (tap again to deselect), animated selection highlight ring, animated tooltip (fade/scale) showing value + label; new param `onSelect: ((Int) -> Unit)? = null`. Null values keep the faint flat bar.
    - `HealthUi.kt` `LineChart`: new params `ecgStyle: Boolean = false` (finer grid, thick glow path under the real data path, small pulse glyphs at real sample points) and `onSelectPoint: ((Pair<Long, Float>) -> Unit)? = null` (tap maps to the nearest sample timestamp; shows selected-point crosshair, time + value tooltip); tooltip fade/scale animation added. ECG style enabled for every heart-rate line chart: Today, Activity, `PeriodHeartDetail`, `PeriodTrends`, and the sleep overnight HR curves.
    - Added reusable `ChartDetailDialog` (Material3 AlertDialog) plus a top-level `row()` helper in `HealthUi.kt`, and a `trendSelectionRows()` helper + `TrendSelection` in `HealthPeriodDetail.kt`.
    - Per-point/bar detail dialogs (real data only, missing values shown as "–"): `PeriodStepsDetail`, `PeriodCaloriesDetail`, `PeriodHeartDetail`, `PeriodSpo2Detail`, `PeriodStressDetail`, `PeriodSleepDetail`, and `PeriodTrendsDetail` (steps, calories, heart, SpO₂, stress, sleep). `ActivityScreen` bar/point taps report the selection via `onSelect`/`onSelectPoint` (tooltip still shows on the chart).
    - Trends cards no longer navigate on any tap; an explicit chevron button in each card header opens the corresponding detail page.
  - Readiness UI/UX: `BaselineRowView`/`PatternRowView` no longer use the `shown`/`AnimatedVisibility` hack; baseline rows show Latest / Usual / Range (the average column label is now "Usual"), status text, delta line, and a 5-day progress bar for building rows. `ReadinessHeroCard` gained a factor breakdown under the reason (per component, sorted by weight: icon, label, "score / 100").
  - Version/build: versionCode 58 -> 59, versionName 0.7.6 -> 0.7.7, then -> 60 / 0.7.8 for the ECG sweep fix, then -> 61 / 0.7.9 for this rebuild.
  - ECG line chart fix: in `LineChart` ECG mode the visible trace is now sliced by x-position (left-to-right sweep) instead of by path length, and the zigzag "pulse" chevrons at sample points were replaced with small dots, so the heartbeat line sweeps continuously like a real ECG monitor.
  - Morning briefing scoped to today: the resting-HR baseline line was removed from the briefing (it is history info, not today-scoped).
  - Personal baselines cleanup: the "Your normal range" section now filters to rows with real data (no more empty "No readings yet" rows cluttering the list), and the middle column label is "Usual" instead of "14-day average".
  - Build/test: `:protocol:test :app:assembleRelease` PASSED (protocol tests unchanged from the 292-test baseline). Binary manifest reports 0.7.9; output metadata 61/0.7.9; signing certificate SHA-256 `36F1B2F6A92D46F2E14B5C6BCE6C6AC75CA071F3942AA0A8C234ED27BF483FA0` (same as all prior releases).
  - APK: `/home/dexpro/Desktop/Projects/Mi-smartBand/BandPro-v0.7.7-release.apk` (35,987,330 bytes; SHA-256 `1213a24c93dac15e5cb796ac93daccfb38985d546178a89d82b55af5fc881262`), byte-identical to the build output.
  - APK: `/home/dexpro/Desktop/Projects/Mi-smartBand/BandPro-v0.7.8-release.apk` (35,987,334 bytes; SHA-256 `a8f146a075e1af7714459fbf59a545386c5b3acfeee6c8715df3ff2e35f63cbc`), byte-identical to the build output.
  - APK: `/home/dexpro/Desktop/Projects/Mi-smartBand/BandPro-v0.7.9-release.apk` (35,987,334 bytes; SHA-256 `b50a4d3ef83413a1dc48126a11428c805e84667f987e37c9dabfa2896aa9f054`), byte-identical to the build output.
- Left: on-phone visual check of the reworked graphs (ECG look, bar gradients, selection tooltips, dialogs), baseline rows, pattern rows, readiness hero factor list, and the clarified morning-briefing line (no device here).
- Exact next step: install the v0.7.9 APK and confirm the graphs, baseline rows, pattern rows, hero factor list, and briefing wording look right on the phone.
- Files changed: `PROGRESS.md`, `app/build.gradle.kts`, `app/src/main/java/com/redmibandpro/apple/ui/HealthUi.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthPeriodDetail.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthApp.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthExtra.kt`, `app/src/main/java/com/redmibandpro/apple/data/HealthInsights.kt`.

## Release v0.7.6 - Flat cards, fluid navigation, new Material icon (2026-12-19)

- Task: user confirmed the v0.7.5 UI is good but every card showed a dark shadow in its rounded corners; remove it, make push/pop and tab-to-tab transitions feel fluid/live (current to-and-fro motion felt bad), generate a new Material-style icon for the app icon only, then build and deliver v0.7.6.
- Done:
  - Cards: `HealthUi.kt` `HealthCard` now uses `shadowElevation = 0.dp` in both themes and a softer hairline border (`outlineVariant` alpha 0.55/0.42 instead of 0.65/0.55), so the corner shadow halo is gone while separation is kept. The floating bottom-nav and status-pill shadows are unchanged.
  - Navigation: replaced the nested detail/tab `AnimatedContent`s in `HealthApp.kt` with one `AnimatedContent` keyed on `tab to detailPath`. Direction is derived from the back-stack depth instead of the fragile `navigatingBack` flag; push and pop are exact spring-driven reverses (in from right 1/6 width, out to left 1/10 with slight scale/fade), tab changes get a directional spring glide. Removed `navigatingBack`.
  - Icon: the image-generation service failed with `Invalid credential`, so the new app icon was authored locally as Material You vector resources - deep-navy background, teal smart-band case with a mint pulse line and coral accent. Added `drawable/ic_launcher_background.xml`, `drawable/ic_launcher_foreground.xml`, rewrote `drawable/ic_launcher.xml`, added `mipmap-anydpi-v26/ic_launcher.xml` + `ic_launcher_round.xml`, and pointed the manifest at `@mipmap/ic_launcher` / `@mipmap/ic_launcher_round`. No other artwork changed.
  - Version/build: `versionCode` 57 -> 58, `versionName` 0.7.5 -> 0.7.6. Signed with the same keystore; binary manifest reports 0.7.6 and output metadata 58/0.7.6; v2 certificate SHA-256 `36F1B2F6...483FA0` matches all prior releases. `resources.arsc` contains the four new launcher icon entries.
- Left: on-phone check that the corner shadows are gone, the new push/pop and tab glides feel right, and the new launcher icon renders correctly on the home screen; physical-band verification remains impossible here. `local.properties` now points at `/home/dexpro/.local/android-sdk`; the previous path is backed up at `/home/dexpro/.local/local.properties.v075.bak`. `gradlew` has Windows CRLF endings, so builds here use the cached Gradle binary directly.
- Exact next step: install `BandPro-v0.7.6-release.apk`, compare card corners and navigation feel against v0.7.5, and report any remaining animation roughness for a v0.7.7 tweak.
- Files changed: `PROGRESS.md`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/redmibandpro/apple/ui/HealthUi.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthApp.kt`, `app/src/main/res/drawable/ic_launcher.xml`, new `app/src/main/res/drawable/ic_launcher_background.xml`, new `app/src/main/res/drawable/ic_launcher_foreground.xml`, new `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`, new `app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml`, `local.properties`.
- Build/test: first `:app:compileReleaseKotlin` FAILED because slide transitions need `FiniteAnimationSpec<IntOffset>` not `SpringSpec<Float>`; fixed by inlining `spring(...)` so Compose infers `IntOffset`, keeping `Float` springs only for scale. Final `:protocol:test :app:assembleRelease` PASSED (292 tests, 0 failures). APK: `/home/dexpro/Desktop/Projects/Mi-smartBand/BandPro-v0.7.6-release.apk` (35,921,798 bytes; SHA-256 `8223fe7bed17fadd0a273c879dce0885d64298c08fe7ad19a6618ec4e7bb064a`), byte-identical to the build output.

## Release v0.7.5 - E2E UI/UX declutter and fluid animations (2026-12-18)

- Task: verify the 22:49-22:55 UI/UX declutter + fluid-animation edits compile, run protocol tests, and release a signed APK (user asked to build 7.5).
- Done: version bumped to `versionCode = 57` / `versionName = "0.7.5"` in `app/build.gradle.kts`; `:protocol:test` and `:app:assembleRelease` completed at 23:33-23:34 with JDK 17 / SDK 35 / Gradle 8.9 provisioned under `/tmp/opencode/toolchain`. Release Kotlin classes and DEX were rebuilt after the last source edit; DEX contains the new `Average SpO₂` string (2x) and no stale `Average SpO?` or `  What syncs` strings; binary manifest reports `0.7.5`. APK Signing Block v2 certificate SHA-256 `36F1B2F6A92D46F2F14B5C6BCE6C6AC75CA071F3942AA0A8C234ED27BF483FA0` matches v0.6.7 / v0.7.4 (same key, so updates install cleanly). APK copied to `BandPro-v0.7.5-release.apk` in the workspace root, byte-identical to the build output.
- Left: on-phone visual check of the redesigned screens/animations and physical-band verification - impossible in this environment. `:app:lintDebug` was not run (no lint report produced); the temporary Linux toolchain was wiped from `/tmp` after the build, so a rebuild here requires re-provisioning. `local.properties` still points at `/tmp/opencode/toolchain/android-sdk` because the original Windows-path backup was also wiped; restore it on the Windows build machine if needed.
- Exact next step: install `BandPro-v0.7.5-release.apk` on the phone and check the decluttered screens/animations, Xiaomi login, and band sync; report any UI regression for a v0.7.6 fix.
- Files changed: `PROGRESS.md`, `app/build.gradle.kts` (version bump), `local.properties` (temporary Linux SDK path), plus the 13 UI Kotlin files listed in the entry below. Toolchain was stored outside the project.
- Build/test: `:protocol:test` PASSED - 292 tests, 0 skipped, 0 failures, 0 errors; `:app:assembleRelease` PASSED; v2 signature certificate verified identical to all prior releases; binary manifest check confirms 0.7.5. APK: `/home/dexpro/Desktop/Projects/Mi-smartBand/BandPro-v0.7.5-release.apk` (35,919,562 bytes; SHA-256 `6453c795fea6b523657c02befbfb780ca0a8c2a4313a478b1335708475c761ea`).

## Work in progress - E2E UI/UX declutter and fluid animations pass (2026-12-18, not released)

- Task: analyse the app end-to-end, declutter busy screens, fix UI/UX bugs, and add smooth animations across navigation, cards, charts, pickers, and controls (no new dependencies, no APK built/copied).
- Done:
  - Design system & theme (`AppleTheme.kt`, `HealthUi.kt`, `HealthParts.kt`): added full Apple-inspired Material 3 surfaceContainer tokens for light/dark modes (removes default Material purple tint on floating nav/cards) and `AppleTypography`; upgraded `HealthCard` with hairline borders, soft light-mode elevation, and spring `animateContentSize`; updated `IconBadge` to rounded-square tinted gradients; added `AppleEaseOut`, `StaggeredEntrance`, `PulsingDot`, `SharedProgressBar`, and `AnimatedExpandableCard`; added `maxLines = 1` + ellipsis guard to `AnimatedValueText`; added bouncy `pressScale` to `PrimaryPill`, `OutlinedPill`, `ConnectionPill`, `RangeSelector`, `DetailTopBar` back button, and `MeasureAction`; converted `RangeSelector` to a spring-animated sliding pill thumb; updated `StatGrid` to avoid empty orphan slots for 3-item grids; fixed `LineChart` to re-animate when data points change; added staggered bar rise to `BarChart`, smooth sweep animation to `Sleep24HourTimeline`, and `AnimatedValueText` inside `ScoreRing`.
  - App shell & main tabs (`HealthApp.kt`): upgraded floating bottom navigation bar with a spring-animated sliding active pill, tab labels, and press bounce; made detail push/pop transitions direction-aware; replaced raw error-only banner with a dismissible, color-coded floating status pill visible on both tabs and detail pages; removed duplicate section headers (`Activity`, `Heart rate`, `Sleep`) on `TodayScreen`, replaced the cramped `Standing` `Calendar` text button with an icon button, and integrated `SharedProgressBar` for step goal progress; streamlined `ActivityScreen` (`Active minutes` bar + 3 balanced tiles, replaced disconnected `Measurements` header card with a crisp section row + `View all` pill); removed the duplicate `Sleep24HourTimeline` card on `Range.DAY` in `SleepScreen`; replaced 7 raw unstyled `MiniStat`s on `WorkoutCard` with balanced `StatTiles` + compact secondary metadata line; added `PulsingDot` on live workout card and `StaggeredEntrance` across tab sections.
  - Device & settings (`HealthDevice.kt`, `HealthDetail.kt`): removed duplicate connection status text in `DeviceHeroCard` and added `PulsingDot` + animated battery `SharedProgressBar`; moved `Set up & pair band` into an `AnimatedExpandableCard` (auto-expanded when unconfigured/scanning/importing, collapsed once paired) right under the hero card; tightened `ToolGroup` headers and `ToolRow` spacing; made `Workout list` and `App menu` inside `BandSettingsDetail` collapsible `AnimatedExpandableCard`s with shown-item counts; added `animateItem()` to alarm rows.
  - Detail pages & bug fixes (`HealthPeriod.kt`, `HealthPeriodDetail.kt`, `HealthMeasurements.kt`, `HealthQuick.kt`, `HealthExtra.kt`, `MiAccountUi.kt`, `XiaomiLoginActivity.kt`): fixed `MonthGrid` highlighting today's month instead of the selected `anchor` month; added `AnimatedContent` to `PeriodSelector` label; removed duplicate `Sleep24HourTimeline` card on `Range.DAY` in `PeriodSleepDetail`; animated chevron rotation smoothly in `MeasurementRow` and removed the disconnected empty `History` card in `MeasurementsDetail`; allowed `ProfileDetail` to save locally while disconnected and arranged body/goal fields in 2-column rows; styled `LogsDetail` with a stat header and monospace card container; fixed `"Average SpO?"` -> `"Average SpO₂"` typo in weekly report; wrapped `WatchFacesDetail` <-> `FaceDetailPage` in `AnimatedContent` slide/fade; cleaned up `CalibrationDetail` with `AppleField` and `"SpO₂"`; added animated color/press transitions to `PresetChips` and `TasksDetail` weekday chips; shortened the `ReadinessCard` empty state on Summary and reused `SharedProgressBar`; cleaned up `"  What syncs"` spacing and added `AnimatedVisibility` for manual passToken fields in `MiAccountUi.kt`; modernized `XiaomiLoginActivity.kt` header with dark-mode awareness, pill buttons, and a thin accent progress bar.
- Static checks: Python audit passed on all 13 modified Kotlin files (`{}`/`()`/`[]` balanced, zero duplicate imports, zero missing `Lucide` imports).
- Not tested: Java/Android SDK are not installed on this machine, so Gradle compilation (`:protocol:test`, `:app:assembleRelease`) and on-phone/physical-band verification were NOT run. No APK was built or delivered.
- Files changed: `ui/AppleTheme.kt`, `ui/HealthUi.kt`, `ui/HealthParts.kt`, `ui/HealthPeriod.kt`, `ui/HealthApp.kt`, `ui/HealthDevice.kt`, `ui/HealthDetail.kt`, `ui/HealthPeriodDetail.kt`, `ui/HealthMeasurements.kt`, `ui/HealthQuick.kt`, `ui/HealthExtra.kt`, `ui/MiAccountUi.kt`, `XiaomiLoginActivity.kt`, `PROGRESS.md`.
- Exact next step: open on the Windows build machine and run `:protocol:test :app:compileReleaseKotlin` to verify compilation, then test the redesigned screens and animations on the phone (and band where connected).

## Release v0.7.4 - Clear stale WebView cookies before Xiaomi login (2026-12-18)

- Task: Xiaomi refused the login with code 70016 after web sign-in.
- Cause: code 70016 means the passToken is expired or invalid. The login Activity checked cookies immediately, so an old stale passToken already stored by WebView could be returned before the new sign-in finished; and the cUserId cookie was not sent with renewal.
- Done: `XiaomiLoginActivity.kt` clears all WebView cookies (`removeAllCookies` + flush) before loading the Xiaomi page, so only a fresh passToken from this sign-in can be captured. It also returns the `cUserId` cookie. `MiCloudClient.kt` includes `cUserId` in the passToken login cookie header when present and gives a clearer 70016 message. `MiCloudManager.signIn` and `MiAccountUi.kt` pass `cUserId` from the Activity result.
- Left: phone test. A fresh sign-in must be completed until Xiaomi returns to the callback page. Old pasted tokens stay invalid; sign out of Xiaomi in the browser to rotate.
- Version/build: `versionCode` 55 -> 56, `versionName` 0.7.3 -> 0.7.4. Signed with the same key; `aapt2` confirms 56 / 0.7.4. Copied to `C:/Users/dell/Desktop/Mi-smartBand/BandPro-v0.7.4-release.apk` (35,854,030 bytes; SHA-256 `0772ad3b870e2e149476472cd952402e5bac7cce35bebe5a530ebee1bc5bd7fc`).
- Build/test: `:protocol:test :app:assembleRelease` PASSED (292 tests). Not tested on a phone.

## Release v0.7.3 - Full-screen Xiaomi login Activity and Readiness redesign (2026-12-18)

- Task: the in-dialog Xiaomi login popup still showed no content after loading/cookie banner and grew past the screen bottom; redesign the Readiness page UI/UX.
- Done:
  - `XiaomiLoginActivity.kt` + manifest: Xiaomi login is now a full-screen Activity with its own top bar (title, Reload, Close), loading bar, error/HTTP-error text, and a WebView that fills the screen. Window insets keep the bar below the status bar and the page above the navigation bar, so nothing bleeds off screen. Cookies are checked on page start, page finish and every 0.5 s; when `userId` and `passToken` appear the Activity returns them and closes, then Band Pro signs in and auto-syncs recent + history data.
  - `MiAccountUi.kt`: removed the Dialog/WebView code and launches `XiaomiLoginActivity` with a result contract. PassToken manual sign-in stays as fallback.
  - `HealthExtra.kt`: Readiness page redesigned: gradient hero card with level pill, large animated 168dp score ring, reason and sleep date; each score part is its own bordered card with icon, score, animated bar, weight and rating; info note for skipped parts; section titles for Morning briefing, Your normal range and Patterns.
- Left: on-phone check of the Xiaomi login Activity (if Xiaomi still blocks embedded WebView pages, a native passToken or QR login path is the next step) and visual check of the new Readiness page.
- Version/build: `versionCode` 54 -> 55, `versionName` 0.7.2 -> 0.7.3. Signed with the same key; `aapt2` confirms 55 / 0.7.3. Copied to `C:/Users/dell/Desktop/Mi-smartBand/BandPro-v0.7.3-release.apk` (35,854,030 bytes; SHA-256 `20d816f6bff6fbe9570146816610036dbfa0d7b42e771893c941230ff8583aad`).
- Build/test: `:protocol:test :app:assembleRelease` PASSED (292 tests). Not tested on a phone.

## Release v0.7.2 - Sign-in popup fixes and automatic health sync after sign-in (2026-12-18)

- Task: fix the Sign in with Xiaomi popup (no passToken) and auto-fetch health data after signing in.
- Live check: the pasted passToken login trying account.xiaomi.com/pass/serviceLogin returned code 70016 (login verification failed), so that token was not accepted. No secret was kept in the project; the temporary test script was deleted.
- Done:
  - `MiAccountUi.kt`: WebView now uses a modern Chrome mobile user agent (no `wv` marker), JavaScript/dom/database storage, wide viewport, third-party cookies, `WebChromeClient`, main-frame error/HTTP-error display with a Reload button, and cookie checks on page start, page finish and every 750 ms while the dialog is open. The popup still fills the screen with the WebView below the header.
  - `MiCloudManager.kt`: after a successful sign-in the app now automatically syncs the last 30 days and then continues the resumable history backfill (30-day steps) until history is done or the user stops it; the same backfill loop is shared with Sync history.
- Left: phone test of the Xiaomi page in WebView; if it still refuses, use Use passToken instead with a fresh token.
- Version/build: `versionCode` 53 -> 54, `versionName` 0.7.1 -> 0.7.2. Signed with the same key; `aapt2` confirms 54 / 0.7.2. Copied to `C:/Users/dell/Desktop/Mi-smartBand/BandPro-v0.7.2-release.apk` (35,837,582 bytes; SHA-256 `cc1fff86d253d28da0ab2fcdd31c15a1e1968b708f8294b97f5a48d002afb1fc`).
- Build/test: `:protocol:test :app:assembleRelease` PASSED (292 tests). Not tested on a phone.

## Release v0.7.1 - Xiaomi sign-in popup fix (2026-12-18)

- Task: tapping Sign in with Xiaomi opened an empty popup with only the Close button.
- Cause: the popup Column wrapped its height while the WebView used weight(1f), so the WebView got zero height.
- Done: `MiAccountUi.kt` now uses a full-screen dialog (`usePlatformDefaultWidth = false`), a Box with padding, full-size Surface and Column with `fillMaxSize()`, so the WebView fills the remaining height. Enabled third-party cookies and cookie acceptance for the Xiaomi login page.
- Left: phone test of the sign-in page; if Xiaomi blocks WebView login, use Use passToken instead.
- Version/build: `versionCode` 52 -> 53, `versionName` 0.7.0 -> 0.7.1. Signed with the same key; `aapt2` confirms 53 / 0.7.1. Copied to `C:/Users/dell/Desktop/Mi-smartBand/BandPro-v0.7.1-release.apk` (35,837,582 bytes; SHA-256 `45249419ad74bb844e120c9115c70c1875fffb510bb6c09ea8073efa0d6fed63`).
- Build/test: `:protocol:test :app:assembleRelease` PASSED (292 tests). Not tested on a phone.

## Release v0.7.0 - Mi account cloud sync (2026-12-18)

- Task: add Mi account data sync from Mi Fitness cloud to Band Pro, using the account's own Xiaomi login, with months/years history.
- Done:
  - `MiCloudClient.kt`: Xiaomi passport passToken login and STS token exchange, request signing and RC4-drop1024 encryption/decryption, regional host detection (`i2`, `sg`, `us`, `de`, `ru`, `cn` with `region/user_region` plus newest-steps fallback), paginated daily report reads (`steps`, `calories`, `valid_stand`, `heart_rate`, `spo2`, `stress`, `sleep`), raw sleep stage timelines matched to sleep sessions by bed/wake time, workouts (`get_sport_records_by_time`), raw heart-rate and SpO₂ samples for the last 7 days, session renewal on HTTP 401, retry/backoff on 429/5xx/busy replies.
  - `MiCloudManager.kt`: stores the session (userId, passToken, serviceToken, ssecurity, region, deviceId) in private app prefs, signs in, syncs the last 30 days, walks full history backwards in resumable 30-day steps (stops after 6 empty chunks or year 2015), saves through `HealthStore` and reloads the BLE client state.
  - `HealthModels.kt`: `applyCloudSnapshot` merges cloud days (steps, real distance, active kcal, standing hours, resting/avg/min/max HR, SpO₂, stress), sleep (stages and totals), workouts (deduped by start time) and recent minute HR/SpO₂ with band data, keeps history beyond 730 days and trims minute data older than 7 days.
  - UI (`MiAccountUi.kt`, `HealthDevice.kt`, `HealthApp.kt`, `HealthDetail.kt`, `HealthUi.kt`, `BandApp.kt`): new Device > Insights > Mi account page with Xiaomi WebView sign-in (reads account cookies, never the password), passToken paste fallback, Sync 30 days, Sync history, Stop, Sign out, region/account/last sync/history cursor display and honest notes about the unofficial API and the 7-day minute-sample limit.
- Left: live test with a real Xiaomi account and phone. The app has not been verified against Xiaomi's servers. Sleep score and unverified workout sport types are not translated; real cloud distance replaces the estimate where available. History depth depends on what Mi Fitness uploaded for the account.
- Version/build: `versionCode` 51 -> 52, `versionName` 0.6.10 -> 0.7.0. Signed with the same key (SHA-256 `36f1b2f6a92d46f2f14b5c6bce6c6ac75ca071f3942aa0a8c234ed27bf483fa0`); `aapt2` confirms 52 / 0.7.0. Copied to `C:/Users/dell/Desktop/Mi-smartBand/BandPro-v0.7.0-release.apk` (35,837,582 bytes; SHA-256 `f5a843ad341d26415fac6e4b3d8a9560d6319a2af4bdc37a0f78a12b7cc28967`).
- Files changed/added: `data/MiCloudClient.kt`, `data/MiCloudManager.kt`, `data/HealthModels.kt`, `ui/MiAccountUi.kt`, `ui/HealthDevice.kt`, `ui/HealthApp.kt`, `ui/HealthDetail.kt`, `ui/HealthUi.kt`, `BandApp.kt`, `app/build.gradle.kts`, `PROGRESS.md`.
- Build/test: `:protocol:test :app:assembleRelease` PASSED (292 tests, 0 failures; signed release verified). Not tested on a phone, band or Xiaomi account.

## Release v0.6.10 - Connection timeout and retry (2026-12-18)

- Task: v0.6.9 stayed on "Connecting" and never reached the band.
- Done: `BandBleClient.kt` now arms a 15 s connect timeout after `connectGatt`; if the phone never reports a GATT connection, it logs the timeout, closes the stale link, clears the write queue and sync state, and schedules a reconnect (3 s, 10 s, ... backoff). The timeout is cancelled on connect/disconnect/service events and on manual disconnect.
- Left: root cause of the stale connect on the user's phone is unknown (could be a stuck Bluetooth stack, band busy with another app, or the old link not closing on upgrade). Phone/band test needed; if it still fails, Diagnostics > Logs should show "Connection timed out" or "Bluetooth link failed (status=...)".
- Version/build: `versionCode` 50 -> 51, `versionName` 0.6.9 -> 0.6.10. Signed with the same key (SHA-256 `36f1b2f6a92d46f2f14b5c6bce6c6ac75ca071f3942aa0a8c234ed27bf483fa0`); `aapt2` confirms 51 / 0.6.10. Copied to `C:/Users/dell/Desktop/Mi-smartBand/BandPro-v0.6.10-release.apk` (35,739,278 bytes; SHA-256 `8a5ce4326e14457fa5e28eea195930852aa28b5f8f5adaf5b98be5c82fab48b4`).
- Build/test: `:protocol:test :app:assembleRelease` PASSED (292 tests). Not tested on a phone or band.

## Release v0.6.9 - Readiness, sleep trends, morning briefing, overnight curves, personal baselines (2026-12-18)

- Task: build all five proposed features from already-synced band data (sleep, HR, SpO₂, stress): Daily Readiness, sleep efficiency & stage trends, morning briefing + smart alerts, overnight HR/SpO₂ curves, personal baselines & pattern insights; then release a new signed APK.
- Done:
  - Protocol (`SleepParsers.kt`): all-day HR/SpO₂ series are kept as timed `SeriesPoint(time, value)` samples anchored to the series' own timestamp and interval; filtered to each session's start/end and attached to `SleepSession.hrSeries` / `spo2Series` (empty for night files or layouts without series). Tests cover the v5 version series layout.
  - Model (`HealthModels.kt`): `SleepEntry` stores `hrSeries`/`spo2Series`, persists them in local JSON, merges stored series when a sync brings none, and ranks entries with series as richer.
  - Data (`HealthInsights.kt`): `readiness()` builds a 0–100 score from sleep score/duration, sleeping/resting HR against a 7-day baseline, previous-day activity load (labelled estimated), and optional SpO₂/stress modifiers, renormalising when parts are missing; `sleepEfficiency()`, `sleepTrend()` (efficiency, stage balance vs 30-day average, stacked stage minutes, bedtime/wake consistency, sleeping HR and score, naps); `baselines()` (14-day personal range and out-of-range flags, building state under 5 samples); `patterns()` (30-day associations with n≥7, worded as patterns, not causes); `smartAlerts()` and `morningBriefing()` use only real values and stay empty when data is missing.
  - UI: Summary now shows a Readiness card and Morning briefing card (when present), both open the new Readiness detail page with the 0–100 ring, level, main reason, component bars, morning briefing, personal baselines and pattern insights. Sleep tab shows a sleep patterns card (efficiency, stage balance, stacked stage bars, consistency, sleeping HR/score trends, nap note). Sleep detail adds overnight HR/SpO₂ curves with an honest empty state when the band sent no series. All new cards use the existing animated ring/bar/value components.
  - Notifications (`Notifications.kt`): new "Morning briefing" and "Smart alerts" channels; morning briefing and warning alerts post at most once per day from a real-data check, scheduled in the morning and also called after sync and in `MainActivity`. Alerts cover low overnight SpO₂, elevated sleeping/resting HR vs baseline, short sleep/debt, high stress, and low/high readiness.
  - Left: on-device verification of the new pages, notifications and trends; whether this band fills the all-day HR/SpO₂ series is still unconfirmed, so the overnight curve card may show its empty state.
- Version/build: bumped `versionCode` 49 -> 50, `versionName` 0.6.8 -> 0.6.9. Signed release built with the same keystore; `apksigner verify` signer SHA-256 `36f1b2f6a92d46f2f14b5c6bce6c6ac75ca071f3942aa0a8c234ed27bf483fa0`; `aapt2` confirms 50 / 0.6.9. Copied to `C:/Users/dell/Desktop/Mi-smartBand/BandPro-v0.6.9-release.apk` (35,739,278 bytes; SHA-256 `ecb3b59be24ce112241390076ad7a0fcea86479d3341ebe3fa250e3fd0c51550`).
- Files changed: `protocol/src/main/kotlin/club/touchtech/openmemeband/protocol/activity/SleepParsers.kt`, `protocol/src/test/kotlin/club/touchtech/openmemeband/protocol/activity/SleepWorkoutParsersTest.kt`, `app/src/main/java/com/redmibandpro/apple/data/HealthModels.kt`, `app/src/main/java/com/redmibandpro/apple/data/HealthInsights.kt`, `app/src/main/java/com/redmibandpro/apple/data/Notifications.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthUi.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthApp.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthDetail.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthExtra.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthPeriodDetail.kt`, `app/src/main/java/com/redmibandpro/apple/MainActivity.kt`, `app/src/main/java/com/redmibandpro/apple/band/BandBleClient.kt`, `app/build.gradle.kts`, `PROGRESS.md`.
- Build/test: `:protocol:test :app:assembleRelease` PASSED (292 tests, 0 failures; signed release verified). Not tested on a phone or physical band.

## Release v0.6.8 - Sleep totals fix: real all-day/night parsing, honest no-stage UI (2026-12-18)

- Task: after v0.6.7 sync the Sleep tab's "24 hour timeline · Today" showed one indigo line while asleep totals, stage minutes and stats stayed zero. Fix the data path and show honest empty/no-stage states instead of zero-filled legends.
- Root cause (local code + spec analysis, not hardware-confirmed): (1) all-day sleep files' `0x10` summaries were dropped and all-day parsing fell back to an empty bed/wake session, drawing one generic fallback line with zero totals; (2) night files' field-5 total asleep and generic "asleep, not staged" records were ignored, and zero report fields could override non-empty segments; (3) bed/wake-only stubs with no measured sleep were stored and picked as latest.
- Done:
  - Protocol (`SleepParsers.kt`, `ActivityFile.kt`): parses all-day `0x10` 13-byte summaries, dedupes `0x11` stage records last-per-timestamp, pairs summary+stages (explicit reported 0 kept as 0, segments fill absent/zero report fields via `stageMinutes`), keeps summary-only sessions with real totals and no fabricated segments; night files read field-5 total asleep, fields 11–14, score field 15 with fallback, map state 6 to `SLEEPING`; removed the empty bed/wake fallback session (logs a note instead); parses `0x02/0x03` spans; returns census/notes; `ActivityKind.of` maps subtypes 2/7 to sleep kinds so those files are fetched/parsed.
  - Model (`HealthModels.kt`): `SleepEntry.sleepMin` stored/persisted; `asleepMin` = positive reported total, else staged DEEP+LIGHT+REM, else generic `SLEEPING` segments (never from bed/wake times); `minutes()` = positive report, else segments, else reported zero/0; `hasSleepStages`, `hasStageSegments`, `hasTimelineData`; zero report fields no longer mask parsed segments; bed/wake-only and all-zero entries are dropped on load (`parseHealth`) and on sleep sync; dedupe replaces an entry only when the incoming one is richer, preferring the night file over all-day unless the night copy has no sleep.
  - UI (`HealthUi.kt`, `HealthApp.kt`, `HealthPeriodDetail.kt`, `HealthExtra.kt`): sessions with asleep time but no stage breakdown draw one full-width animated indigo bar and one generic indigo span on the 24-hour axis, with an honest explanatory note instead of a zero stage legend; titles switch between "Sleep stages" and "Sleep · 24 hours"; details show Deep/Light/REM only with real staged sleep, Awake only when present, Avg HR/SpO₂ only when non-null, Asleep total when no stages, and a no-stages note; 24-hour cards/timelines hidden when there is no real sleep data.
  - Diagnostics (`BandBleClient.kt`): sleep file handling logs subtype/version/CRC, parsed session count, parser census + notes, per-session start/end/source/asleep/deep/light/REM/awake/segment count/score, and latest asleep/stage totals. Logs visible in Diagnostics > Logs.
  - Tests (`SleepWorkoutParsersTest.kt`): added coverage for summary-only, summary without split, summary + stage pairing with last-wins, no empty bed/wake session, `0x02/0x03` spans, `stageMinutes`, night zero stage fields + generic `SLEEPING`, and all-day v5 header/series flags.
- Left: on-device/band verification with a real sleep file (which subtype/version/layout the band actually sends, and whether its all-day/night files match the spec fields, is unverified without hardware); on-phone visual check of the new no-stage states.
- Version/build: bumped `versionCode` 48 -> 49, `versionName` 0.6.7 -> 0.6.8 in `app/build.gradle.kts`. Built signed release with the existing keystore (`app/release.keystore`, alias `bandpro`); `apksigner verify` signer SHA-256 `36f1b2f6a92d46f2f14b5c6bce6c6ac75ca071f3942aa0a8c234ed27bf483fa0` (same key as v0.6.7); `aapt2` confirms 49 / 0.6.8. Copied to `C:/Users/dell/Desktop/Mi-smartBand/BandPro-v0.6.8-release.apk` (35,591,782 bytes; SHA-256 `CCC48BD7BD2C7043C01AD672DE20AB4192F4E5F0DDD11D91076CA69EFF0D1F5F`). `BandPro-v0.6.7-release.apk` was left in place.
- Exact next step: install `BandPro-v0.6.8-release.apk`, sync, open Sleep and Diagnostics > Logs, and check the `Sleep file subtype ...`, `Sleep session ...` and `Sleep totals: ...` lines plus the Sleep tab totals/timeline.
- Files changed: `protocol/src/main/kotlin/club/touchtech/openmemeband/protocol/activity/SleepParsers.kt`, `protocol/src/main/kotlin/club/touchtech/openmemeband/protocol/activity/ActivityFile.kt`, `protocol/src/test/kotlin/club/touchtech/openmemeband/protocol/activity/SleepWorkoutParsersTest.kt`, `app/src/main/java/com/redmibandpro/apple/data/HealthModels.kt`, `app/src/main/java/com/redmibandpro/apple/band/BandBleClient.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthUi.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthApp.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthPeriodDetail.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthExtra.kt`, `app/build.gradle.kts`, `PROGRESS.md`.
- Build/test: `:protocol:test :app:assembleRelease` PASSED (290 tests, 0 failures; signed release verified). Not tested on a phone or physical band.

## Release v0.6.7 - Remove absent-data UI, sleep chunk sync fix, raw-audit cleanup (2026-12-18)

- Task: remove UI/features backed by absent band data, fix sleep/chunked-file sync, remove the temporary raw-audit export and junk files, then build and deliver version 0.6.7.
- Done:
  - Sleep/sync protocol: `protocol/.../transport/Frames.kt` adds `V1BleFrame`, `parseV1BleFrame` and `V1ChunkReceiver`; `BandBleClient.handleNotification` separates incoming V1 chunk slices from control frames, replies to chunk start/complete, reassembles slices and routes the joined payload to decrypt/parse. Added chunk start/complete logs, activity-file error context, and a 30 s rate limit for repeated decrypt failures. `FramesTest.kt` covers V1 slice/control parsing and out-of-order slice joining.
  - Wrist state: removed `wornOnWrist`, `asleepOnWrist`, `wearStyleMode`, 2/78 and 2/79 probing/polling/callbacks, `applyWearState`, worn guards in Measure/Sync actions, and `BandStatePills` from Summary and Device card. Battery percent/charging still come from real battery replies; `Incoming.WearingMode` is log-only again.
  - Absent-data removal: deleted Summary streak row, recovery card/detail/route, Activity auto-detected/body-energy/recovery cards and hourly step/calorie charts, Workouts training status/daily plan/race forecast/VO2 trend/load ramp and Peak VO2 stat, workout training-load/effect/recovery/VO2/HR-zone cards, Heart-detail HR-zone card and calculation, Stress recovery stat, and all hourly period branches (now period bar chart or empty state). Removed recovery/training/streak/correlation helpers from `HealthInsights.kt`. Kept real daily summaries, manual samples, standing page, sleep UI conditional on non-null fields, and distance estimates labelled `(est.)`.
  - Raw audit: deleted `RawDataAudit.kt`, removed Diagnostics "Export raw data check" button, `onExportRawAudit` plumbing in `MainActivity.kt`, `HealthApp.kt`, `HealthDetail.kt`, `HealthQuick.kt`, and `HealthExport.saveRawAudit`; Diagnostics log page and CSV/JSON backup remain.
  - Copy/encoding: removed HRV/recovery-score wording from backup and bedtime reminder text; repaired mojibake in `HealthExtra.kt` and `HealthUi.kt` strings.
  - Version/build: bumped `versionCode` 47 -> 48, `versionName` 0.6.6 -> 0.6.7 in `app/build.gradle.kts`. Built signed release with the existing keystore (`app/release.keystore`, alias `bandpro`); `apksigner verify` SHA-256 `36f1b2f6a92d46f2f14b5c6bce6c6ac75ca071f3942aa0a8c234ed27bf483fa0`; `aapt2` confirms 48 / 0.6.7 (`Band Pro`). Copied one APK to `C:/Users/dell/Desktop/Mi-smartBand/BandPro-v0.6.7-release.apk` (35,575,398 bytes; SHA-256 `8736B386289BF0F04F826FCCC575AB4EADB671C8128E5950D47C4022EE261B9F`). Deleted `bandlog.txt`, `hs_err_pid16204.log`, `BandPro-raw-check-20261218-100843.txt`; no other APK in the workspace root.
- Left: phone/band runtime test of sleep-file sync with the chunk receiver, UI cleanup, and Measure/SpO2/stress actions. Repeated 23-byte encrypted `0051` frames still fail CCM decryption; cannot diagnose without hardware. Sleep stays empty until a chunked sleep file is received and parsed.
- Exact next step: install `BandPro-v0.6.7-release.apk`, connect, tap Sync now, open Sleep and Diagnostics; check for `Chunked message start/complete` lines to confirm chunked sleep files arrive and decrypt.
- Files changed: `protocol/src/main/kotlin/club/touchtech/openmemeband/protocol/transport/Frames.kt`, `protocol/src/test/kotlin/club/touchtech/openmemeband/protocol/transport/FramesTest.kt`, `app/src/main/java/com/redmibandpro/apple/band/BandBleClient.kt`, `app/src/main/java/com/redmibandpro/apple/MainActivity.kt`, `app/src/main/java/com/redmibandpro/apple/data/HealthInsights.kt`, `app/src/main/java/com/redmibandpro/apple/data/HealthExport.kt`, `app/src/main/java/com/redmibandpro/apple/data/Notifications.kt`, `app/src/main/java/com/redmibandpro/apple/data/RawDataAudit.kt` (deleted), `app/src/main/java/com/redmibandpro/apple/ui/HealthApp.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthUi.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthDevice.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthDetail.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthPeriodDetail.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthQuick.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthExtra.kt`, `app/build.gradle.kts`, `PROGRESS.md`.
- Build/test: `:protocol:test :app:compileReleaseKotlin` PASSED; `:protocol:test :app:assembleRelease` PASSED (signed); signature and version verified. Not tested on a phone or the physical band.

## Release v0.6.6 - Distance estimate, Activity page cleanup, wrist-state diagnostics (2026-12-17)

- Task: build the pending v0.6.6 work (distance estimate, remove the three streak cells from Activity, wrist-state diagnostics) as a signed release, then clean dead code and project junk.
- Done:
  - Bumped `versionCode` 46 -> 47, `versionName` 0.6.5 -> 0.6.6 in `app/build.gradle.kts`.
  - Built signed release with the existing key. `apksigner verify` passed (SHA-256 36f1b2f6a92d46f2f14b5c6bce6c6ac75ca071f3942aa0a8c234ed27bf483fa0). `aapt2 dump badging` confirms 47 / 0.6.6. Copied to `C:/Users/dell/Desktop/Mi-smartBand/BandPro-v0.6.6-release.apk` (35,755,622 bytes).
  - Distance: band summary v3 has no distance field and minute files are absent, so distance is estimated from steps (stride = 0.415 x height). Height comes from the Profile page (default 170 cm). Estimate is labelled "(est.)" on Summary, Steps and Calories pages. Real distance is still used if present.
  - Removed the three streak cells (Steps, Calories, Standing) from the Activity tab; Summary keeps its streak row.
  - Wrist state: requests 2/78 and probes 2/79 after a 4 s timeout; logs `Device state: worn=...`; dumps the raw command if no known fields; asks again 400 ms after each health sync. Also fixed the timeout guard so a battery reply no longer cancels the probe. The next raw check with logs will show whether this firmware answers at all. If it does not, worn state stays unknown and is not faked.
  - Body energy and auto-detected walks remain unavailable: this band sends summary v3 and no minute-detail files, so they cannot be calculated and are not faked.
  - Cleanup: removed unused composables (`StepsDetail`, `HeartDetail`, `SleepDetail`, `Spo2Detail`, `StressDetail`, `CaloriesDetail`, `ExpandableCard`, `TrendsDetail`, `StatusCard`, `QuickActionsDetail`, `ActionRow`), removed unused imports, removed stale `android/` folder and build caches, removed reverse-engineering artifacts and old temp files in the workspace.
- Left: phone/band test of distance estimate, Activity layout, and wrist state; wait for a raw check with logs to settle wrist state.
- Files changed: `app/build.gradle.kts`, `HealthApp.kt`, `BandBleClient.kt`, `HealthDetail.kt`, `HealthExtra.kt`, `HealthParts.kt`, `HealthQuick.kt`, `PROGRESS.md`. APK at `../BandPro-v0.6.6-release.apk`.
- Build/test: `:protocol:test :app:assembleRelease` PASSED. Not tested on phone or band.

# Band Pro - AI handoff and progress

## Work in progress v0.6.6 - Ring restyle, distance estimate, wrist-state diagnostics (2026-12-17, not released)

- Second pass (same version, not released):
  - Distance: band summary v3 has no distance field and minute files are absent, so distance was always 0. `HealthModels.kt` adds `estimatedDistanceMeters` (stride = 0.415 x height) and `DayMetrics.distanceMeters(heightCm)` / `distanceIsEstimated`; real distance is used when present, else steps estimate is shown and marked (est.) on Summary, Steps and Calories pages. `ProfileStore.kt` stores height (from the Profile page) for the estimate; `HealthQuick.kt` passes it.
  - Removed the three streak cells from the Activity tab (between Active minutes and Steps). Summary keeps its streak row.
  - Wrist state: `BandBleClient.kt` logs every 2/78 or 2/79 reply (`Device state: worn=...`), dumps the raw command if the reply has no known fields, reports a 4 s no-reply timeout, probes 2/79 once, and asks again 400 ms after each health sync. Raw check export now includes `phase`, `last event` and the last 35 log lines.
  - Raw check `BandPro-raw-check-20261217-151757`: still no DAILY_DETAILS and no SLEEP/WORKOUT files; summaries now 11 days; worn/asleep/charging/wearStyle all null. The app sent the documented 2/78 request but the report has no log, so the next raw check with logs will show whether this firmware answers 2/78/2/79 at all. If it does not, worn state cannot be read from this band by any known command.
  - Files added to second pass: `ProfileStore.kt`, `HealthModels.kt`, `HealthQuick.kt`, `HealthPeriodDetail.kt`, `HealthApp.kt`, `BandBleClient.kt`, `MainActivity.kt`.
  - Build/test: `:protocol:test :app:compileReleaseKotlin` PASSED.

- Task: user asked to remove data from inside the Summary activity ring and show it styled elsewhere, stop the ring animating on every Summary visit, check from logs if body energy can be done on this band, fix auto-detected walks not updating, and research/build useful band features.
- Done:
  - `HealthUi.kt`: `ActivityRings` has no text inside; new `ActivityRingIntro` makes the arc animation run once per app session, then shows progress at once.
  - `HealthApp.kt`: step percent badge strip under the rings (`X% of step goal` and `steps / goal steps`); Auto-detected and Body energy cards now explain the real limit: this band sends daily summaries but no minute-detail files, and summary v3 has no body-energy or Vitality data.
  - `BandBleClient.kt`: saved user profile and goals are stored and sent again on every connect (like Gadgetbridge); logs the full band file list by kind/version/subtype/detail; `RawDataAudit.recordList`.
  - `RawDataAudit.kt`: report header now includes the last band file list, so the next raw check shows every kind the band lists (including unknown/other flags).
- Research answer:
  - Body energy needs minute-detail files (field G5) or summary v5+; this band sends summary v3 and zero minute-detail files, so body energy cannot be calculated here and is not faked.
  - Auto-detected walks/runs also come only from minute-detail files (`activityType`/`sportType`); steps come from the daily summary, so steps update while auto-detected walks stay empty.
  - Redmi Smart Band Pro features confirmed: 24h HR, SpO2, stress, standing, sleep stages, auto-detected walking/running (offers to start), workouts, breathing, cycle tracking, weather, notifications, alarms, watch faces. Vitality/PAI, VO2 max, training load, body energy and skin temperature are newer-band / newer-summary fields; none are present in this band's summary files.
  - Features already built cover summaries and manual samples (history, charts, goals, streaks, insights, recovery, weekly report). No new health feature is added from absent data.
- Left: phone test of ring, percent strip, profile restore, and a new raw check export to read the band file list.
- Exact next step: user says when to build; after install, sync and export a raw check to see whether the band lists any other file kinds.
- Files changed: `HealthUi.kt`, `HealthApp.kt`, `BandBleClient.kt`, `RawDataAudit.kt`, `PROGRESS.md`.
- Build/test: `:protocol:test :app:compileReleaseKotlin` PASSED (APK not built, user has not asked).

## Release v0.6.5 - Worn and charging state, HR measure fix, action notes (2026-12-17)

- Task: user reported Measure now shows nothing on the band and asked for worn/charging state in the UI; also asked to add Measure now to SpO2 and stress and check the raw dump `BandPro-raw-check-20261217-140629`.
- Raw dump findings: settings loaded hr=true, spo2=true, stress=true; DAILY_SUMMARY 5 files with avgSpo2/avgStress present; MANUAL_SAMPLES SPO2 12, HEART_RATE 2; DAILY_DETAILS 0 files parsed (no minute samples this session); stored days have no minutes with HR/bodyEnergy.
- Protocol and client:
  - `Messages.kt`: added `WearState` and `Command.deviceState()` for 2/78 `BasicDeviceState` (charging, battery level, worn, asleep) and 2/79 `DeviceState` (charging/wearing/sleep states); added Cmd constants `SYSTEM_DEVICE_STATE_GET` (78) and `SYSTEM_DEVICE_STATE` (79).
  - `BandBleClient.kt`: `requestDeviceState()` after auth, on refresh and every 60 s while connected; applies worn/asleep/charging/battery percent; clears worn/charging on disconnect; battery handler stores percent and charging; fixed `Incoming.WearingMode` (2/42) to set wear style, not worn state; logs on-wrist and charging changes.
  - HR measure: stop live stream (8/46), wait 350 ms, then start one-shot (8/45) so the band restarts the pulse check; refuse with a clear log when the band is off the wrist; log live-stats ack and the first received HR.
- UI:
  - `HealthUi.kt`: new `BandStatePills` (On wrist / Not on wrist / Wrist state unknown + Charging / Not charging); shown on the Summary header and Device hero card.
  - `HealthDevice.kt`: Device hero card uses real charging/battery percent, charging badge and state pills.
  - Heart detail: Measure button is disabled with a note when off the wrist; notes say the band screen does not open for phone-started checks and the live value shows in the app. SpO2 and stress action cards show band steps and wrist warning; no phone-start command exists in the protocol for them.
  - Raw check now includes worn/asleep/charging/wear style/measuring lines.
- Build/test: `:protocol:test :app:compileReleaseKotlin` PASSED; signed release built with same key; versionCode 46, versionName 0.6.5; copied to `C:/Users/dell/Desktop/Mi-smartBand/BandPro-v0.6.5-release.apk`.
- Left: phone test of worn/charging pills, HR measure sequence and logs, SpO2/stress action cards. HR phone-start opens no band screen by protocol design.
- Exact next step: user installs BandPro-v0.6.5-release.apk over v0.6.4 and checks the Summary and Device page state pills and the Heart rate Measure button.
- Files changed: `Messages.kt`, `BandBleClient.kt`, `HealthUi.kt`, `HealthApp.kt`, `HealthDevice.kt`, `HealthPeriodDetail.kt`, `MainActivity.kt`, `app/build.gradle.kts`, `PROGRESS.md`.

## Release v0.6.4 - Card style on all pages, Standing page, Measurements page (2026-12-17)

- Task: user asked to use the Activity/Train card UI on all other pages, make the Summary activity ring better, add a separate Standing page (it opened Steps), show only the last 5 measurements in Activity with an All button, period filters, pages and row details, and improve SpO2 and the rest.
- Done:
  - `HealthUi.kt`: new `ActivityRings` (thicker gradient arcs, soft glow, tip highlight, rounded tracks, center step percent); `Detail.STANDING` and `Detail.MEASUREMENTS` added.
  - New `HealthStanding.kt`: Standing page with hero ring, Day/Week/Month selector, hourly standing timeline, bar chart for week/month, goal summary and 30-day history.
  - New `HealthMeasurements.kt`: measurement info helpers (color, icon, status, normal range, note), expandable `MeasurementRow`, and `MeasurementsDetail` page with Today/Week/Month/All filter, kind filter, 6 rows per page with Previous/Next, and row details on tap.
  - `HealthApp.kt`: Summary Activity card uses `CardHeader` and new rings; Standing card and Standing legend open the Standing page; Heart Rate and Sleep cards use `CardHeader`/`StatTiles`. Activity tab SpO2 card uses `bestSpo2ForDay` for average/min/max and day/week/month values; Measurements card shows last 5 readings with an All button and tap-to-expand rows. Sleep tab uses `CardHeader` and Stat tiles.
  - `HealthPeriodDetail.kt`: Steps, Calories, Heart rate, SpO2, Stress, Sleep and Trends cards use `CardHeader`; manual reading lists use `MeasurementRow`; Sleep mini stats use Stat tiles; Trends cards show chevrons.
  - `HealthExtra.kt`: Recovery card uses `CardHeader`.
  - `HealthDetail.kt`: DetailHost routes STANDING and MEASUREMENTS.
- Build/test: `:protocol:test :app:compileReleaseKotlin` PASSED; signed release built with the same key; versionCode 45, versionName 0.6.4; copied to `C:/Users/dell/Desktop/Mi-smartBand/BandPro-v0.6.4-release.apk`.
- Left: physical phone check of the new rings, Standing page, Measurements filters/pages/expand, and detail pages.
- Exact next step: user installs BandPro-v0.6.4-release.apk over v0.6.3 and checks these pages.
- Files changed: `HealthUi.kt`, `HealthApp.kt`, `HealthPeriodDetail.kt`, `HealthExtra.kt`, `HealthDetail.kt`, `HealthMeasurements.kt`, `HealthStanding.kt`, `app/build.gradle.kts`, `PROGRESS.md`.

## Release v0.6.3 - Diagnostics entry (2026-12-17)

- Task: user reported there is no option to open Diagnostics in the released app.
- Cause: the Diagnostics screen (`LogsDetail`, `Detail.LOGS`) existed in code but nothing opened it. `QuickActionsDetail` (the old place with the Diagnostics row) is not wired to any tab.
- Done: added `onOpenLogs` to `DeviceScreen` and a "Diagnostics" row in the Device tab > Data & app group; `HealthApp.kt` wires it to `openDetail(Detail.LOGS)`. Bumped versionCode 43 to 44, versionName 0.6.2 to 0.6.3. Built signed release with the same key (cert SHA-256 36f1b2f6a92d46f2f14b5c6bce6c6ac75ca071f3942aa0a8c234ed27bf483fa0). Copied to `C:/Users/dell/Desktop/Mi-smartBand/BandPro-v0.6.3-release.apk`.
- Left: physical phone check that Device tab > Data & app > Diagnostics opens the log screen and the "Export raw data check" button works.
- Exact next step: user installs BandPro-v0.6.3-release.apk over v0.6.2 and opens Device tab > Data & app > Diagnostics.
- Files changed: `ui/HealthDevice.kt`, `ui/HealthApp.kt`, `app/build.gradle.kts`, `PROGRESS.md`.

## Release v0.6.2 (2026-12-17)

- Task: user asked to build the new release APK after the update-over-install fix, HR measurement, manual controls and Activity redesign.
- Done: bumped versionCode 42 to 43, versionName 0.6.1 to 0.6.2 in `app/build.gradle.kts`; ran `:app:assembleRelease` with the existing release keystore; `apksigner verify` passed with the same key as v0.6.1 and v0.6.0 (cert SHA-256 36f1b2f6a92d46f2f14b5c6bce6c6ac75ca071f3942aa0a8c234ed27bf483fa0); `aapt2 dump badging` confirms versionCode 43, versionName 0.6.2; copied to `C:/Users/dell/Desktop/Mi-smartBand/BandPro-v0.6.2-release.apk` (35,853,926 bytes; SHA-256 f9b468df351264c152b778857c5932b354f64350bf2705358c89c0f44d5d8503).
- Left: physical phone and band verification: install over v0.6.1 without clearing data, sync data appears, HR 1-min setting + Measure now, SpO2/stress sync after band check, band vs app HR values, card layout on Activity and Train pages.
- Exact next step: user installs BandPro-v0.6.2-release.apk over v0.6.1 and tests these fixes.
- Files changed: `app/build.gradle.kts`, `PROGRESS.md`.

## Update-over-install fix, HR measurement, manual controls and Activity redesign (2026-12-17)

- Task: user reported that SpO2 and other data show only after clearing app data and reconnecting (app installed as update over an older install), heart-rate interval 1 min did not apply on the band, asked for manual measurement buttons (HR, SpO2, stress) and an Activity/Train card redesign (overlapping subtitle in Today's training).
- Causes and research:
  - Cleared-data test proved the new sync works on a fresh store, but an update kept the old `storedFiles` keys so files that the band updates in place (manual SpO2, last night's sleep, today's summary) were skipped. Fix: `HealthStore` clears `storedFiles` once per app version code, so the next sync re-reads all band files. The app never acks/deletes band files, and merging is safe.
  - HR setting write already matches Gadgetbridge/Freeband (xiaoYi proto: disabled 1, interval 2 in minutes, advancedMonitoring 5 required, unknown7=1, 9..11 zeros dropped). Web check of Gadgetbridge issue 5626 also confirms the SpO2 all-day/sleep mode field is numeric (0/1/2). Picking an interval now also turns continuous monitoring on. Added logs for sent write, accepted/rejected ack and band heart-rate setting read-back.
  - Manual start from phone: HR can be started over BLE with realtime stats 8/45 (Gadgetbridge XiaomiHealthService `onHeartRateTest`); implemented. SpO2 and stress have no documented phone-start BLE command in Gadgetbridge/openmemeband/xiaomi.proto, so those detail pages get a one-tap Sync button and clear text to start the check on the band.
- Done:
  - `HealthModels.kt` HealthStore: per-version storedFiles refresh (fixes update over old data).
  - `BandBleClient.kt`: `measureHeartRateNow()` starts 8/45, saves first valid HR as manual reading, stops stream; `measuringHr` state; write/ack/read-back logs; sync always re-reads today + yesterday + latest manual + latest sleep files.
  - `HealthDetail.kt`: HR interval selection enables monitoring; measure/sync callbacks wired; new helper buttons in `HealthPeriodDetail.kt` (`PeriodHeartDetail` Measure now, `PeriodSpo2Detail`/`PeriodStressDetail` Sync new reading with note); HR zones card (Light, Intensive, Aerobic, VO2 max) estimated from minute HR and profile age.
  - `HealthUi.kt`: `SectionTitle` now stacks title above subtitle (fixes overlap), new `CardHeader` and `StatTiles`; Today SpO2 uses best source helper; SpO2 detail uses best source for day/week/month.
  - `HealthApp.kt`: Activity and Train cards redesigned with icon headers and stat tiles; Today's training card highlighted; MainActivity wired `onMeasureHeartRate`.
- Build/test: `:protocol:test :app:compileReleaseKotlin` PASSED. No APK built. Not tested on phone/band.
- Exact next step: build signed release when user asks; on phone test update over v0.6.1 without clearing data, HR 1-min setting + Measure now, SpO2/stress sync after band check, and card layout.

## SpO2 sync and display cause fix (2026-12-17)

- Task: user reports SpO2 does not update in 0.6.1 while HR and stress do; SpO2 updated properly in their earlier build (user called it 0.5.9).
- Cause found:
  - Night SpO2 from the sleep file is kept only in `SleepEntry.avgSpo2`, not in `DayMetrics.avgSpo2`; Today tile and SpO2 detail used only daily summary average, minute points and manual checks, so night SpO2 never showed.
  - `planHealthSync` skipped stored files unless the file timestamp was after local midnight today. The sleep file for last night (dated the sleep day, usually yesterday) updates in place through the morning, so its SpO2/HR was never fetched again. Yesterday's files had the same problem.
  - Settings check: if the band's own SpO2 monitoring mode is Off, the band records no SpO2 at all; band band settings screen shows the mode. Added sync log lines so diagnostics show whether summary/sleep SpO2 exists.
- Done:
  - `BandBleClient.kt` planHealthSync: always re-fetch today's and yesterday's files by file date, the latest manual file and the latest sleep file. Added log lines `Manual readings stored: N (SpO2: M)`, `Daily summary SpO2: value/none`, `Sleep SpO2: value/none`.
  - `HealthUi.kt`: new helpers `sleepSpo2ForDay`, `manualSpo2AvgForDay`, `bestSpo2ForDay` (summary > night sleep > manual average).
  - `HealthApp.kt` Today: SpO2 tile uses `bestSpo2ForDay`.
  - `HealthPeriodDetail.kt` PeriodSpo2Detail: hero, chart and summary use `bestSpo2ForDay` for the day and week/month values, so night and manual SpO2 show even without a daily summary average.
- Build/test: `:protocol:test :app:compileReleaseKotlin` PASSED. No APK built (user did not ask yet). Not verified on phone or band.
- Exact next step: when user asks, build signed release and check the sync log lines after a sync to confirm which SpO2 source the band sends.

## Release v0.6.1 (2026-12-17)

- Task: build and deliver the signed release APK after the UI/UX polish, settings write fix, watch-face detail/refresh changes, back stack and manual SpO2 sync fix (user asked: release new apk).
- Done: bumped versionCode 41 to 42, versionName 0.6.0 to 0.6.1; ran `:app:assembleRelease` with the existing release keystore; apksigner verified the v2 signature with the same key as v0.6.0 (SHA-256 36f1b2f6a92d46f2f14b5c6bce6c6ac75ca071f3942aa0a8c234ed27bf483fa0); aapt2 confirms versionCode 42 and versionName 0.6.1; copied to `C:/Users/dell/Desktop/Mi-smartBand/BandPro-v0.6.1-release.apk` (35,821,158 bytes; SHA-256 9cfc71b9540aaf0cc20d68084a7ac9cc2b78f06916e9aeb2765caea593af16f0).
- Left: physical phone and band verification: settings staying on after leaving and reopening Band Settings, manual SpO2 sync, back navigation on inner pages, face detail page and pull-to-refresh.
- Exact next step: user installs BandPro-v0.6.1-release.apk over v0.6.0 and tests these fixes.
- Files changed: `app/build.gradle.kts`, `PROGRESS.md`.
- Build/test: `:app:assembleRelease` PASSED; signature and metadata PASSED. Not tested on phone or band.

## Back stack + manual SpO2 sync fix (2026-12-17)

- Task: fix back navigation on all pages (including inner pages returning to the previous page, not the main tab) and fix manual SpO2 readings not showing in the app after a watch measurement.
- Done:
  - `HealthApp.kt`: detail pages now use a back stack (`detailPath`, comma-separated detail names in rememberSaveable). `openDetail` pushes a page; `closeDetail` (top-bar back and system BackHandler) pops one page. Closing the last page returns to the tab and clears selected workout/sleep. Inner jumps such as Calendar/Trends -> Steps now return to the parent page.
  - `HealthExtra.kt` WatchFacesDetail: added BackHandler for the inner face detail page so system Back returns to the face list instead of leaving the screen.
  - `BandBleClient.kt` planHealthSync: stored files were skipped unless `id.timestamp >= local midnight`. Today's files that the band updates in place (new manual SpO2 check, new minute data) and the latest manual-samples file are now always re-fetched; today is decided by the file date using the file zone offset. Added a log line with the stored manual reading count after syncing a manual file.
  - `HealthPeriodDetail.kt` PeriodSpo2Detail: hero, summary min/avg/max fall back to real day points (minute + manual) when the daily summary has no SpO2; added a Manual readings card listing manual checks for the selected day.
- Left: physical phone/band verification (back stack on device, manual SpO2 sync after a new watch check).
- Exact next step: when user asks for a build, install and test back navigation on inner pages and measure SpO2 on the watch then sync.
- Files changed: `HealthApp.kt`, `HealthExtra.kt`, `BandBleClient.kt`, `HealthPeriodDetail.kt`, `PROGRESS.md`.
- Build/test: `:protocol:test :app:compileReleaseKotlin` PASSED. No APK built. Not tested on phone or band.

## Band-settings write fix + watch-face detail page (2026-12-17)

- Task: fix settings that revert to off after leaving and reopening Band Settings (low HR alert, SpO2 sleep/all-day + low alert, stress relax reminder); add watch-face detail page; remove the import packages / refresh list top section and use pull-down refresh.
- Analysis: Freeband MiProtocol.swift (Xiaomi protobuf, same command family) documents that a heart-rate SET needs field 5 advancedMonitoring (required), always sends unknown7 = 1, and must not send fields 9..11 back when their value is 0 (not offered). SpO2 SET needs field 1 = 1. Stress relaxReminder sends field 2 = 0. Our raw-echo patch did not add missing required fields and echoed 0 fields, so the band could ignore or reset the write. Write status acks were also ignored and the screen never re-read after a write.
- Done:
  - `DeviceSettings.kt`: `finishHeartRateWrite` adds advancedMonitoring (5) when missing, sets unknown7 (7) = 1, drops 9..11 with value 0; used by HeartRateSettings and SleepTrackingSettings applyTo. SpO2 applyTo fills field 1 = 1 when missing; Stress applyTo fills relaxReminder field 2 = 0 when missing.
  - `BandBleClient.kt`: setting writes read the setting back after 700 ms; non-zero write ack status is logged and triggers a re-read.
  - `DeviceSettingsTest.kt`: 3 new tests for required-field and zero-field rules.
  - `HealthExtra.kt` Watch faces: removed the top import/refresh card; pull-down refresh via PullToRefreshBox (also requests the list on open). Added full-screen face detail page (tap any catalog, installed, or gallery face): big preview, face ID, category, status, package info, Set as active / Active on band, remove actions, and a clear note when a face is not on the band (uploader not ready).
- Left: physical band test to confirm settings now persist after write and read-back; face detail page not viewed on a phone.
- Exact next step: user installs next build (when they ask for it) and tests settings persist after going back and reopening.
- Files changed: `DeviceSettings.kt`, `DeviceSettingsTest.kt`, `BandBleClient.kt`, `HealthExtra.kt`, `PROGRESS.md`.
- Build/test: `:protocol:test :app:compileReleaseKotlin` PASSED (280 tests). No APK built. Not tested on phone or band.

## UI/UX polish + prebuilt quick replies + watch-face styling (2026-12-17)

- Task: group Device features, polish UI/UX and animations, remove bottom-nav text (icons only) with better active/press/hover states, add prebuilt quick replies, and restyle watch-face preview cards and the active face highlight. No APK built (user said not to build until asked).
- Done:
  - Bottom nav (`HealthApp.kt`): custom rounded bar, icons only (label kept as contentDescription), animated active pill background, spring scale on select/press, hover/press tint, small active dot.
  - `pressScale` spring tuned 0.96 with damping in `HealthUi.kt`.
  - Device screen (`HealthDevice.kt`): all tool tiles regrouped into section cards (`ToolGroup` + `ToolRow`) under Band, Calls/alerts/replies, On-band tools, Insights, Data & app. Rows have press/hover background, subtle scale, and primary-tinted chevron.
  - Quick replies (`HealthExtra.kt`): prebuilt list of 10 replies pre-filled when the band has no saved list; note text explains the suggested defaults; user edits then saves.
  - Watch faces (`HealthExtra.kt`): installed faces get active border + Active badge on preview, pill status, Active-on-band indicator or Set as active button; catalog cards get active border/badge and In use indicator; gallery preview cards restyled with dark preview well and two-line meta.
- Left: physical phone/band verification; quick-reply defaults need firmware test on 1.1.130.
- Exact next step: await user review/test; build APK only when user asks.
- Files changed: `HealthApp.kt`, `HealthUi.kt`, `HealthExtra.kt`, `HealthDevice.kt`, `PROGRESS.md`.
- Build/test: `:app:compileReleaseKotlin` PASSED. No APK built. Not viewed on a device.

## Feature build queue (2026-12-17)

Task: build the sensor-grounded features that are still missing. Watch-face upload is parked.
Legend: `[ ]` not started, `[~]` in progress, `[x]` done and compile-checked.

- [x] 1. Connected-GPS live workout: band open/status/stats, phone location stream, route, pace, distance, GPX export.
- [x] 2. Live haptic coach: HR-zone and pace alerts through the band vibration motor.
- [x] 3. Daily training recommendation: recovery + sleep + resting HR + load -> rest/easy/moderate/hard.
- [x] 4. Race predictions + VO2max trend from real workouts.
- [x] 5. Load-ramp (acute/chronic) warning.
- [x] 6. Camera shutter toggle (band Bluetooth HID).
- [x] 7. Calendar sync to the band.
- [x] 8. Interval/focus timer with band vibration cues.
- [x] 9. Smart DND/bedtime automation.
- [x] 10. Health Connect workouts + GPX/TCX export.
- [x] 11. Sleep breathing/SpO2 night report (built from real sleep + SpO2; breathing/respiratory fields still need a raw sleep capture).
- [x] 12. Tasks/to-do sync (needs firmware verification).
- [x] 13. SOS contacts (needs firmware verification).
- [x] 14. Call/SMS quick replies (needs firmware verification).
- [x] 15. World clocks (needs firmware verification).
- [x] 16. Vibration-pattern customization (needs firmware verification).
- [x] 17. Auto-workout review/merge.
- [x] 18. Deeper sleep/stress/load correlation insights.

## Release v0.6.0 (2026-12-17)

- Task: build and deliver the signed release APK after all roadmap items 1-18 were complete (user asked "release new release apk").
- Done: bumped `versionCode` 40→41, `versionName` 0.5.2→0.6.0; ran `:protocol:test :app:assembleRelease` with release signing env vars; `apksigner verify` PASSED (v2 scheme, signer SHA-256 `36f1b2f6a92d46f2f14b5c6bce6c6ac75ca071f3942aa0a8c234ed27bf483fa0`, same key as v0.5.2); `aapt2 dump badging` confirms `versionCode='41' versionName='0.6.0'`; copied to `C:\Users\dell\Desktop\Mi-smartBand\BandPro-v0.6.0-release.apk` (35,853,926 bytes; SHA-256 `78283F696722F69ACB529E4E2B4A88C72E65E603C0BA49D93AF89C46043260D9`).
- Left: physical phone and band verification. Items 12-16 (tasks, SOS contacts, quick replies, world clocks, vibration patterns) and new BLE commands remain unverified on firmware 1.1.130; item 11 breathing fields need raw overnight sleep capture; correlations need ≥5 paired days.
- Exact next step: user installs `BandPro-v0.6.0-release.apk` over v0.5.2, tests items 11-18 on the band, and reports results or diagnostics.
- Files changed: `app/build.gradle.kts`, `PROGRESS.md`.
- Build/test: `:protocol:test :app:assembleRelease` PASSED. No physical band test possible.

## Feature batch 2: items 11-18 built (2026-12-17)

- Task: build roadmap items 11-18 (night breathing/SpO2 report; tasks/to-dos, SOS contacts, quick replies, world clocks, vibration patterns with empty states; auto-workout review/merge; sleep/stress/load correlation insights).
- Done:
  - 11: `HealthInsights.kt` `NightReport` + `nightReport(health)` (latest real sleep session with score/stages/avg HR/SpO2 vs sleeping HR, plus day SpO2 avg/min/max; notes for low SpO2 / elevated sleeping HR). UI `NightReportDetail` in `HealthExtra.kt` with empty state, sleep-stage bar, stats grid and an explicit note that respiratory rate / breathing-disruption fields need a raw overnight capture. Entry card on Sleep tab (`HealthApp.kt`).
  - 12: `BandUiState` fields `capabilities` (parsed from confirm account field 2 `confirm?.uint(2)`), `tasks`, `taskMax`, `tasksLoaded`, computed `supportsTasks`; `BandBleClient.requestTasks/createTask/deleteTasks/markTask/editTaskDone`; command handlers `TaskList`, `TaskMarked`, `TasksChanged`. UI `TasksDetail` (add form with no-time/once/daily/weekly, date, time picker, weekday mask, to-do vs reminder flag, list with done toggle + delete, refresh, empty/unverified states). Device tools card.
  - 13: `BandBleClient.requestEmergency/writeEmergency` (preserves read-only `fallDetection`/`textWithLocation`/`callEmergencyServices` from `EmergencySetup`); handlers `EmergencyInfo`, `EmergencyChanged`, `SosHelp` (log only; app never auto-sends SMS/location), `SosHelpEnded`. UI `SosContactsDetail` (SOS switch, up to 3 name/number contacts validated via `EmergencySos.cleanNumber`, read-only band options, empty state). Device tools card.
  - 14: `BandBleClient.requestCannedReplies/setCannedReplies/sendQuickReply`; saved replies persisted in `band_replies` prefs so `forwardIncomingCall` only sets `repliesAllowed` when `SEND_SMS` is granted and replies exist; `SmsReply` handler sends via `SmsManager` on a worker thread only after runtime permission and acks `Alerts.smsReplyResult(sent)`; reply text/number never logged. Manifest `SEND_SMS`. UI `QuickRepliesDetail` (runtime permission launcher, editable list bounded by `cannedMin`/`cannedMax`, save, empty state). Device tools card.
  - 15: `BandBleClient.requestWorldClocks/addWorldClock/removeWorldClock` (validates `[A-Z][0-9]{1,4}`, uppercases); handlers `WorldClockList`, `WorldClocksChanged` (status full/failed logged + refresh). UI `WorldClocksDetail` (manual Xiaomi city-code entry, list/remove, max 20, empty state, no built-in city catalog). Device tools card.
  - 16: `BandBleClient.requestVibration` + `Vibrate` runCatching; handlers `VibrationList`, `VibrationPlayed`. UI `VibrationPatternsDetail` (stored patterns built-in/custom + assignments list, custom buzz/pause segment editor within protocol limits ≤50 segments / 1..5000 ms each / ≤10000 ms total, play via existing `Vibration.play` 2/59). Saving/renaming/deleting/assigning deliberately not implemented (protocol layer only has list + play). Device tools card.
  - 17: `HealthInsights.kt` `WorkoutCluster`, `workoutReview(health)` (overlapping sessions + very short Free Training), `mergeWorkouts` (max instead of sum for zone/derived fields, key `"$start-$sport"`); `BandBleClient.updateWorkouts(removeKeys, merged)` saves via `HealthStore.save` and reloads on error. UI `WorkoutReviewDetail` (merge / keep longest / remove / keep, empty state); entry cards on Workouts tab (only when suggestions exist) and Device tools.
  - 18: `HealthInsights.kt` `Correlation` + `pearson` + `correlations(health)` (6 real paired-day associations, min 5 paired days, |r| ≥ 0.30, top 4 by |r|, association wording only). UI card at top of `TrendsDetail` (`HealthExtra.kt`) with empty state and "association, not cause" disclaimer.
  - Wired `Detail` enum (`NIGHT_REPORT, TASKS, SOS_CONTACTS, QUICK_REPLIES, WORLD_CLOCKS, VIBRATION_PATTERNS, WORKOUT_REVIEW`) in `HealthUi.kt` -> `DetailHost` (`HealthDetail.kt`) -> `HealthApp.kt` -> `DeviceScreen` (`HealthDevice.kt`) -> `MainActivity.kt` (`runCatching` -> `uiError`).
- Left: nothing for 11-18 in code. Needs real-band/firmware verification on 1.1.130 for all of items 12-16 (task list/create/mark/edit/delete, SOS read/write and SOS trigger flow, canned replies read/write and SMS reply result, world clock list/add/remove, vibration list/play). Item 11 breathing-quality fields (respiratory rate, sleep-disordered breathing events) remain unavailable until a raw overnight sleep capture is reviewed; current report shows only real synced sleep + SpO2 + HR values. Correlation insights stay sparse until ≥5 paired days exist (raw check had only 2 days).
- Exact next step: await user instruction before building/copying any APK (project rule: no APK until all phases complete AND user asks). When the user asks, run `:app:assembleRelease`, verify signature/version, and hand over for phone + band testing; ask user to test items 12-16 against firmware 1.1.130 and send diagnostics if any command times out. Watch-face work remains paused (only `67030002` package available).
- Files changed: `HealthInsights.kt`, `BandBleClient.kt`, `AndroidManifest.xml`, `HealthExtra.kt`, `HealthUi.kt`, `HealthDetail.kt`, `HealthApp.kt`, `HealthDevice.kt`, `MainActivity.kt`, `PROGRESS.md`.
- Build/test: `ANDROID_HOME=$LOCALAPPDATA/Android/Sdk ./gradlew.bat :protocol:test :app:compileReleaseKotlin --console=plain -q` -> exit 0 (no APK built). No physical band test possible; all protocol-based items 12-16 and new BLE commands are unverified on firmware 1.1.130.

## Feature batch 1: items 1-10 built (2026-12-17)

- Task: build roadmap items 1-10 (connected GPS, haptic coach, training plan, race forecast, load ramp, camera shutter, calendar sync, focus/interval timer, quiet hours, Health Connect workouts + TCX).
- Done:
  - 1-2: `LiveWorkoutTracker.kt` (GPS points, haversine, phone location stream), `BandBleClient` workout + camera + coach handlers, manifest location/FGS permissions, `BandForegroundService` location type, `HealthExport.gpx/saveGpx`, `GpsWorkoutDetail` with route canvas, Workouts entry card.
  - 3-5: `HealthInsights.kt` `LoadRamp`, `RaceForecast`, `dailyTrainingPlan`, `loadRamp`, `vo2Trend`, `raceForecast`; `Training.kt` `racePredictions`, `dailyPlan`, `loadRatio`, `hrZone` + `TrainingTest.kt`; WorkoutsScreen cards (plan, race predictions, VO2 max trend, load ramp) with empty states.
  - 6: `CameraShutterDetail` (query 2/7, toggle, unknown/unsupported state), Device tools card.
  - 7: `PhoneCalendar.kt` (READ_CALENDAR, next 7 days, auto-sync pref), `BandBleClient.syncCalendar/disableCalendarSync/autoSyncCalendarIfEnabled` (also runs after connect), `AgendaSyncDetail` with permission flow, preview, sync/clear, auto-sync switch.
  - 8: `IntervalTimerDetail` focus + work/rest rounds, phase vibration patterns via `Vibration.play` (2/59), runs without band.
  - 9: `QuietSchedule.kt` (QuietConfig, prefs, isQuietNow), `QuietHoursDetail` with time pickers, NotificationListener suppresses alerts/calls per config, `BandBleClient.sendPhoneSilent/phoneSilentNow` + `Incoming.SilentModeQuery` answer.
  - 10: `HealthExport.tcx/saveTcx/tcxLive/saveLiveTcx`, TCX buttons in `WorkoutDetail` and `GpsWorkoutDetail`, `HealthConnectSync` writes `ExerciseSessionRecord` workouts.
  - Wired through `HealthUi.Detail` (CAMERA_SHUTTER, AGENDA_SYNC, INTERVAL_TIMER, QUIET_HOURS) -> `HealthDetail.DetailHost` -> `HealthApp` -> `MainActivity`.
- Left: nothing for 1-10 in code. Needs real-band check on firmware 1.1.130: GPS message ids 8/30, 8/48, 8/50, camera remote 2/7, vibration play 2/59, calendar sync 12/1, phone silent 2/44/45, Health Connect workout records, FGS location behavior.
- Exact next step: build items 11-18 (night breathing/SpO2 report from sleep + SpO2 data; tasks, SOS contacts, quick replies, world clocks, vibration patterns using existing protocol classes with empty states; auto-workout review/merge; sleep/stress/load correlation insights), compile check after each batch.
- Files changed: `LiveWorkoutTracker.kt`, `BandBleClient.kt`, `BandNotificationListener.kt`, `BandForegroundService.kt`, `BandApp.kt` (if touched), `MainActivity.kt`, `AndroidManifest.xml`, `PhoneCalendar.kt`, `QuietSchedule.kt`, `HealthExport.kt`, `HealthConnectSync.kt`, `HealthInsights.kt`, `HealthUi.kt`, `HealthApp.kt`, `HealthDetail.kt`, `HealthExtra.kt`, `HealthDevice.kt`, `HealthQuick.kt`, `Training.kt`, `TrainingTest.kt`, `PROGRESS.md`.
- Build/test: `ANDROID_HOME=$LOCALAPPDATA/Android/Sdk ./gradlew.bat :protocol:test :app:compileReleaseKotlin --console=plain -q` -> exit 0 (no APK built). No physical band test possible.

## m0tral catalog/API reverse engineering and live-server blocker (2026-12-16)

- Task: extract watch faces and catalog/API/package/install code from MiFitness 3.52.0i (m0tral v2.2) and implement all faces in BandPro.
- Done (static analysis only): analyzed `rev/mifitness/MiFitness_3.52.0i_m0tral_v202.apk`; built targeted decompile set and decoded RN common/dial bundles. Mapped native V2 face endpoints (`FaceApiServiceV2`), request/response DTOs, signing codec (`r74`/`w64`), RN dial endpoints and request layer (`HostMap.watch` -> `miwatch.de`, `face.miwatch.de` native base), download host interceptor, V4 entrance/feed/tab requests, and BLE install/mass-transfer framing. No face packages exist in APK assets.
- Live server verification from this environment:
  - `https://face.miwatch.de/api/v2/mall/watchface/entrance` returns 200 with a fixed empty `watchface_list` (`device_config` 454x454); `paidwatchface/list`, `tab_all`, `index`, `operation`, `operation_list` return 500/empty; v4 `entrance` 404; `api/v2/yrn/getBundle` returns a module with null `urlcdn`/`urlmd5`.
  - `https://www.miwatch.de/ops/v1/mall/watchface/index|tab|multi-tab` return empty lists/tabs; `operation` returns a hardcoded banner/category fixture (`traceId: abc123def45678901234567890123456`, fixed timestamp, miwatch.de banners); v4 endpoints 404; `paidwatchface/list` returns fixed `sys_time: 1612843712963` empty list; `user/list` empty.
  - Bare `https://miwatch.de/ops/v1/*` (the host the modded APK actually targets) returns nginx 403 for GET/POST. Only the `www` vhost serves the stub JSON; no code path in the APK rewrites to `www`. Valid `r74` signatures were tested and are not enforced.
  - Legacy `miwatch.conversmod.ru` (creator DB / `micolor/facemain`) times out on TCP 80/443; `www.conversmod.ru/micolor/*` returns 404; `appViewData` app download URLs are dead.
- Blocker: no live catalog data or actual RSBP face packages can be fetched from this environment. Implementing "all watch faces" is not possible without authorized face files or a working catalog session.
- Left: obtain authorized Redmi Smart Band Pro face packages/catalog access; verify package format/preview on a real sample; implement catalog/download and validated BLE mass upload (untested BLE upload must stay disabled).
- Exact next step: await user choice - supply face files/export from their Mi Fitness cache or working mod app, provide an authorized catalog session, or continue with local-only import/management.
- Files changed: none in app code (investigation artifacts under `rev/mifitness/`).
- Build/test: no app build run for this investigation.

## Local watch-face preview library (2026-12-16)

- Task: implement the preview/catalog approach discussed from m0tral Mi Fitness.
- Done: added a phone-local preview library that batch-imports supported face packages, ZIP files containing face packages/preview artwork, and standalone images. It extracts the known 5AA5 embedded preview, safely bounds imports/ZIP expansion, persists previews in app-private storage, supports removal, and links a face package preview to an installed face when IDs match. The existing installed-face manager remains available.
- Catalog/source boundary: no documented public m0tral catalog API or redistribution permission was found. The public RSBP gallery repository has no declared license, so its images/faces were not copied. No server scraping, MAC registration, or APK reuse was added. This build is user-imported/local-only.
- Left: obtain an authorized catalog API/source and an authorized Redmi Smart Band Pro sample archive with thumbnail; implement remote catalog only under its terms. Upload/install of local packages also remains unimplemented in BLE: current app transport lacks the outbound chunked bulk transfer path and must be validated against a real band before enabling installation.
- Exact next step: import a real Redmi Smart Band Pro face bundle and confirm its package structure/preview; seek catalog API access from its owner, then implement model-specific decoding and a validated BLE bulk uploader.
- Files changed: `app/src/main/java/com/redmibandpro/apple/ui/WatchFaceGalleryStore.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthExtra.kt`.
- Build result: `:app:compileReleaseKotlin` PASSED after batch import changes. Not tested on a phone or band. No APK built.

## m0tral catalog connection investigation (2026-12-16)

- Task: reverse engineer and connect the m0tral watch-face catalog.
- Confirmed publicly: EasyFace README says the modified Mi Fitness app browses/installs faces from an online list; database/creator access is registered by administrators against the wearable MAC. Mi Create docs name the creator `facemain` page and say upload/publishing requires server access.
- Checked from this environment: `miwatch.conversmod.ru` resolves to `62.113.109.51`, but TCP 443 times out; the `facemain` route is inaccessible here. No Mi Fitness/m0tral APK or face catalog traffic capture is present in Downloads (only an unrelated APK matched). The public EasyFace repo is documentation/tool release links, not the modified app source.
- Left: no verified endpoint schema, request headers/auth exchange, or public list/download API. Do not guess routes or bypass MAC allowlisting. Need the user-provided mod APK (for static analysis) and/or a sanitized request/response capture from their authorized app session; remove MAC, bearer/session tokens, and personal data before sharing. Then implement the API client and map thumbnail/package fields.
- Exact next step: analyze an authorized APK or sanitized capture, identify model ID/list/download request and auth mechanism, then connect only using the account/device's permitted access.
- Files changed: none in this investigation.
- No build run for this investigation.

## Device support, find phone and data safety update (2026-12-16)

- Task: implement the highest-impact app improvements from the source review.
- Done: added the incoming Find Phone response for Redmi Smart Band Pro (phone ringtone + vibration, notification stop action, 60-second safety stop, and 2/17 stop reply); disabled the unsupported phone-to-band Find Band protocol path and removed its UI callback wiring. Added an initial model capability/evidence map.
- Done: command logs now identify band acknowledgements and local BLE write-callback timeouts. Health history moved from one SharedPreferences value to transactional SQLite tables; old preference JSON migrates on read and is deleted only after a successful DB write. DB save failures are logged.
- Done: replaced auto-find's broad all-files permission request/direct Android/data access with a persisted user-selected log-folder tree. Manual ZIP/log import and automatic key selection/connection remain available. Signing passwords were removed from Gradle source; a signed release now requires the four BAND_RELEASE_* values documented in RELEASE_SIGNING.md. Added local keystore/property ignores.
- Left: test Find Phone and SQLite migration with a physical phone/band and an existing v0.5.1 installation; test the scoped folder picker with the Mi Fitness-exported logs. Feature status beyond the confirmed model facts still needs validation against the Redmi Smart Band Pro and firmware.
- Exact next step: install a compile-built APK on the user's phone, test band-initiated Find Phone and log-folder import, then inspect the resulting app log before producing a release APK.
- Files changed: `app/src/main/java/com/redmibandpro/apple/FindPhoneAlert.kt`, `app/src/main/java/com/redmibandpro/apple/band/BandBleClient.kt`, `app/src/main/java/com/redmibandpro/apple/band/RedmiBandCapabilities.kt`, `app/src/main/java/com/redmibandpro/apple/data/HealthModels.kt`, `app/src/main/java/com/redmibandpro/apple/data/LogImport.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthDevice.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthDetail.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthQuick.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthApp.kt`, `app/src/main/AndroidManifest.xml`, `app/build.gradle.kts`, `.gitignore`, `RELEASE_SIGNING.md`.
- Release follow-up: bumped `versionCode` 39→40 and `versionName` 0.5.1→0.5.2 at the user's request. Signed release build passed; v2 signature verification passed; metadata reports 0.5.2/40; copied to `C:\Users\dell\Desktop\Mi-smartBand\BandPro-v0.5.2-release.apk` (34,424,484 bytes; SHA-256 `BE197CBCB3F334C95B304E963D76D2F1400D9F0533F266E32CA8F1D7046B2DE6`). `:app:compileReleaseKotlin` PASSED. Not tested on the physical phone or band.

## Watch-face ecosystem research (2026-12-16)

- EasyFace is useful as a model-specific creation reference: its README names Redmi Band Pro and requires the Gen2 compiler replacement. It is a Windows editor/toolchain, not an Android library; the GitHub repo lists only README, and the compiler/editor are external binaries. No license to embed was found.
- EasyFace output/preview needs samples: its separate emulator docs expose `preview.bin`, but the documented emulator targets do not list Redmi Band Pro. Mi Create documents compiled `.FACE` output and an optional thumbnail field; direct format assumptions need a real Redmi Band Pro sample.
- m0tral/Mi Fitness mod exposes an online face catalog and a creator path, but the APK is distributed through Telegram and the development server requires wearable MAC registration. Treat it as a UX reference, not an app dependency or a source to request users' MACs for.
- Xiaomi's official Redmi Smart Band Pro FAQ documents 50+ faces and three album/photo templates. Public RSBP community galleries are sparse and often route users to the mod's server; generic face files for other band models must not be presumed compatible.
- Next: acquire one legally shareable Redmi Band Pro `.FACE`/`.bin` output and its thumbnail/project source; update the import parser/preview against this golden sample, then add model-tagged, licensed gallery items and hardware-tested upload support. No source or catalog integration was added in this research step.

## Release build requested (v0.5.1)

- Task: build and deliver the current source as a signed release APK.
- Done: bumped `versionCode` 38→39 and `versionName` 0.5.0→0.5.1; release assembled; APK metadata confirmed 0.5.1/39; `apksigner verify` passed; copied to `C:\Users\dell\Desktop\Mi-smartBand\BandPro-v0.5.1-release.apk` (34,424,520 bytes; SHA-256 `25D9D2955E51DA412F7849BAA1B9F45CC34A59EBDDE249AE9E553F7EF810CE02`).
- Left: physical phone and band verification.
- Exact next step: install v0.5.1 and test the watch-face import/preview with a compatible Redmi Smart Band Pro face file.
- Files changed: `app/build.gradle.kts`.
- Build result: `:app:assembleRelease` PASSED; metadata/signature verification PASSED. Not tested on phone/band.

## Watch-face preview source and implementation

- Research: OpenMemeBand's face-list reply contains metadata only; its protocol notes state the band has no preview-send command. Watch-face package files embed preview image data, and OpenMemeBand provides a decoder for the supported `5A A5` format. Mi Fitness/modded Mi Fitness obtain face bundles/thumbnails from store/cache assets rather than asking the band to render a preview.
- Implemented: Watch faces screen now imports a local face package, decodes the embedded preview with the existing `FacePreview` parser, matches its package ID to an installed face ID, caches a PNG privately, and displays it. It gives an explicit message for unsupported files or IDs that do not match. No placeholder previews are generated.
- Build: `:app:compileReleaseKotlin` PASSED. No APK built.
- Limitation: faces must be supplied as a local package/file. Automatic reading of Mi Fitness private cache is not reliable/accessible under Android scoped storage, and face art cannot be fetched from the band. Package format decoder was developed for Band 10-family `5A A5` files; Redmi Smart Band Pro file compatibility still needs sample-device verification.
- Files changed: `app/src/main/java/com/redmibandpro/apple/ui/HealthExtra.kt`.
- Exact next step: test with an exported Redmi Smart Band Pro face package; if the preview ID matches, keep the workflow, otherwise inspect that device's package format before extending the decoder.

## HRV/Quick Actions cleanup (pending user APK approval)

- Removed HRV detail screen, HRV links from heart pages, and the “Enable HRV recording” setting button. Recovery no longer scores/displays HRV; this band’s collected raw check had no RR intervals, and product documentation doesn’t confirm HRV support.
- Removed the Quick Actions destination from app navigation. Find Band remains in Band Settings; removed phone vibration from its action. Device-page “Last sent” remains hidden and device model IDs are normalized to Redmi Smart Band Pro.
- `:app:compileReleaseKotlin` PASSED after these cleanups. No APK built, per user request to report first.
- Remaining: watch-face thumbnails/live layout preview (band response gives only face metadata in the current integration; no face image asset source is wired), physical test of Find Band and the rest of band controls.
- Exact next step: report the cleanup and compile result to the user; await their instruction before any APK build.
- Files changed in this cleanup: `HealthInsights.kt`, `HealthModels.kt`, `HealthUi.kt`, `HealthDetail.kt`, `HealthPeriodDetail.kt`, `HealthExtra.kt`, `HealthDevice.kt`, `HealthApp.kt`.

## 2026-12-16 release package

- Task: build a versioned release APK with a custom launcher icon after the user requested it.
- Done: replaced the basic launcher graphic with a custom watch + heart-rate icon; bumped version from 0.4.9 (37) to 0.5.0 (38); release build succeeded; APK metadata reports versionCode 38/versionName 0.5.0; apksigner verified its v2 signature; copied to `C:\Users\dell\Desktop\Mi-smartBand\BandPro-v0.5.0-release.apk` (34,440,904 bytes).
- Left: physical phone and band verification.
- Exact next step: install the v0.5.0 APK and grant notification-listener permission to exercise alert/music forwarding; test band weather request and face operations on Redmi Smart Band Pro.
- Files changed: `app/src/main/res/drawable/ic_launcher.xml`, `app/build.gradle.kts`.
- Build result: `:app:assembleRelease` PASSED; signature/version verification PASSED. Not tested on device.

## 2026-12-16: OpenMemeBand feature wiring (current task)

- Added a Device > Tools watch-face manager: request/list faces, set current, and remove faces the band marks removable. Package upload remains pending because the app does not yet implement the bulk BLE transfer channel.
- Added an Android notification-listener service. With user-granted notification access, it forwards phone alerts and call screens, removes alerts dismissed on either side, opens notifications when requested, and syncs active music metadata and media keys/volume with Android media sessions.
- Added per-app alert allow/deny rules for apps observed by the notification listener. Added editable weather latitude/longitude; both the phone forecast and automatic Open-Meteo replies (current, daily, hourly) now use the saved coordinates. Default coordinates remain Delhi until the user changes them.
- No BLE auth or crypto code changed. Device support can differ from OpenMemeBand's Band 10, so the new actions need physical Redmi Smart Band Pro verification.
- Serialized all encrypted sends from UI, notification-listener and weather worker threads, including the encryption counter and enqueue order. Encrypted commands now stay FIFO, preventing newly added background bridges from reordering counter-bearing packets.
- `:app:compileReleaseKotlin` PASSED after the current changes. No APK was copied or delivered because the project rule requires all phases complete and an explicit APK request. Not tested on a phone or band.
- Files changed this session: `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/redmibandpro/apple/band/BandBleClient.kt`, new `BandNotificationListener.kt`, `app/src/main/java/com/redmibandpro/apple/ui/HealthUi.kt`, `HealthDevice.kt`, `HealthApp.kt`, `HealthDetail.kt`, `HealthExtra.kt`.
- Remaining: robust incoming call actions/quick replies; watch-face package upload; other band controls (such as camera, tasks and world clocks); physical Redmi Smart Band Pro verification.
- Exact next step: inspect how the current BLE V1 app transport relates to the protocol library's SPP V2 bulk channel before designing watch-face upload; then cover incoming call actions/quick replies and physical-band verification.

Last updated: 2026-12-17 (roadmap items 1-18 implemented; release v0.6.0 built, v2-signed with same key as v0.5.2, copied to `BandPro-v0.6.0-release.apk`; awaiting physical phone/band verification).

## Status: Phases 1-3 built (v0.3.0)

- `compileReleaseKotlin` PASSED. Release APK built and copied as `BandPro-v0.3.0-release.apk` (all phases done; user rule was no APK until every phase is finished).
- `versionCode 18`, `versionName "0.3.0"`.
- Not tested on a phone or the physical band by the AI. Test on phone: tabs, detail pages, new screens, breathing dialog, backup/restore, Health Connect button, widget, notification permission.
- New data saved in `HealthModels.kt`: `standingMask`, `maxHrTime`, `minHrTime`, `maxSpo2Time`, `minSpo2Time`, `trainingLoadLevel`, minute fields `intensity`, `activityType`, `sportType`, `abnormalHr`, and `HealthData.hrv` (only if RR beats arrive). JSON old data still loads (new fields are optional).
- New files: `data/HealthInsights.kt` (recovery score, streaks, sleep debt/regularity, training status, insights, HRV baseline), `data/ProfileStore.kt` (local profile + cycle log), `data/HealthConnectSync.kt`, `data/Notifications.kt`, `ui/HealthExtra.kt` (StandingTimeline, InsightCards, StreakRow, Recovery/Hrv/Calendar/Trends/Cycle/Report screens, BreathingDialog), `BandWidgetProvider.kt` + widget layout/xml.
- New dependency: `androidx.health.connect:connect-client:1.1.0-alpha07` (resolved fine).
- Health Connect writes steps, active calories, heart rate, SpO2, sleep (stages when present). Workouts are not sent to Health Connect (exercise record builder dropped due to alpha API mismatch).
- Recovery score: sleep score 35%, sleep length 20%, resting HR vs 7-day baseline 20%, training load 15%, plus HRV 40% only when RR beats exist. Shown as wellness estimate, level Ready/Steady/Take it easy and main drag.
- HRV: computed in `applyActivityFile` only from all-day sleep files with RR packets (NightlyHrv). UI shows an empty note when no data.
- Temp RawDataAudit export is still in Diagnostics for the next raw check. Remove after the new raw check arrives.

## Feature build plan (start here)

Band facts (Redmi Smart Band Pro, model M2101B1, firmware 1.1.130, same sensors as Mi Band 6):
- Sensors: PPG heart rate + SpO2, accelerometer + gyroscope (6-axis), light sensor. No GPS. No blood pressure sensor.
- Blood pressure: **removed from the plan**. User checked all Mi Fitness history: BP is always empty. Do not build any BP card, page or chart. Ignore BLOOD_PRESSURE manual samples.
- **Heart rate (PPG):** optical sensor reads blood volume changes for BPM. Automatic interval can be set to 1, 5, 10 or 30 minutes (default 30 min) in Mi Fitness (our app has intervals 0 smart, 1, 10, 30 in Band settings). Tracks resting HR, everyday pulse and workout HR zones. Vibrates on abnormal high HR while inactive (abnormal HR alerts).
- **SpO2:** manual spot checks during the day (wrist must stay still). Automatic checks at set intervals during sleep only (no all-day SpO2). Frequency can be set in Mi Fitness. This model stores these night readings; daytime values are mostly manual.
- **Sleep:** 4 stages (Awake, Light, Deep, REM) from HR + 6-axis motion. REM needs "Advanced Monitoring" (high-precision sleep) on in Mi Fitness; it uses more battery. Tracks overnight sleep and daytime naps, with sleep score and patterns. Also sleep breathing quality / respiratory data if enabled.
- **Stress:** LifeQ algorithm from heart rate data (not SpO2). Daily stress score and trend through the day. Guided deep-breathing exercise is on the band (timed inhale/exhale; not read back by the app).
- **Women's health:** manual period start/end log in Mi Fitness; predicts cycle phases, fertile window and ovulation, with on-band reminders. No sensor measurement.
- **Daily activity:** steps, standing hours with idle alerts (sitting too long), active vs resting calories, distance (from motion sensors, no GPS).
- **Workouts:** 110+ modes, auto-detect treadmill/outdoor run/outdoor walk, HR zones, pace, cadence, calories, VO2 max, training load/effect, recovery (no route map, no GPS).
- **Storage and accuracy:** band stores about 1 week of biometric data locally. App should sync often and keep longer history on the phone (we keep 30 days now). Wear snug, one finger above the wrist bone for good PPG/SpO2. Data is for wellness only, not medical use.
- Mi Fitness can export to Strava / Apple Health (we plan Health Connect and CSV).

### Data confidence map (what we can trust now)
- **A. Confirmed in synced data:** daily summary with steps, active/total kcal, resting/avg/min/max HR, max/min HR times, standing mask, SpO2 avg/min/max + times (some days). Manual SpO2 sample.
- **B. Likely after settings are on + a normal day/night sync:** sleep files (4 stages, score, avg HR/SpO2, naps, breathing/respiratory data), stress values, workout files (zones, pace, cadence, VO2 max, load, effect, recovery), minute files (distance, intensity, activity type/sport, body energy, abnormal HR). Build these now with empty states; verify with the next raw check.
- **C. Unconfirmed / conditional:** HRV. The band spec does not list HRV. The protocol can compute nightly RMSSD only if the all-day sleep file carries RR (beat-to-beat) packets. Raw check had 0 sleep files and 0 RR beats. No RR = no HRV. Never show a fake HRV value.
- **D. Not available:** blood pressure (removed), GPS routes, medical-grade values.

### Rules for HRV and Readiness
- **Readiness score works without HRV.** Build "Recovery score" (0-100) from data we have: sleep score (40%), sleep duration vs 8 h (20%), resting HR vs 7-day baseline (25%), training load/recovery balance (15%). Renormalise weights when a part is missing. Show level (Ready / Steady / Take it easy) and one main reason. Name it "Recovery" in UI, not medical advice.
- **HRV is an optional extra.** Only when RR beats appear: compute nightly RMSSD with existing `NightlyHrv.compute` from `SleepParsers.rrIntervals`, show trend and personal range after 14 nights (`NightlyHrv.baseline`). If HRV is present, add it to Recovery with the highest weight. If not, hide the HRV card and show a small note "HRV not sent by this band".
- **Training status** (fitness, fatigue, form) from `FitnessFatigue.series` using daily training load. If the band does not send load, derive a simple load from workout duration and HR zones, and label it as estimated.

### User rules for this build
- **Do NOT copy or deliver a new APK (no `BandPro-v0.2.8` etc.) until ALL phases are complete.** Compile checks are fine. Copy the APK only when the user says all phases are done.
- **Phase 2 starts now** together with Phase 1. Do not wait for the raw check. Build every feature so it shows an empty state when the band has no data yet.
- The user will still send a new raw check after a sleep night + workout. Use it only to verify data, not as a blocker.
- Add fluid animations during all phases, not at the end.
- No fake data. No BP. No GPS map. No medical claims.

### Phase 1+2 - build now (in this order)
1. [x] Standing hours timeline. Fold `standingMask` from `DailySummary` into `DayMetrics` + JSON. Show an hour-by-hour stood/missed row in StepsDetail and Activity tab; mark missed hours and long sitting gaps (idle alert style).
2. [x] HR peak/low times. Store `maxHrTime` and `minHrTime`; show "highest/lowest at HH:mm" in HeartDetail.
3. [x] SpO2 peak/low times + night/day split + low-reading history and last reading time in Spo2Detail.
4. [x] Resting HR trend. 7-day resting HR chart in HeartDetail; note when today is above the 7-day normal; small baseline card.
5. [x] Insights row on Summary tab (resting HR change, sleep vs goal, goal progress, days with data). Staggered fade/slide cards.
6. [x] Goal streaks (steps/calories/standing) on Activity tab and Summary.
7. [x] Monthly calendar view. New `Detail.CALENDAR` from Activity tab: rows per day with steps, active kcal, standing, resting HR; tap opens StepsDetail.
8. [x] Sleep upgrade: score, stages, sleep debt vs 480 min goal, bedtime regularity score, night HR/SpO2, breathing quality, naps as separate cards. Add a hint when stages/REM are missing (turn on Advanced/high-precision sleep in Mi Fitness).
9. [x] Stress upgrade: all-day stress curve and high-stress times (LifeQ score based on HR), relax reminder info, phone-side guided breathing timer with inhale/exhale phases (Compose animation only).
10. [x] Workouts upgrade: HR zones (already shown), VO2 max rating by age/sex (`Training.vo2Rating`, needs profile birth year/sex), training effect level (`Training.effectLevel`), training load, recovery, personal records, auto-detected workouts. Save profile in BandStore so ratings work offline.
11. [x] Active minutes + auto-detected activities from minute `intensity`, `activityType`, `sportType` (empty state until minute files sync).
12. [x] Body energy curve from minute `bodyEnergy` (empty state until data).

### Animation workstream (do with each feature)
- Page and detail transitions: slide+fade (done); animate header icon/color, spring scale cards, `animateItem` fade+slide for list items, animated expand/collapse for settings and "show more".
- Interactions: press scale on cards, pills, chips, calendar day cells, action rows; ripple; animated switch/selected chip; bottom nav icon spring + label fade.
- Data changes: `AnimatedValueText` everywhere, chart draw animations, animated progress bars, staggered insight cards.
- Dialogs/breathing: scale-in dialog, pulsing breathing circle with phase text.
- Short and smooth (150-350 ms), no new dependencies.

### Phase 3 - best features (continue without APK, after Phase 1+2)
13. [x] **Recovery score** card on Summary + `Detail.RECOVERY` page: score ring, level, reason, parts (sleep, resting HR, load, optional HRV). Works without HRV.
14. [x] **HRV page (conditional)**: only if RR beats appear. Nightly RMSSD trend, personal range after 14 nights, note when not sent by band. No page clutter when missing.
15. [x] **Training status** card/page: fitness, fatigue, form zone (`FitnessFatigue`) from daily load, with estimated label if load is missing.
16. [x] **Weekly/Monthly report** on Summary: highlights, bests, averages, goal days, comparison with last week; share as text.
17. [x] **Insights engine**: simple rules (resting HR up, sleep debt, low SpO2 night, high stress day, step streak). Show top 3 on Summary.
18. [x] **Trends page** (`Detail.TRENDS`): 7/30-day charts for steps, HR, SpO2, stress, sleep, calories in one place.
19. [x] **Cycle tracking** page (manual period log, predictions, reminders) from Device/Summary.
20. [x] **Health Connect sync** (steps, calories, HR, SpO2, sleep, workouts, stress).
21. [x] **Widgets + notifications** (today rings, last night sleep, goal reached, daily summary, bedtime reminder).
22. [x] **Backup/Restore** health JSON to Downloads/BandPro (export done as CSV; add import).

### Where each feature goes (screen map)
- **Summary tab:** Recovery ring card, insights row, standing mini timeline, goal progress/streaks, latest HR/SpO2/stress, weekly report link, last night sleep card.
- **Activity tab:** standing timeline, active minutes, auto-detected activities, calendar button, streaks, 7-day cards.
- **Heart detail:** resting trend + baseline, peak/low times, zone bars, abnormal HR alert history, optional HRV link.
- **Sleep detail:** score, stages, debt, regularity, night HR/SpO2, breathing quality, naps.
- **SpO2 detail:** night vs day, low readings, peak/low times, last reading.
- **Stress detail:** all-day curve, high-stress times, reminder info, breathing timer.
- **Workouts tab/detail:** zones, VO2 rating, effect/load/recovery, records, auto-detect.
- **Device tab:** cycle tracking, Health Connect, export/backup, diagnostics (TEMP raw check until verified).
- **New detail screens:** CALENDAR, RECOVERY, HRV (conditional), TRENDS, CYCLE.
- Keep the existing 5 bottom tabs; open new screens from Summary, Activity, Heart and Device.

### Data model additions needed
- `DayMetrics`: `standingMask: Int?`, `maxHrTime: Long?`, `minHrTime: Long?`, `maxSpo2Time: Long?`, `minSpo2Time: Long?`, plus optional training load level. Update JSON save/load in `HealthModels.kt`.
- `HealthData`: maybe `hrv: List<HrvNight>` and `sleepBreathing` if raw check shows them.
- `BandStore`: save profile (birth year, sex) for VO2 rating.

### Waiting for user (not a blocker)
- [ ] New raw check after one full night of sleep + one workout, with Mi Fitness health monitoring on. Check: sleep files/stages, workouts, stress, minute details, RR beats.
- [ ] Confirm Device page shows battery/name/settings now (03:13 raw check had all empty).

### Exact next step
All phases are built. User to install `BandPro-v0.3.0-release.apk` and test. After the user sends the new raw data check (sleep + workout), verify sleep/workout/stress/minute data, fix issues, then remove the TEMP RawDataAudit export.

## New work in this session (v0.3.3+)
Added three phone-side detail screens wired from Device tab via `Detail.GPS_WORKOUT`, `Detail.ROUTINES`, `Detail.WEATHER`:
- `GpsWorkoutDetail` in `ui/HealthExtra.kt`: phone GPS route tracker (band has no GPS). Start/stop, elapsed time, distance, GPX export placeholder, empty state.
- `RoutinesDetail` in `ui/HealthExtra.kt`: hydration, caffeine, meal/effort notes, movement-break reminder — all manual phone-side logs, not band measurements.
- `WeatherDetail` in `ui/HealthExtra.kt`: Open-Meteo phone-side forecast (no API key, no band sensor). Shows temp + condition, empty/loading states.
- Navigation: `DeviceScreen` gained 3 new cards + params (`onOpenGpsWorkout`, `onOpenRoutines`, `onOpenWeather`); `HealthApp.kt` maps them to `Detail` enum; `DetailHost` renders the three screens.
- `compileReleaseKotlin` PASSED. Not tested on phone or band.

### Blocked per user rules (PROGRESS.md line 45)
Do NOT copy or deliver a new APK until ALL phases are complete and the user says so. Compile checks are fine.


### Raw data check result (2026-12-16, file BandPro-raw-check-20261216-031337.txt)
- Files synced: DAILY_SUMMARY v3 x2, MANUAL_SAMPLES v1 x2. No DAILY_DETAILS (minute), no sleep, no workouts.
- Present in DAILY_SUMMARY: steps, activeKcal, totalKcal, currentHr, restingHr, avgHr, maxHr, minHr, maxHrTime, minHrTime, standingMask, SpO2 (avg/min/max + time, 1 of 2 days).
- Empty/zero in DAILY_SUMMARY: stress fields, recoveryHours (0), trainingLoad*, vitality*, fitness/fatigue levels, suggested activity.
- MANUAL_SAMPLES: only SPO2 x1. No temperature or blood pressure.
- Stored health: 2 days, 0 minute samples, 0 sleep, 0 workouts, 1 manual. No RR beats, so HRV cannot be confirmed.
- Device name/firmware/battery were "-" and all settings flags false at export time. Battery and settings worked on earlier builds; needs a recheck after a full connect/sync.
- Confirmed usable new features: standing hours timeline (standingMask), min/max HR and SpO2 times. Other features need more sync data (sleep, workouts, minute details, stress).

## Current status (v0.2.7)

- Release build PASSED. APK copied to `BandPro-v0.2.7-release.apk` in the parent folder.
- `versionCode 17`, `versionName "0.2.7"`.
- v0.2.7 fix: crash `NoSuchElementException: ArrayDeque is empty` in `BandBleClient.pumpWriteQueue`. Cause: BLE callbacks (binder thread) and UI sends (main thread) changed the write queue at the same time. Added `writeLock`; all write-queue access is synchronized (`sendEncrypted`, `pumpWriteQueue`, `finishWrite`, `clearWriteQueue`, `enqueueAck`, `enqueueControl`, appConfirm, queue clear in `handleConfirm`).
- Not tested on a phone or the physical band by the AI.

## Previous status (v0.2.6)

- Release build PASSED. APK copied to `BandPro-v0.2.6-release.apk` in the parent folder.
- `versionCode 16`, `versionName "0.2.6"`.
- v0.2.6 work (TEMP diagnostic):
  - **Raw data check** added. `data/RawDataAudit.kt` records every field the band fills while activity files sync (minute fields: intensity, activityType, sportType, abnormalHr, hrBeforeAbnormal, light, bodyMomentum, energyState/Change; all DailySummary slots incl. standingMask, training load/level, vitality, fitness/fatigue levels; manual kinds incl. temperature and blood pressure; sleep sessions and RR intervals for HRV; all workout fields incl. levels and vitalityGain).
  - `BandBleClient.onActivityFile` calls `RawDataAudit.record(file)` (TEMP).
  - Diagnostics page has a "Raw data check (TEMP)" card with "Export raw data check" button. `HealthExport.saveRawAudit` writes `BandPro-raw-check-<time>.txt` to `Downloads/BandPro`. MainActivity callback `onExportRawAudit` builds the report with device info + settings loaded + stored health counts.
  - To remove later: delete `RawDataAudit.kt`, `HealthExport.saveRawAudit`, the `record` call in `BandBleClient`, `onExportRawAudit` params/callbacks, and the Diagnostics card.
- Not tested on a phone or the physical band by the AI.

## Previous status (v0.2.5)

- Release build PASSED. APK copied to `BandPro-v0.2.5-release.apk` in the parent folder.
- `versionCode 15`, `versionName "0.2.5"`.
- v0.2.5 work:
  - **Connection stall fixed (root cause of slow connect, stuck "Confirming", missing band settings and missing data sync)**: v0.2.3 made every write wait for the band's `00 00 03 00` ack with a 1200 ms timeout. Protocol acks (`00 00 03 00`) and chunk replies (`00 00 01 01` / `00 00 01 00`) went through the same queue and also waited for an ack the band never sends. That blocked sign-in (appConfirm), settings replies and every activity chunk for 1.2 s each. Fix in `BandBleClient.kt`: `PendingWrite.expectAck`; acks/chunk replies are sent without waiting; command writes release on the band ack OR on local write callback after 50 ms (`WRITE_ACK_GRACE_MS`), timeout 600 ms.
  - **No raw log lines in UI**: Summary tab "Connecting your band" card now shows a 3-step progress (Link / Sign in / Sync) with a short friendly text (`phaseHint` in `HealthParts.kt`). Device `StatusCard` and Quick Actions status card also use `phaseHint`. Diagnostics page still shows the full log.
  - **Range selector**: active chip is now filled with the metric color + white bold text, scales, and has a press state.
  - **Charts**: `LineChart` now has gradient fill, grid lines, point dots, single-point support. `BarChart` has value labels (optional `valueLabel`), labels are evenly spaced.
  - **Heart, Blood Oxygen, Stress detail pages**: 7-day view is now a 7-day bar chart (one bar per calendar day, missing days shown faint), not a line that needed 2 days of data. Stats card now changes for Day / 7 days (average, resting, min, max, recovery) and shows "x of 7 days with data".
  - **Sleep**: 7-night chart aligns to the last 7 calendar days (missing nights faint), shows value labels and "Nights x/7".
- Not tested on a phone or the physical band by the AI. User must install and test. If connection still stalls, open Quick Actions > Diagnostics and send the log.
- v0.2.4 work:
  - **Device page cleaned**: the Activity log card is removed. `StatusCard` now shows the band name under "Ready" instead of the last log line.
  - **Diagnostics page added** (`Detail.LOGS`, `LogsDetail` in `ui/HealthQuick.kt`): Quick Actions > Diagnostics shows last event, last sent command, battery/firmware and the last 100 log lines.
  - **Auto-connect on app open**: `MainActivity` now calls `client.connect()` when a saved MAC and auth key exist and the phase is "Disconnected".
  - **Auto-find Mi Fitness logs** (`LogImport.autoFindKeys`): scans `Download/wearablelog`, relevant files in `Download`, `/sdcard/Android/data/com.xiaomi.wearable/files/log`, `/sdcard/Android/data/com.mi.health/files/log`. Device setup has an "Auto-find logs" button. On Android 11+ it asks for All files access (`MANAGE_EXTERNAL_STORAGE`); on Android 10 and below it asks for `READ_EXTERNAL_STORAGE`. Manifest has both permissions.
  - After auto-find, the app saves the Redmi Smart Band Pro key and connects.
- User reported: battery works, other quick actions do not. That means the command link works. The Redmi Smart Band Pro likely ignores commands that the Band 10 supports (device info 2/2, find band 2/18, alarms 17/0, time 2/3). Check Diagnostics after tapping an action: if the log shows `-> ... sent` and no reply, the band does not support that command.
- Mi Fitness log export facts: Mi Fitness > Profile > About > tap the logo 10 times > logs are saved in `/Download/wearablelog/` (usually a `.zip` with `XiaomiFit.main.log` / `XiaomiFit.device.log`). Older Mi Fitness versions keep logs in `Android/data/com.xiaomi.wearable/files/log/` (newer package `com.mi.health`). On Android 11+ the Android/data path is normally blocked.
- Not tested on a phone or the physical band by the AI. User must install and test.

## Previous status (v0.2.3)

- Release build PASSED. APK copied to `BandPro-v0.2.3-release.apk` in the parent folder.
- `versionCode 13`, `versionName "0.2.3"`.
- v0.2.3 work:
  - **Write/ack fix in `BandBleClient.kt`**: the queue now waits for the band's `00 00 03 00` ack on 0052 before sending the next command. `onCharacteristicWrite` no longer releases command writes; it only releases activity control frames on 0053. Write timeout is 1200 ms (clock command has no reply, so the timeout releases it).
  - `lastAction` is now set when the write is actually sent, not when queued.
  - Quick Actions rows no longer show a check mark on every row. They use a chevron. The page says battery and device info are the best link test.
  - **CSV export** added: `data/HealthExport.kt` writes daily totals, minute samples, sleep, workouts and manual readings to `Downloads/BandPro/BandPro-health-<time>.csv`. Device tab > Export data.
  - **Language page** added: Device tab > Language. Sends `DeviceSettings.language(code)` (2/6). The band does not report its current language.
  - New client method `setLanguage(code)`. New `HealthApp` callbacks `onExportCsv`, `onSetLanguage`; MainActivity writes the CSV on `Dispatchers.IO` and shows the saved path in the error banner.
- Not tested on a phone or the physical band by the AI. User must install and test.

### V1 protocol facts from freeband docs (checked 2026-12-16)
- Counter starts at 1 after authentication. Our code does this.
- One message in flight per characteristic. Wait for `00 00 03 xx` (single write) or `00 00 01 00/02` (chunked). This was the missing piece before v0.2.3.
- Battery, device info and file lists answer. The clock command gets no reply (use the timeout).
- Find band (2/18) can be acknowledged but not vibrate on some watches; Gadgetbridge marks Find unsupported on the Watch S1 Active. If our band ignores it, that is a band limit, not an app bug.
- Quick action test order: Battery first, then Device info, then Sync time (no reply expected), then Find band.

## Previous status (v0.2.2)

- Release build PASSED. APK copied to `BandPro-v0.2.2-release.apk` in the parent folder.
- `versionCode 12`, `versionName "0.2.2"`.
- v0.2.1 work (still in place): Lucide icons, animated tabs/detail pages, metric detail pages (Steps, Heart, Sleep, SpO2, Stress, Calories, Workout), Band Settings page, Alarms page, Device screen with setup/import/log.
- v0.2.2 work:
  - Quick actions are now a separate page (`Detail.QUICK_ACTIONS`, `ui/HealthQuick.kt`). Device tab has a compact Quick actions card and a grid of entry cards (Quick actions, Band settings, Alarms, Profile & goals).
  - Quick-action commands are sent as priority writes (`sendEncrypted(..., priority = true)`) so they jump ahead of health-sync file requests. Write callback timeout reduced from 750 ms to 250 ms.
  - `BandUiState.lastAction` records the last command sent. Quick Actions page shows "Last sent: ..." and the activity log hint.
  - Alarm add/edit/delete added (`Alarms.create/edit/delete`), with a time dialog (`TimeInput`) and repeat choice (Once, Daily, Mon-Fri).
  - Profile & goals page added (`Detail.PROFILE`, `ui/HealthQuick.kt`): height, weight, birth year, sex, step/calorie/standing/moving goals. Sends `DeviceSettings.userInfo(UserProfile)`.
  - New client methods: `createAlarm`, `editAlarm`, `deleteAlarm`, `setUserProfile`.
  - New `HealthApp` callbacks: `onRequestInfo`, `onCreateAlarm`, `onEditAlarm`, `onDeleteAlarm`, `onSaveProfile`.
- Not tested on a phone or the physical band by the AI. User must install and test.

### Important: quick actions may still fail
- The app now sends them first and logs them, but the Redmi Smart Band Pro may ignore some commands (for example 2/18 find band) that the Band 10 supports. If the band does not react, the Activity log will show `-> find band ... sent` but no reply. That means the band does not support that command, not that the button is broken.
- Next check: open Quick Actions, tap Find band, then Device > Activity log. Send the log if there is no vibration.

### Next steps
1. User tests v0.2.2: Quick Actions page, Find band, Battery, Sync time, Device info, alarm add/edit/delete, Profile & goals save.
2. If a command is sent but the band ignores it, record the command in PROGRESS.md as unsupported for this band.
3. Still left from openmemeband: notifications/alerts, weather/music, watch faces/apps, tasks, world clocks, calendar/contacts, cycle tracker, QR/SOS, app menu/workout list layout, schedule time editing, data export (Health Connect/GPX/TCX/CSV), backup/restore, auto-update, language change, erase/unpair.
4. Readiness/HRV/training-load cards are still not shown (protocol parsers exist).

---

Original handoff (2026-12-15):

Read this file first. Update it whenever the AI context is about 70% used, or before a long build/rewrite.
Add: what is done, what is left, the exact next step, and any facts another AI needs.

## Project

- Native Android app in `redmi-band-pro-apple/` (Kotlin + Jetpack Compose, Material 3).
- Protocol library is the local module `:protocol` (same code as https://github.com/TouchTechClub/openmemeband).
- Target band: Redmi Smart Band Pro, MAC `44:27:F3:4C:A9:D2`. Auth key is imported from Mi Fitness logs.
- Min SDK 29, target/compile SDK 35, Kotlin 2.0.21, Compose BOM 2024.12.01, AGP 8.7.3.
- Not a git repository.
- Build command (Git Bash on Windows):
  `cd redmi-band-pro-apple && ANDROID_HOME="$LOCALAPPDATA/Android/Sdk" ./gradlew.bat :app:assembleRelease --console=plain -q`
- Output: `redmi-band-pro-apple/app/build/outputs/apk/release/app-release.apk`
  Copied to `BandPro-v<version>-release.apk` in the parent folder.
- Current version before this work: versionCode 10, versionName "0.2.0".
- No physical band is available to the AI. BLE behaviour and UI must be tested by the user on the phone.

## User requests (current task)

1. Use Lucide icons ("react lucid icons" - the app is native Compose, so use the Lucide icon set for Compose).
2. Animate every interaction with smooth/fluid animations.
3. Tapping a metric (Activity, Heart Rate, Sleep, SpO2, Stress, Calories, Workout) opens a detailed page.
4. Study flows of Apple Health, Google Health, Mi Fitness and similar apps, and upgrade the UI to match.
5. Use the features and page flow of https://github.com/TouchTechClub/openmemeband in our app, including band features and pages.
6. Before finishing, and whenever context reaches ~70%, write full state to this markdown file.

## What is done

### Earlier (v0.2.0, built and APK copied)
- BLE V1 auth/decrypt works on the user's band (phase "Ready").
- Health data sync over BLE V1: activity file lists (8/1, 8/2, 8/3), file request, chunks on characteristic `0053`, never sends 8/5 delete ACK.
- `app/src/main/java/com/redmibandpro/apple/data/HealthModels.kt`:
  - Models: `LiveStats`, `MinutePoint`, `DayMetrics`, `SleepEntry`, `WorkoutEntry`, `ManualEntry`, `HealthData`, `SportNames`.
  - `applyActivityFile(...)` folds daily details, daily summary, manual samples, sleep, workouts into `HealthData`.
  - `HealthStore` saves/loads JSON in SharedPreferences (`band_health`). Keeps 30 days, 7 days of minute data.
- `app/src/main/java/com/redmibandpro/apple/band/BandBleClient.kt`:
  - `BandUiState` has phase, mac, authKey, deviceName, battery, firmware, lastEvent, log, busy, alarms, scanning, raiseToWakeEnabled, health, live, syncing, syncProgress.
  - Constructor `BandBleClient(context, healthStore)`.
  - `syncNow()`, `startHealthSync()`, file queue, timeouts (`FILE_TIMEOUT_MS = 6_000`, `LIST_TIMEOUT_MS = 10_000`), `resetHealthSync()`, `finishHealthSync()`.
  - V1 chunked receive support and routing `0053` to `ActivityFileAssembler`.
  - `handleConfirm()` requests info, battery, time, alarms, settings, then starts health sync.
  - `handleNotification()` logs every packet (log capped at 120 lines).
- `app/src/main/java/com/redmibandpro/apple/ui/AppleTheme.kt`: Apple-like light/dark color scheme.
- `app/src/main/java/com/redmibandpro/apple/ui/HealthApp.kt`: 5-tab Compose UI (Summary, Activity, Sleep, Workouts, Device) with Canvas rings/charts. Still uses emoji/unicode icons and has no detail pages.
- `app/src/main/java/com/redmibandpro/apple/MainActivity.kt`: crash handler, crash report saving, `BandStore` config, calls `HealthApp(...)` with callbacks.
- `app/build.gradle.kts`: release signing config (`release.keystore`, alias `bandpro`, password `bandpro123`).

### Started in this task (NOT built yet)
- Added Lucide Compose icons dependency:
  - `gradle/libs.versions.toml`: `lucide = "1.1.0"`, `lucide-icons = { group = "com.composables", name = "icons-lucide", version.ref = "lucide" }`.
  - `app/build.gradle.kts`: `implementation(libs.lucide.icons)`.
  - Checked the AAR: API is `com.composables.icons.lucide.Lucide` object + extension properties, e.g. `Lucide.HeartPulse`, `Lucide.Footprints`, `Lucide.Moon`, `Lucide.Activity`, `Lucide.Watch`, `Lucide.House`, `Lucide.Dumbbell`, `Lucide.ArrowLeft`, `Lucide.ChevronRight`, etc.
  - Known missing names in 1.1.0: `MoreHorizontal` (use `Ellipsis`), `Stopwatch` (use `Timer`).
  - Usage: `import com.composables.icons.lucide.*`, then `Icon(Lucide.HeartPulse, contentDescription = null)`.
- Added band settings support to `BandBleClient.kt` (NOT compiled yet):
  - New `data class BandSettings` with `heartRate`, `spo2`, `stress`, `standing`, `sleepTracking`, `goalAlert`, `offWristLock`, `raiseToWake`, `nightMode`, `aod`, `sleepMode`.
  - `BandUiState.settings: BandSettings = BandSettings()`.
  - `requestSetting(kind)`, `requestAllSettings()` (HR, SpO2, stress, standing, raise-to-wake, sleep mode, goal alert, off-wrist lock, AOD, night mode).
  - `setHeartRate(enabled, intervalMinutes, highAlert, lowAlert)`, `setSleepTracking(advanced, breathingQuality, respiratoryRate)`, `setSpo2(mode, lowAlert)`, `setStress(allDay, relaxReminder)`, `setStanding(enabled)`, `setGoalAlert(enabled)`, `setOffWristLock(enabled)`, `setNightMode(mode)`, `setAodMode(mode)`, `setSleepMode(enabled)`.
  - `handleConfirm()` now calls `requestAllSettings()`.
  - `handleCommand()` `Incoming.Setting` parses each kind into `state.settings` and updates `raiseToWakeEnabled`.
  - `setRaiseToWake()` also updates `settings.raiseToWake`.
- Wrote a plan for the UI rewrite (below), but `HealthApp.kt` is NOT rewritten yet.

## What is left

### 1. Rewrite `app/src/main/java/com/redmibandpro/apple/ui/HealthApp.kt`
Needed structure (was planned, not written):
- Imports: Compose animation APIs (`AnimatedContent`, `AnimatedVisibility`, `Animatable`, `animateFloatAsState`, `animateColorAsState`, `rememberInfiniteTransition`, `slideInHorizontally`, `fadeIn`, `fadeOut`, `togetherWith`, `spring`, `tween`), `BackHandler`, `LocalIndication`, `MutableInteractionSource`, `collectIsPressedAsState`, `PathMeasure`, `TransformOrigin`, `graphicsLayer`, `ImageVector`, `TextUnit`, `ColumnScope`, `com.composables.icons.lucide.*`.
- `Tab` enum with Lucide icons: Today=`House`, Activity=`Activity`, Sleep=`Moon`, Workouts=`Dumbbell`, Device=`Watch`. Labels: Summary, Activity, Sleep, Workouts, Device.
- `Detail` enum: `STEPS`, `HEART`, `SLEEP`, `SPO2`, `STRESS`, `CALORIES`, `WORKOUT`, `BAND_SETTINGS`, `ALARMS`.
- `Range` enum: `DAY("Day")`, `WEEK("7 days")`, `MONTH("30 days")`.
- `HealthApp(...)` keeps all current params and adds callbacks with defaults:
  - `onRequestSettings: () -> Unit = {}`
  - `onSetHeartRate: (Boolean, Int, Boolean, Boolean) -> Unit = { _, _, _, _ -> }`
  - `onSetSleepTracking: (Boolean?, Boolean?, Boolean?) -> Unit = { _, _, _ -> }`
  - `onSetSpo2: (Int, Boolean) -> Unit = { _, _ -> }`
  - `onSetStress: (Boolean, Boolean) -> Unit = { _, _ -> }`
  - `onSetStanding: (Boolean) -> Unit = {}`
  - `onSetGoalAlert: (Boolean) -> Unit = {}`
  - `onSetOffWristLock: (Boolean) -> Unit = {}`
  - `onSetNightMode: (Int) -> Unit = {}`
  - `onSetAod: (Int) -> Unit = {}`
  - `onSetSleepMode: (Boolean) -> Unit = {}`
- State: `var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }`, `var detail by rememberSaveable { mutableStateOf<Detail?>(null) }`, `var selectedWorkout by remember { mutableStateOf<WorkoutEntry?>(null) }`, `var selectedSleep by remember { mutableStateOf<SleepEntry?>(null) }`.
- `BackHandler(enabled = detail != null) { detail = null; selectedWorkout = null; selectedSleep = null }`.
- Scaffold bottom bar wrapped in `AnimatedVisibility(visible = detail == null, enter = slideInVertically { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut())`.
- Root content `AnimatedContent(targetState = detail, ...)`:
  - null -> `MainTabs(tab, ...)`.
  - non-null -> `DetailHost(detail, state, selectedWorkout, selectedSleep, ...)`.
  - Enter detail: slide in from right + fade in; exit: slide out left + fade out. Reverse when closing.
- `MainTabs`: `AnimatedContent(targetState = tab)` with fade + small vertical slide; calls `TodayScreen`, `ActivityScreen`, `SleepScreen`, `WorkoutsScreen`, `DeviceScreen` (each is a `@Composable` with its own `LazyColumn`).
- `TodayScreen(state, ready, onConnect, onSyncNow, onOpen: (Detail) -> Unit)`:
  - Header + `ConnectionPill` (Lucide `BluetoothConnected`/`BluetoothOff`, animated color).
  - Activity card -> `onOpen(Detail.STEPS)`, includes animated rings + legend (Steps=STEPS, Calories=CALORIES, Standing=STEPS) and chevron.
  - `MetricTile` heart -> HEART, sleep -> SLEEP, SpO2 -> SPO2, stress -> STRESS.
  - Heart Rate card -> HEART, Steps card -> STEPS, Sleep card -> SLEEP.
- `ActivityScreen(state, onOpen)`: cards for Steps -> STEPS, Calories -> CALORIES, Heart Rate -> HEART, Blood Oxygen -> SPO2, Stress -> STRESS, Recovery (not clickable), Measurements (rows open matching detail). Manual measurement kinds: `HEART_RATE`, `SPO2`, `STRESS`, `TEMPERATURE`, `BLOOD_PRESSURE`.
- `SleepScreen(state, onOpenSleep: (SleepEntry?) -> Unit)`: last night card, 7-night card, history cards; all clickable.
- `WorkoutsScreen(state, onOpenWorkout: (WorkoutEntry) -> Unit)`: summary card + `WorkoutCard` clickable.
- `DeviceScreen(...)`: keep current DeviceTab functionality verbatim (permissions, import Mi Fitness logs, scan, config edit, alarms, log). Add Lucide icons to buttons. Add a "Band settings" card with rows (Heart rate, Blood oxygen, Stress, Standing reminders, Sleep tracking, Display and night mode, Sleep mode, Goal alerts, Off-wrist lock) that call `onOpenSettings()`. Add an "Alarms" card/button that calls `onOpenAlarms()`. Keep quick actions and band details.
- Detail screens using `DetailScaffold(title, subtitle, color, icon, onBack, content: LazyListScope.() -> Unit)`:
  - `StepsDetail`: `HeroCard` (steps, goal ring), `RangeSelector`, animated `BarChart` (DAY=hourlySteps, WEEK=last 7 days, MONTH=last 30 days), stats (Distance, Active kcal, Total kcal, Standing, Active min, Average), daily history rows.
  - `HeartDetail`: hero latest/avg bpm, DAY/WEEK, animated `LineChart` (DAY=today minutes, WEEK=daily avg points at noon), stats Resting/Average/Min/Max, recent manual HEART_RATE readings.
  - `SleepDetail`: last night/selected entry, score ring, stage bar, legend, timeline, 7-night chart, stats (Deep, Light, REM, Awake, Avg HR, Avg SpO2), history.
  - `Spo2Detail`: hero avg %, DAY/WEEK line chart, avg/min/max, manual SPO2 readings.
  - `StressDetail`: hero avg, DAY/WEEK line chart, avg/min/max, manual STRESS readings.
  - `CaloriesDetail`: hero active kcal, DAY/WEEK/MONTH bars (hourly kcal for day), stats Active/Total/Standing/Distance.
  - `WorkoutDetail`: sport icon/name, date, duration, stats grid (distance, calories, avg HR, max HR, pace/speed, cadence, ascent, load, aerobic, anaerobic, VO2 max, recovery, steps), HR zones bars if `hrZones` is not empty.
  - `BandSettingsDetail`: uses `state.settings`; `SettingsCard` sections with `SettingSwitch` and `ChoiceChips`:
    - Heart rate: switch, interval chips `0="Smart", 1="1 min", 10="10 min", 30="30 min"`, high alert switch, low alert switch.
    - Sleep tracking: advanced switch, breathing quality switch, respiratory rate switch (only if non-null).
    - Blood oxygen: mode chips `0="Off", 1="During sleep", 2="All day"`, low alert switch.
    - Stress: all-day switch, relax reminder switch.
    - Standing reminders: switch.
    - Goal alerts: switch.
    - Off-wrist lock: switch.
    - Raise to wake: switch.
    - Night mode: mode chips `1="Off", 2="Sunset", 3="Schedule"`.
    - Always-on display: mode chips `2="Off", 3="Smart", 1="Schedule"`.
    - Sleep mode: switch.
    - If settings are null, show "Reading settings from the band…" and a Reload button that calls `onRequestSettings()`.
    - Only call setters when the matching setting is non-null.
  - `AlarmsDetail`: list of alarms with time, repeat, switch; button "Load alarms" -> `onRequestAlarms()`; toggle -> `onToggleAlarm(alarm, enabled)`.
- Components:
  - `AnimatedValueText(value, fontSize, color, fontWeight)` using `AnimatedContent` fade + slide.
  - `AnimatedRing(progress, color, size, label)` using `Animatable`, `Canvas` arcs.
  - `ActivityRings` with 3 animated rings.
  - `BarChart` with `Animatable` progress (snap to 0 then animate to 1 over ~700 ms, `FastOutSlowInEasing`).
  - `LineChart` with `Animatable`; use `PathMeasure.setPath`, `getSegment(0, length * progress, dst, true)`, `getPosition(length * progress)` for the dot; draw fill with alpha * progress. Parameters `startSec`, `endSec` for week view.
  - `SleepStageBar` / `SleepTimeline` animate scaleX from 0 to 1 with `graphicsLayer { scaleX = ...; transformOrigin = TransformOrigin(0f, 0.5f) }`.
  - `ScoreRing` animated arc.
  - `HealthCard(modifier, onClick: (() -> Unit)? = null, content)`: if clickable, `remember { MutableInteractionSource() }`, `Modifier.pressScale(interaction).clickable(interactionSource, indication = LocalIndication.current, onClick)`, `animateContentSize()`.
  - `Modifier.pressScale(interactionSource)`: `collectIsPressedAsState`, `animateFloatAsState(if pressed 0.97f else 1f, spring(stiffness = Spring.StiffnessMediumLow))`, `graphicsLayer { scaleX = scale; scaleY = scale }`.
  - `MetricTile(title, value, unit, color, icon: ImageVector, onClick, modifier)`: `HealthCard(onClick)`, `IconBadge`, chevron.
  - `IconBadge(icon, color, size)` circle with tinted background + `Icon`.
  - `RangeSelector(selected, onSelect, color)`: animated background/color chips.
  - `ChoiceChips(options: List<Pair<T, String>>, selected: T, color, onSelect)`.
  - `SettingSwitch(title, subtitle, checked, enabled, color, onCheckedChange)` using Material3 `Switch`.
  - `SettingsCard(title, icon, color, content: @Composable ColumnScope.() -> Unit)`.
  - `StatGrid(items: List<Triple<String, String, Color>>, columns: Int = 2)` and `StatCell`.
  - `HeroCard(color, icon, caption, value, unit, progress, ringLabel)`.
  - `DetailTopBar` with `IconButton` back arrow (`Lucide.ArrowLeft`), title, subtitle, `IconBadge`.
  - `SyncLabel` with rotating `Lucide.RefreshCw` while syncing (`rememberInfiniteTransition`, `animateFloat(0f, 360f, infiniteRepeatable(tween(1100, easing = LinearEasing)))`, `graphicsLayer { rotationZ = angle }`).
  - `ConnectionPill` animated color + Bluetooth icon.
  - Bottom nav icons scale with `animateFloatAsState`.
  - Keep `StatusCard`, `KeyValue`, `PrimaryPill` (optional icon param), `OutlinedPill` (optional icon param), `AppleField`, `SleepHistoryCard` (add onClick), `WorkoutCard` (add onClick), helpers.

### 2. Update `MainActivity.kt`
Pass the new callbacks to `HealthApp`:
- `onRequestSettings = { runCatching { client.requestAllSettings() }... }`
- `onSetHeartRate = { e, i, h, l -> runCatching { client.setHeartRate(e, i, h, l) }... }`
- `onSetSleepTracking = { a, b, r -> runCatching { client.setSleepTracking(a, b, r) }... }`
- `onSetSpo2 = { m, l -> runCatching { client.setSpo2(m, l) }... }`
- `onSetStress = { a, r -> runCatching { client.setStress(a, r) }... }`
- `onSetStanding = { e -> runCatching { client.setStanding(e) }... }`
- `onSetGoalAlert = { e -> runCatching { client.setGoalAlert(e) }... }`
- `onSetOffWristLock = { e -> runCatching { client.setOffWristLock(e) }... }`
- `onSetNightMode = { m -> runCatching { client.setNightMode(m) }... }`
- `onSetAod = { m -> runCatching { client.setAodMode(m) }... }`
- `onSetSleepMode = { e -> runCatching { client.setSleepMode(e) }... }`

### 3. Build and fix
Run the release build command above. Likely issues:
- Lucide dependency resolution (if `icons-lucide:1.1.0` does not resolve on Android, use `com.composables:icons-lucide-android:1.1.0`).
- Compose API signature mismatches (`AnimatedContent` transitionSpec, `PathMeasure`, `animateItem` not used).
- Unused imports are only warnings.
- Copy APK to `BandPro-v0.2.1-release.apk` and bump versionCode 11 / versionName "0.2.1".

### 4. Optional next features (from openmemeband app flow, not started)
Openmemeband app screens (for reference):
- Today: day pager, tiles, readiness card, goals sheet, metric detail (`ui/today/*`).
- Trends: metric charts + info dialogs, sleep screen (`ui/trends/*`).
- Workouts: list, detail, heart zones, sport icons (`ui/workouts/*`).
- Band: alarms, faces/apps, QR codes, tasks, world clocks (`ui/band/*`).
- Band settings: layout/app menu, display lock/off-wrist, navigation, weather/music, AOD (`ui/bandsettings/*`).
- Alerts: notification forwarding, app rules, favourite contacts, quick replies, camera remote (`ui/alerts/*`).
- Settings: profile, connection, health pages, data export, backup, updates, developer (`ui/settings/*`).
- Setup flow (`ui/setup/*`).

Not yet implemented in our app:
- Profile & goals write (`DeviceSettings.userInfo(UserProfile)` exists in protocol).
- Language write (`DeviceSettings.language(code)`).
- Alarms add/edit/delete (we only list/toggle).
- App menu / workout list layout editing (`BandMenu`, `WorkoutList` in protocol).
- Watch faces/apps, notifications, weather, music, camera remote, tasks, world clocks, cycle, QR codes, SOS contacts.
- Data export (CSV/Health Connect), backup/restore.
- Schedule/time editing for standing, raise-to-wake, night mode, AOD, sleep mode (currently only on/off and mode).
- Readiness/training load cards (protocol has `Readiness`, `FitnessFatigue`, `NightlyHrv`, `SleepDays`, `Training` parsers).

## Key protocol facts
- BLE V1: `0051` command read, `0052` command write, `0053` activity data.
- Incoming single-write: `00 00 02 enc payload` (no counter); encrypted payload decrypts with counter 0; ack `00 00 03 00` on same characteristic.
- Chunked start: `00 00 00 enc n`; reply `00 00 01 01`; slices `<u16 i><data>`; done `00 00 01 00`.
- Activity chunk body: `total u16 | num u16 (1-based) | data`; assembled file = `id(7) | pad(1) | body | CRC32(4)`.
- Activity list request: 8/1 `08 08 10 01 52 04 2A 02 08 00`; 8/2 `08 08 10 02`; 8/3 `08 08 10 03 52 09 12 07 <id>`; 8/5 ACK deletes file (do not send).
- Device settings: `DeviceSettings.request(kind)` and `DeviceSettings.write(kind, raw)`. `SettingKind` includes HEART_RATE, SPO2, STRESS, STANDING, RAISE_TO_WAKE, SLEEP_MODE, GOAL_ALERT, OFF_WRIST_LOCK, ALWAYS_ON_DISPLAY, APP_MENU, WORKOUT_LIST, NIGHT_MODE.
- AOD modes: `AodSettings.OFF=2`, `SMART=3`, `SCHEDULED=1`.
- Night mode modes: `NightModeSettings.OFF=1`, `SUNSET=2`, `SCHEDULED=3`.
- HR intervals: `HeartRateSettings.INTERVALS = [0, 1, 10, 30]` (0 = smart).
- SpO2 modes: 0 off, 1 during sleep, 2 all day.

## Important constraints
- Do only what is asked. Keep BLE auth/connection behavior working.
- No new dependencies except the Lucide icon library added for this task.
- Use `HealthCard` style (rounded 20dp, surface color, no shadow).
- Use plain, short English in messages to the user.
- Always tell the user what was built and that BLE/UI was not tested on the phone by the AI.



