# MASTER IMPLEMENTATION PROMPT — Redmi Smart Band Pro (M2101B1)
## Complete custom Android companion app, device integration, activity intelligence and wellness platform

**Revision:** 2.0  
**Research checked:** 16 December 2026  
**Target wearable:** Xiaomi Redmi Smart Band Pro, model **M2101B1**  
**Preferred device bridge:** Gadgetbridge, unless the repository already contains a working and legally maintainable integration.

---

# 0. Mission and upgrade policy

Act as a principal Android engineer, wearable reverse-engineering specialist, BLE/protocol engineer, data engineer, applied sports-science analyst, privacy engineer and product designer.

Upgrade the **existing custom Android application in this repository** into a comprehensive, polished companion experience for the Redmi Smart Band Pro (M2101B1). The app should make the best practical use of the band's sensors, historical records, device controls and phone-side capabilities, while preserving the existing app's architecture and working features.

Do not merely create a health dashboard. Explore the complete device ecosystem: wellness analytics, sleep, activity and sport, device settings, alarms, notifications, music controls, navigation notifications, phone utilities, phone-GPS workout companion features, data export, personalization and carefully gated experimental capabilities.

The product must distinguish three different layers:

1. **What the band physically measures or can do.**
2. **What Gadgetbridge can currently synchronize or control for this exact M2101B1 model and firmware.**
3. **What our Android app can derive, automate or add using phone sensors, Android APIs and user-entered context.**

A feature listed for the wider Xiaomi-protobuf device family is not automatically available on the Redmi Smart Band Pro. A physical sensor is not automatically an accessible data stream. A capability advertised by Xiaomi is not proof that Gadgetbridge exposes it. Verify each layer separately.

## 0.1 Mandatory upgrade ledger — preserve, upgrade, add; do not duplicate

The previous master prompt already contains the following modules. **Do not create a second copy of any of them. Upgrade the existing module in place** with the additions and quality requirements shown here.

| Existing material | Required action in this revision |
|---|---|
| Repository/device audit and capability matrix | Upgrade it to include device-control, communication, sport, phone-GPS, display/watch-face, phone-utility and integration capabilities, not only health data. |
| Gadgetbridge SQLite import, schema discovery, SAF and Auto Export | Upgrade it to ingest SQLite, ZIP, FIT and GPX exports, maintain incremental/idempotent imports, identify per-device records and link workout files with database sessions. |
| Xiaomi-protobuf hardware and support caveats | Upgrade it with the exact M2101B1 hardware profile, the documented experimental status, the distinction between family-level features and model-confirmed features, and a full capability verification procedure. |
| Heart rate, stress, SpO₂, sleep, steps and calories | Retain and improve the existing data-quality, coverage and personal-baseline logic. Do not build duplicate metric pipelines. |
| Daily Readiness score | Upgrade the existing composite with a quality-aware evidence model, missing-signal handling, transparent calculations and a clear wellness-only label. |
| Inverse stress / HRV-like proxy | Retain only as a **Stress Recovery Proxy**. Never rename it to measured HRV or RMSSD. |
| Overnight RHR estimate and HR trend | Upgrade with robust filtering, context-specific baselines, sustained-low estimates and uncertainty display. |
| Sleep stages, sleep regularity and HR curve | Keep these together under one Sleep & Circadian category; extend with chronotype-like schedule observations, sleep debt estimates and sleep consistency only where the source data supports them. |
| SpO₂ trend and desaturation exploration | Upgrade sampling-resolution checks and nightly baseline comparisons. Do not claim clinical ODI, hypoxic burden or sleep-apnea screening from sparse consumer samples. |
| Workout HR, HR recovery, HR drift and training load | Consolidate into one Sports & Training category. Add session detail, splits, route sidecars and FIT/GPX workflow where supported. |
| Movement-break, breathing, routine, caffeine/meal and optional cycle logging | Keep these under Daily Routines & Context, rather than scattering them across health screens. Preserve opt-in privacy controls. |
| Gait, posture, focus and fatigue experiments | Keep only as clearly experimental, data-gated modules. Remove unsupported claims such as gait asymmetry, typing detection or cognitive-focus measurement from simple step/intensity data. |
| Unsupported medical claims and safety boundaries | Retain and strengthen them. No diagnosis, treatment, emergency detection or fabricated measurements. |
| Baselines, UI, privacy, architecture and tests | Upgrade them to cover all newly added device-control and phone-companion modules, not just analytics. |

**New categories added in this revision:**

- Device & Connection Center.
- Notifications, Calls & Communication.
- Music & Media Remote.
- Navigation & Phone-GPS Workout Companion.
- Alarms, Reminders & Haptic Experiments.
- Camera Remote and Find-Phone utilities.
- Watch-face/customization feasibility.
- External integrations and share/export workflows.
- A structured distinction between a Gadgetbridge companion app, a Gadgetbridge fork, and a direct BLE implementation.

Do not show duplicate cards, settings, controls, charts or navigation destinations for features that already exist. Reorganize and extend the current implementation rather than layering a second application over it.

---

# 1. Mandatory project audit before implementation

Before editing code, inspect the repository and the connected wearable integration in full.

1. Inspect the directory structure, Gradle files, AndroidManifest, build variants, application ID, minimum/target SDK, permissions, dependencies, architecture, navigation, design system, database, background work, notification services and all existing wearable code.
2. Identify the actual project stack and follow established conventions. Do not migrate frameworks, rewrite the app or replace functioning modules without a strong reason.
3. Identify whether the current application is:
   - a companion to Gadgetbridge;
   - a reader of Gadgetbridge exports;
   - a fork/build of Gadgetbridge;
   - a direct BLE client; or
   - not yet integrated with the band.
4. Identify the installed Gadgetbridge build/version and package name at runtime. Do not hardcode `nodomain.freeyourgadget.gadgetbridge` as the only possible package because nightly and alternate builds use different package names.
5. Identify the real wearable from Gadgetbridge's `DEVICE` data and the user-confirmed model. Verify model string, device type, firmware, hardware revision if available, address, selected `device_id`, last connection and battery data when exposed. Do not rely only on the Bluetooth advertising name.
6. Request a real Gadgetbridge database export and inspect it read-only. Query `sqlite_master`, `PRAGMA table_info`, indexes, foreign-key information where available, table counts and sample rows. Search for all device records and isolate the M2101B1 device ID.
7. Inspect the exact firmware's settings and activity/workout output. Capture a small test set: one normal day, one sleep session, one walking/running workout, one other sport if available, a stress/SpO₂ night and one device-control test.
8. Review the current Gadgetbridge device-support page, Xiaomi-protobuf page, intent API, source implementation and recent release notes before using any API or protocol constant. Re-check these sources during development because support is evolving.
9. Produce a capability registry with the states defined in Section 4. Keep evidence and test results beside each capability.
10. Then implement the useful verified functions. Do not stop after writing a plan or mockup. If a capability is unknown, implement a disabled/experimental state and a reproducible test harness rather than inventing success.

If no real export is available, implement device discovery/diagnostics and a safe import screen first. Explain what specific export or test is needed. Synthetic records may be used for unit tests but must never appear as the user's real metrics.

---

# 2. Exact device profile: M2101B1

## 2.1 Published hardware profile

Use the following as the starting hardware profile, then verify the connected device and firmware:

- Product: Xiaomi Redmi Smart Band Pro.
- Model: **M2101B1**.
- Processor/platform: Ambiq Apollo 3.5.
- Operating system: proprietary wearable firmware; do not assume Wear OS, Android, Zepp OS or a general-purpose third-party app environment.
- Display: 1.47-inch full-colour AMOLED, 194 × 368 pixels, maximum brightness listed up to 450 nits, always-on display capability advertised by Xiaomi.
- Sensors listed by Xiaomi: 6-axis motion sensor (3-axis accelerometer + 3-axis gyroscope), optical PPG heart-rate sensor, SpO₂ sensor and ambient-light sensor.
- Output/actuator: vibration motor.
- Wireless: Bluetooth 5.0 Low Energy.
- Battery: 200 mAh; Xiaomi advertises up to 14 days typical use and up to 20 days power-saving use under its test conditions. Do not use these laboratory figures as a user-specific battery prediction.
- Water rating: 5 ATM. Xiaomi describes pool/shallow-water suitability. The manual warns against scuba diving/sauna and notes the touchscreen does not support underwater operation. Never encourage underwater touch control or unsafe water use.
- Published activity support: 110+ sport modes and three advertised auto-detection activities: treadmill, outdoor running and outdoor walking.
- Published health functions include continuous heart-rate tracking, stress monitoring, manual and automatic/night SpO₂, sleep tracking, breathing exercises and women's-health/cycle functions.
- Other advertised/companion functions include app/message/call notifications, calendar, alarm, stopwatch, timer, music control, find phone, weather, activity goals, camera remote shutter in supported markets and (on compatible MIUI phones) phone unlock. The MIUI phone-unlock path is proprietary/vendor-dependent; do not assume a general Android third-party API exists for our APK.

No on-band GPS is listed in the official hardware specification. Therefore, treat GPS as a **phone-side capability** unless the actual device proves otherwise. Do not describe route recording as a band sensor feature.

The published sensor list does not specify ECG, blood-pressure sensor, skin-temperature sensor, barometer, compass, microphone, loudspeaker, NFC or standalone GNSS. Treat these as **not present/not documented for this model**. Do not add UI claiming those measurements or capabilities.

## 2.2 Sensor access is not sensor presence

The six-axis IMU is physically present, but do not assume raw accelerometer/gyroscope samples are visible to our APK or exported in Gadgetbridge. A single motion-intensity field, step count or activity label is not raw six-axis data.

The PPG sensor is physically present, but that does not mean the app can access the raw optical waveform or beat-to-beat intervals. Do not infer R-R intervals from ordinary BPM readings.

The SpO₂ sensor can take readings, but the export may contain only intermittent values, not a continuous waveform. Never draw a continuous curve across long sample gaps.

The ambient-light sensor may be used by the device's own display logic. Do not assume Gadgetbridge stores ambient lux values. If not exported, it is unavailable to the app.

The vibration motor exists, but our APK cannot assume an arbitrary custom vibration waveform can be sent to it. Use only documented, validated Gadgetbridge paths and provide a phone-notification fallback.

## 2.3 Xiaomi/Gadgetbridge compatibility status

The current Gadgetbridge device listing describes the Redmi Smart Band Pro as **Mostly supported** and **Experimental**. Pairing requires the Xiaomi authentication token/key flow. The listing explains that the maintainers do not have the device available for full verification, so firmware-specific failures remain possible.

Gadgetbridge's Xiaomi-protobuf documentation lists a broad family of capabilities, but explicitly states that actual feature availability depends on each watch. Treat its feature list as a candidate inventory, not a promise for M2101B1.

The project must record:

- Gadgetbridge version and package name;
- M2101B1 firmware/hardware identifiers;
- pairing/authentication success;
- connection stability;
- sync success by data type;
- exact supported settings;
- exact notification/control commands that work;
- actual exported table/column mappings;
- known data gaps and failures.

## 2.4 Critical live-data limitation

Gadgetbridge lists real-time stats such as steps and heart rate at the application/device-family level, but separately states that **third-party real-time heart-rate access is not supported for Xiaomi-protobuf devices**, even with the vendor app. These are different things.

Therefore:

- Gadgetbridge may display its own current/realtime statistics; that does not authorize our APK to subscribe to a live HR feed.
- Do not invent a live HR broadcast, `ACTION_GENERIC_ACTION`, live PPG callback or external heart-rate service.
- Do not claim live HR-based workout zones, live RSA, live breathwork efficacy or live stress biofeedback from this integration.
- Use completed/synchronized historical records for analytics.
- For workout tracking during exercise, use the phone's own GPS/time/location sensors and show that HR is unavailable live unless a separately verified supported source exists.

## 2.5 Genuine HRV limitation

Inspect actual schema and exported records for valid beat-to-beat R-R interval data. If none exists, mark genuine HRV unavailable. Do not estimate RMSSD, SDNN or pNN50 from averaged heart-rate samples or inverse stress scores.

A proprietary stress score may support a separate **Stress Recovery Proxy**. It is not HRV and must not be presented as RMSSD, vagal tone or a clinical autonomic metric.

---

# 3. Integration strategy: choose the right architecture

The engineering audit must decide which of these approaches best matches the current project. Do not mix them casually.

## 3.1 Preferred: custom app as a Gadgetbridge companion

Use Gadgetbridge as the single BLE connection owner and protocol implementation. Our APK provides a better UI, analytics, reminders, workout companion and optional calls to documented Gadgetbridge APIs.

Responsibilities:

- Gadgetbridge handles pairing/authentication, BLE session, synchronization and supported device commands.
- Our app triggers documented sync/export operations only where supported and permitted.
- Our app imports database/FIT/GPX outputs through Android's Storage Access Framework (SAF) or a deliberately configured auto-export folder.
- Our app stores normalized data in its own private database and computes analytics locally.
- Our app can create phone notifications that Gadgetbridge relays to the band, if generic notifications work on M2101B1.
- Our app may call documented alarms/device-setting APIs after explicit user enablement and device-level capability checks.

**Do not open a second BLE connection to the band while Gadgetbridge owns it.** Do not attempt to read Gadgetbridge's private internal database directly. Do not bypass Android sandboxing or request broad storage access simply to avoid the official export flow.

## 3.2 Optional: build/fork Gadgetbridge as the device layer

If the product requirement is a single branded APK with deeper control, investigate a maintained Gadgetbridge fork or an integration built from its supported modules rather than writing the Xiaomi protocol from scratch.

Before choosing this route:

- Review the Gadgetbridge **AGPL-3.0** license and all notices. Comply with source-distribution and corresponding-source obligations for any distributed modified derivative; obtain legal review for the intended distribution model.
- Identify module boundaries, build variants, signing requirements, package identity, upgrade path, and update strategy.
- Preserve upstream attribution and avoid silently removing privacy/security features.
- Keep device-specific M2101B1 support behind feature flags until tested on real hardware.
- Document how users migrate/restore their existing Gadgetbridge pairing and data.

Do not imply that copying a few protocol classes gives a complete or stable standalone driver.

## 3.3 Direct BLE implementation: separate high-risk research track only

A direct proprietary BLE client would need correct service/characteristic discovery, authentication/token handling, encryption/session state, protobuf framing, sequence numbers, retry/timeout behaviour, firmware-specific command mapping, bonding and reconnection logic.

Do not make this the first implementation. Do not run it concurrently with Gadgetbridge. Do not send guessed characteristic writes or undocumented packets to the user's band. Start with passive inspection and a reproducible lab/test device, then implement only after protocol evidence and safe recovery procedures exist.

## 3.4 Gadgetbridge public intent APIs

Use only documented APIs for the installed Gadgetbridge build. Runtime-detect the package name and verify that the corresponding API is enabled in Gadgetbridge settings.

Candidate documented integration points include:

- Bluetooth connect/disconnect intents and a connected broadcast;
- activity synchronization via `nodomain.freeyourgadget.gadgetbridge.command.ACTIVITY_SYNC`;
- database export via `nodomain.freeyourgadget.gadgetbridge.command.TRIGGER_DATABASE_EXPORT`;
- ZIP export via `nodomain.freeyourgadget.gadgetbridge.command.TRIGGER_ZIP_EXPORT`;
- per-device setting update via `nodomain.freeyourgadget.gadgetbridge.action.SET_DEVICE_SETTING`, only after the user enables it and only for allowlisted keys verified in Gadgetbridge source;
- alarm set/dismiss intents, only if this exact device supports alarms and the intent API is enabled;
- watch-app messaging via `SEND_WATCH_APP_MESSAGE`, only if a compatible third-party watch app is actually installed and the M2101B1 firmware/runtime accepts it;
- optional BLE GATT intent API, for carefully scoped low-level research only.

The generic activity-sync data flags documented by Gadgetbridge include activity, workouts, GPS tracks, SpO₂, stress, heart rate and PAI. The fact that a generic flag exists does not prove the band returns that data. Revalidate constants against the installed version and only request supported types.

Database/ZIP export completion broadcasts documented by Gadgetbridge do not provide an exported file path in their extras. Resolve the output via the user-selected SAF location/auto-export configuration. Do not invent an intent result payload.

Per-device setting intents are powerful and can crash Gadgetbridge or a device when misused. The UI must expose only known-safe, allowlisted setting controls; no arbitrary key/value console in production.

The BLE GATT Intent API provides raw characteristic read/write/notification operations through Gadgetbridge. It does **not** provide Xiaomi-protobuf application semantics, authentication logic or a safe generic band-control API by itself. Do not use it as a shortcut to send guessed Xiaomi commands.

## 3.5 Auto-export and formats

Support the following import sources:

1. SQLite activity database export.
2. Gadgetbridge ZIP backup when the app needs a broader restore/import workflow.
3. FIT export for synchronized workout records; Gadgetbridge can synthesize FIT from parsed workout data for multiple device families, including Xiaomi.
4. GPX export only when a GPS track exists.

A database-only export does not contain all Gadgetbridge data, preferences or GPX files. Keep that distinction clear in setup UI.

---

# 4. Capability registry and device feature discovery

Every feature must be assigned one of these statuses:

- **Verified on this M2101B1:** tested successfully on the user's actual band and firmware with a recorded test result.
- **Published by Xiaomi, not yet verified through Gadgetbridge:** official product capability, but our integration path is unconfirmed.
- **Available if the export proves it:** candidate fields/data types exist in some Xiaomi-protobuf devices; use only if found in this band export.
- **Gadgetbridge family feature, M2101B1 unverified:** common implementation exists, but this band's exact behaviour is unknown.
- **Phone-side feature:** implemented by our APK using Android APIs, not measured or executed by the band.
- **Experimental:** technically possible but not reliable, validated or confirmed for this model.
- **Unavailable/not documented:** no reliable supported way to use it on M2101B1; do not expose as active.

Create a capability registry (database/config) with:

- capability ID and user-facing name;
- category and feature dependencies;
- evidence source and URL;
- device model/firmware/Gadgetbridge version tested;
- tested input/output and timestamp;
- current status and confidence;
- enable/disable flag;
- fallback behaviour;
- reason for unavailable/experimental status.

The registry should drive the UI. Never show a control as working just because its card was designed.

## 4.1 Initial capability classification

| Capability | Starting classification | Implementation rule |
|---|---|---|
| Heart-rate sensor and historical HR tracking | Xiaomi-published; sync depends on GB export | Import available samples; no external live HR assumption. |
| SpO₂ manual/night measurement | Xiaomi-published; sync conditional | Verify sample tables and coverage. |
| Stress tracking | Xiaomi-published; sync conditional | Display source stress values and separate derived proxy. |
| Sleep duration/stages | Xiaomi-published; stages/device export conditional | Verify sleep summary and stage encoding. |
| Steps/calories/activity | Xiaomi-published; sync conditional | Use exact source fields/units. |
| 6-axis accelerometer/gyroscope | Physical sensor confirmed; raw export unverified | No raw-motion claims unless sample arrays exist. |
| Ambient-light sensor | Physical sensor confirmed; export unverified | Do not display lux without actual readings. |
| Vibration motor | Physical output confirmed | Use only verified notification/setting/haptic paths. |
| 110+ sports modes | Xiaomi-published | Verify activity names/data exports; not all produce identical detail streams. |
| Auto-detection: treadmill/run/walk | Xiaomi-published | Do not assume app can start/control auto-detection. |
| Workout details/cadence/speed/SpO₂/HR | GB family-level parsed details | Verify by sport and by M2101B1 export. |
| Training load, VO₂ max, vitality/PAI, body energy | GB family-level activity-sync candidates | Show only actual imported values with source attribution. |
| Genuine R-R HRV | Not documented for this band | Unavailable unless validated R-R intervals are present. |
| Third-party live HR access | Explicitly listed as unsupported for Xiaomi-protobuf | Do not implement as working feature. |
| On-band GPS | Not listed in M2101B1 hardware specs | Use phone GPS; do not claim standalone GPS. |
| Phone notification forwarding | GB family feature | Test app filters, icons, privacy and dismissal. |
| Calendar event sync | GB family feature | Verify actual event delivery/rendering on M2101B1. |
| Stopwatch/timer/clock | Xiaomi-advertised native band functions | The user can use them on the band; custom APK control/sync is unverified. |
| Phone unlock (MIUI) | Xiaomi-advertised, vendor-dependent | Do not attempt to bypass Android lock security; no generic custom-APK API is assumed. |
| Call alerts/reject/replies | GB family feature | Test exact band; never promise voice calling. |
| Music playback controls | GB family feature | Test transport controls and now-playing metadata. |
| Navigation instructions as notifications | GB Xiaomi-protobuf feature | Test icon/text rendering; this is not an on-band map. |
| Device alarms | GB family feature + documented Alarm Intent API | Test alarm set/dismiss and repeat days on M2101B1. |
| Reminders/standing alerts | GB family feature | Test schedule, do-not-disturb behaviour and haptics. |
| Find phone / phone silent mode | GB family feature | Verify exact command route; no UI until proven. |
| Camera remote shutter | Xiaomi-published in supported markets / GB setting candidate | Feasibility test; do not promise until tested. |
| Weather and multiple locations | GB family feature | Show phone/network-provided weather, not a band weather sensor. |
| Watch-face install/management | GB family feature | Verify package compatibility before exposing installer. |
| Third-party watch apps / RPK / Vela JS | Generic Xiaomi-protobuf message path | M2101B1-compatible runtime/install path unverified; experiment only. |
| Phone GPS workout route | Phone-side feature | Implement with Android location permissions/foreground service; band HR remains unavailable live unless verified. |
| Phone alarms mirrored as special alarm UI | Listed missing in Xiaomi-protobuf | Use normal Android notifications or the documented device-alarm API; don't claim phone-alarm sync. |
| Women's health/cycle tracking | Xiaomi-published; Gadgetbridge family cycles are listed missing | Optional local user-entered cycle log; no automatic hormone/phase inference. |
| Skin temperature, BP, ECG, body temperature | Not documented for this model | Do not display as band measurements. |

---

# 5. App information architecture — group related features for a better experience

Build a coherent product, not a long list of unrelated sensor tiles. Use the repository's existing navigation style, but organize the user journey into the following top-level areas. Merge them into existing screens where appropriate.

## 5.1 Today — one daily overview

A concise home screen with:

- Readiness estimate (only when sufficiently supported);
- recovery snapshot;
- last night's sleep duration and timing;
- overnight SpO₂ summary when available;
- current-day steps and activity;
- next workout/goal/reminder;
- sync freshness and battery/device status;
- a small number of high-confidence insights.

Do not put every experimental metric on the home screen. Prioritize the most useful and explainable items. Allow each card to open the relevant detail page.

## 5.2 Health & Recovery

Group the following together:

- heart-rate history and resting-HR trend;
- Stress Recovery Proxy (not HRV);
- daily readiness and component breakdown;
- SpO₂ history and nightly variability;
- workout recovery summaries;
- personal baseline deviations;
- breathing sessions and recovery context.

Use one common date selector, consistent baselines and consistent chart styles. Each metric page must link to the same underlying record and calculation engine.

## 5.3 Sleep & Circadian

Group:

- sleep start/end and total duration;
- available deep/light/REM stage summaries;
- bedtime/wake-time regularity;
- sleep midpoint and weekday/weekend shifts;
- overnight HR shape;
- overnight SpO₂ trend;
- movement/restlessness proxy;
- sleep annotations, wind-down routines and optional smart-alarm feasibility.

Keep experimental movement/HR patterns below the main sleep summary and label them clearly.

## 5.4 Activity & Training

Group:

- daily steps, distance and estimated calories;
- activity goals and active/standing time if available;
- 110+ sport/workout history where parsed;
- workout detail and per-sport charts;
- HR zones only where sample quality and user parameters support them;
- training load, vitality/PAI, VO₂ max and body energy only when source-provided;
- phone-GPS route tracking and route replay;
- FIT/GPX export and sharing;
- workout comparisons, pace/speed, cadence and splits where present.

Do not mix workouts with general sleep or device settings.

## 5.5 Phone Companion

Group all functions whose primary job is controlling or surfacing phone activity:

- notification forwarding/filter guidance;
- call alerts and supported reject/reply actions;
- music/media control;
- navigation instruction relay;
- calendar event notifications/sync where supported;
- phone alarm/reminder integration;
- find-phone action;
- phone silent-mode control;
- camera shutter remote;
- phone-GPS workout companion.

Every control requires a verified integration path and clear setup status.

## 5.6 Device Center & Personalization

Group:

- connection, pairing and sync state;
- device model, firmware and battery;
- heart-rate/SpO₂/stress monitoring configuration where supported;
- sleep detection and sleep-mode schedule;
- standing reminders, goals and goal alerts;
- screen/display options, language and display-item ordering where supported;
- vibration patterns (experimental);
- alarm management;
- watch-face/customization tools;
- firmware/watch-face package diagnostics;
- supported/unsupported feature list and troubleshooting.

## 5.7 Daily Routines & Context

Group:

- guided breathing timer;
- movement breaks;
- hydration reminders (phone-side, user-configurable);
- caffeine/meal timing notes;
- workout effort and perceived recovery notes;
- optional mood/energy notes;
- sleep wind-down and wake routines;
- optional menstrual cycle logs, kept private and disabled by default.

Do not infer these events from band sensor values. They must be user-entered or imported from an explicitly connected source.

## 5.8 Data, Privacy & Integrations

Group:

- import/export history;
- current Gadgetbridge link and permissions;
- data freshness and coverage;
- per-device data source selection;
- Health Connect export, where implemented;
- FIT/GPX share workflow;
- data deletion, personal-data export and baseline reset;
- privacy/permission management;
- capability diagnostics and logs with sensitive data redacted.

For optional Health Connect integration, export only the record types that actually exist and map cleanly (for example heart rate, steps, sleep sessions, exercise sessions and oxygen saturation if the platform/data type and permission are available). Preserve source/device metadata, timestamps and measurement provenance. Do not export the Stress Recovery Proxy as HRV or as a clinical stress measurement. Prevent circular re-imports and duplicate records. Use the current Android Health Connect SDK documentation during implementation because record types, permissions and platform behaviour can change.

---

# 6. Core wellness and health analytics

Upgrade existing modules rather than implementing duplicates.

## 6.1 Heart-rate history and resting HR

If historical heart-rate records are present:

- plot daily/intraday HR samples at their true timestamps;
- distinguish rest, sleep, daytime and workout contexts where possible;
- identify the sampling interval and missing gaps;
- exclude invalid/sentinel values based on observed source behaviour;
- estimate overnight RHR from a sustained low rolling average or robust low percentile, not a single minimum;
- apply movement filtering only if the aligned movement field exists and its meaning is understood;
- retain source average/min/max stats where Gadgetbridge provides them;
- compare with a rolling personal baseline (prefer 14–30 valid days);
- show confidence/coverage and avoid alarming diagnostic language.

Do not label every increase as illness, anxiety, dehydration or overtraining.

## 6.2 Stress Recovery Proxy — not HRV

If `XIAOMI_STRESS_SAMPLE` or a confirmed equivalent exists:

1. Identify valid stress samples and their timestamp resolution.
2. Separate sleep-window stress from daytime stress.
3. Calculate nightly median, mean, range, sample count and coverage.
4. Optionally derive `100 - overnight_mean_stress` as a direction-adjusted proxy for visualization and personal comparison.
5. Compare with a rolling 14–30-night baseline using robust statistics.
6. Label results “within recent range”, “below recent range” or “well below recent range”.

Use the exact label **Stress Recovery Proxy**. Explain that the band's proprietary stress score is not an R-R interval measurement and cannot be converted into a validated RMSSD value.

## 6.3 Readiness estimate (0–100)

Upgrade the existing readiness engine; do not add a second score. Initial product heuristics may use:

| Component | Starting weight | Source | Notes |
|---|---:|---|---|
| Overnight Stress Recovery Proxy | 35% | Stress samples | Personal baseline deviation only. |
| Resting HR trend | 30% | HR samples | Stable overnight estimate and baseline. |
| Sleep duration/timing/stages | 20% | Sleep summary | Stage weighting only if actual stage data exists. |
| Recent training/activity load | 15% | Workout/activity history | Source training load preferred; otherwise transparent app estimate. |

Requirements:

- At least 7 valid nights for an initial calibration state; preferably 14–30 nights for a stable baseline.
- Use median/MAD or another robust approach when data are noisy or outlier-prone.
- Re-normalize weights only when components are missing and the remaining evidence is adequate.
- Show which components are missing and display “limited confidence” where appropriate.
- If there is insufficient coverage, show “Not enough data” rather than a fabricated number.
- Preserve raw component values, normalized weights, baseline period, calculation version and source timestamps.
- A readiness score is a personal wellness summary, not a medical or performance prescription.

## 6.4 SpO₂ analytics

If SpO₂ readings are available:

- show actual time-stamped samples and observed gaps;
- report nightly minimum, median/average (as appropriate), range and sample coverage;
- compare with the user's personal trend;
- make it clear that a wrist consumer sensor can be affected by fit, skin perfusion, movement and other factors;
- compute time below a threshold only if sample frequency supports defensible duration estimates;
- do not interpolate across long gaps;
- do not call sparse samples a clinical Oxygen Desaturation Index (ODI) or sleep-apnea screen.

An exploratory cumulative baseline deviation may be shown only when samples are sufficiently dense, named **SpO₂ deviation trend**, with units, gaps and assumptions documented. Do not call it validated “hypoxic burden”.

## 6.5 Sleep duration, stages and schedule

If sleep records exist:

- total sleep duration and sleep interval;
- bedtime, wake time and sleep midpoint;
- week-to-week and weekday/weekend timing regularity;
- available stage duration and percentages only if valid stage fields are present;
- configurable sleep-duration goal;
- 7/30/90-day trends;
- optional sleep note, caffeine/meal context and wake-quality note.

Xiaomi markets deep/light/REM tracking, but the exact export from this band must confirm which stage records are actually available. Do not treat consumer band stages as equivalent to polysomnography.

## 6.6 Sleep breathing quality and respiratory-rate distinction

The Gadgetbridge Xiaomi-protobuf feature list includes device settings related to sleep breathing quality/breathing-rate monitoring, while its activity-sync missing-features section lists sleep respiratory rate as missing. These are different: an available setting does not prove a respiratory-rate measurement is exported.

The app may help the user inspect/configure a supported monitoring setting. Do not display respiratory rate unless the export contains a valid measurement field and the M2101B1 test confirms it.

## 6.7 Sleep movement/restlessness proxy

If aligned movement-intensity and HR samples exist, show a simple night movement/HR disturbance or restlessness proxy. Avoid claiming EEG micro-arousals, apnea, airway resistance, restless legs syndrome or periodic limb movement disorder.

## 6.8 Overnight heart-rate curve

If the overnight HR sampling is dense enough:

- chart the sleep HR curve;
- find the time of the lowest sustained segment;
- compare early-night/late-night patterns across the user's history;
- show “earlier/later low-HR timing” and “more/less variable” as descriptive trends.

Do not infer cortisol, inflammation, alcohol, late meals or a specific disease from curve shape. Polynomial fitting may be a smoothing/visual aid only, not a medical classification.

## 6.9 Multi-signal observations

A multi-signal engine can detect combinations such as an unusual overnight RHR + unusual stress score + lower SpO₂ relative to the user's own baseline. The output must say **“several metrics differed from your recent range”**, list the exact values, coverage and context, and suggest reviewing fit, sleep, recent exercise or other user-entered context.

Do not classify the pattern as viral infection, immune activation, alcohol, anxiety, burnout or a pre-illness state.

---

# 7. Sports, workout and performance analytics

## 7.1 Workout ingestion

Use the Gadgetbridge activity sync/export as the primary band workout source. Inspect all candidate summary/details files and workout tables. The Xiaomi-protobuf documentation describes per-workout HR, cadence/stroke rate, speed, steps and SpO₂ for selected sport categories (for example treadmill, indoor/outdoor cycling, rowing, elliptical and walking). That family-level list is not a guarantee for every M2101B1 sport mode.

For every activity type, record:

- whether a summary exists;
- whether detailed time-series records exist;
- exact fields and units;
- sample interval and gaps;
- whether a GPS track exists;
- whether FIT export is generated from original or synthesized records;
- whether the workout can be linked with a phone-side route.

## 7.2 Per-workout analysis

Show only available measurements:

- type, start time, elapsed duration;
- steps, distance, estimated calories;
- average/max/min HR if present;
- pace/speed and splits if present;
- cadence/stroke rate if present;
- SpO₂ if present;
- time-series charts and lap/interval details where exported;
- source training load, VO₂ max, PAI/vitality and body energy only if the source provides them.

Never synthesize a missing workout variable from unrelated fields. Calories are wearable estimates, not laboratory measurements.

## 7.3 HR zones and training load

If workout HR time-series are dense and credible, calculate descriptive time-in-zone estimates using a user-confirmed maximum/resting HR or a clearly labelled configurable estimate. Do not use an age formula as if it were a measured maximum HR.

If Gadgetbridge exports source training load, display it as source data. If the app computes its own training-load proxy, name it explicitly, describe the method, show limitations and keep it separate from the wearable's value.

## 7.4 Heart-rate recovery after exercise

When reliable workout-end timing and sufficiently fine HR samples exist, calculate post-workout HR changes around defined intervals (e.g. 60/120 seconds). If samples are minute-level, sparse or discontinuous, show an approximate trend or omit exact intervals. Do not apply universal diagnosis cutoffs.

## 7.5 Heart-rate drift / aerobic efficiency observations

For sufficiently long steady workouts with reliable HR and speed/pace or workload data, compare early-session and late-session HR at a similar workload. Report an exploratory HR drift percentage or delta. Steps alone are not a reliable mechanical workload measure.

Do not use `HEART_RATE / STEPS` as myocardial efficiency, stroke volume or a direct hydration marker.

## 7.6 Cadence, gait and fatigue

If actual per-workout cadence and speed are provided, compare cadence/pace stability over the session and against the user's own history. Do not claim gait asymmetry, limp detection, fall detection or neuromuscular fatigue from scalar activity intensity or total steps.

True gait asymmetry requires suitable raw motion signals, validated sensor placement and a validated algorithm. The mere presence of a 6-axis sensor does not mean this app receives those signals.

## 7.7 Pool and water sports

The band is rated 5 ATM and Xiaomi advertises pool/shallow-water modes. Use exported swim/water workout summaries if they exist. Do not encourage diving, sauna or underwater touchscreen use. Do not claim stroke analytics, lap lengths or swim efficiency without actual exported fields.

## 7.8 Phone-GPS workout companion — high-value new feature

Because on-band GPS is not listed in the M2101B1 hardware specifications, build an optional **phone-side GPS tracker** for outdoor run, walk, hike and cycling:

- request foreground location permission and, only when needed and justified, background location;
- use a foreground service with a persistent, clear tracking notification during an active workout;
- capture phone GNSS location/time and optional altitude/accuracy if available;
- calculate route, elapsed time, distance, pace/speed, splits and elevation estimates with accuracy thresholds;
- pause/resume, auto-pause only if the phone movement source is reliable, and allow manual correction;
- preserve raw location samples and horizontal accuracy; filter implausible GPS jumps;
- store route locally and show a map only after the user starts an outdoor GPS activity;
- allow route export to GPX and workout export to FIT where a correct FIT data model is available;
- combine the phone route with the band workout summary after sync using time overlap and user confirmation;
- never invent live band heart rate. Show “Band HR not available live through current third-party integration” unless an independent verified route is discovered.

Investigate whether Gadgetbridge can send phone GPS to this exact model during workouts, but keep it optional and do not depend on it. The phone GPS workout must still work as a phone-only feature.

## 7.9 FIT/GPX and third-party sharing

Support file sharing using Android's Sharesheet. FIT may be synthesized by Gadgetbridge for supported parsed Xiaomi workouts. GPX exists only for workouts with GPS tracks. Do not label a FIT summary with no route as GPS data. Offer Strava or other third-party sharing only through supported account authorization/API or standard file-sharing; do not scrape user accounts or automate private companion apps.

---

# 8. Phone Companion: communication, remote controls and utilities

This category is a major new expansion. Implement each capability through Gadgetbridge or an Android API only after device-specific testing.

## 8.1 Notifications and app alerts

Gadgetbridge can forward Android notifications to supported gadgets and configure per-app allow/block filters, replacements and privacy masking. On M2101B1:

- verify whether app, SMS and call notifications display reliably;
- test title/body truncation, emoji, icons, grouping and dismissal;
- test phone-screen-on/off behaviour and notification throttling;
- provide setup instructions for Android notification access, including Android-version-specific restricted-settings steps where relevant;
- use Gadgetbridge as the single notification bridge. Do not create a second notification-listener service in our app unless there is a clear need and duplicate notifications are prevented;
- recommend privacy replacements for banking, OTP, private-message and sensitive app notifications;
- let users choose apps to relay through Gadgetbridge's own settings.

Our app may generate its own local notification (e.g. a movement reminder or workout status), which Gadgetbridge may relay to the band if normal notification forwarding is enabled. Do not pretend this is a custom band-app interface.

## 8.2 Calls and quick replies

The Xiaomi-protobuf feature family lists incoming-call notifications, ignore/reject calls, reject-with-SMS and canned replies, but actual model support must be tested.

- Determine which call actions M2101B1 can actually show/perform.
- Show only verified actions.
- Do not claim the band can answer calls with voice, use a microphone or act as a speakerphone.
- Treat contacts upload as unavailable unless the exact device is listed as supported; Gadgetbridge's generic list names newer Redmi Watch models for contacts, not this band.
- Treat SMS quick replies as a conditional protocol feature; do not show reply buttons unless the band supports them in practice.

## 8.3 Music and media remote

Gadgetbridge can send currently playing media information to compatible gadgets and use band controls for play/pause/previous/next; advanced metadata or volume controls may require Android notification/media access and compatible media apps.

Test on M2101B1:

- play/pause;
- next/previous;
- track title/artist metadata;
- volume control if supported;
- behaviour across Spotify, YouTube Music, local players and Android media sessions;
- lock-screen and background behaviour.

Our APK may also offer a phone-side media panel using Android MediaSession/MediaController APIs, but this does not give the app direct control of band firmware. Keep media features grouped in Phone Companion.

## 8.4 Navigation instruction relay

Gadgetbridge documents Xiaomi-protobuf navigation instructions as notifications with instruction icons. Implement a navigation relay only after verifying actual display on M2101B1:

- integrate with supported navigation-app notifications or a legitimate navigation SDK/API;
- display concise next-turn text and distance where the band renderer allows;
- do not promise an interactive map, touch route selection, continuous GPS screen or on-band map;
- support stop/cancel state and avoid stale turn notifications;
- keep phone navigation as the source of truth.

## 8.5 Device alarms and phone alarms

Gadgetbridge has a documented Alarm Intent API for third-party apps to set and dismiss alarms on a device, subject to device alarm support and explicit per-device API enablement.

If M2101B1 passes the test:

- implement a simple alarm editor in our app;
- support hour/minute and repeat days;
- assign a unique app-owned title to each alarm;
- dismiss only alarms owned by our app using title matching;
- never use the destructive “dismiss all” mode silently;
- detect failure/no free slot and explain it;
- keep Gadgetbridge/device settings as source of truth and reconcile state after sync when available.

Gadgetbridge's Xiaomi-protobuf missing-features list includes sending phone alarms to the watch. Do not assume an Android alarm-clock event automatically becomes a native band alarm. A reliable fallback is a normal Android notification at alarm time, relayed through Gadgetbridge if notifications are enabled.

## 8.6 Reminders, standing alerts and quiet hours

Use supported device reminder/standing-reminder features where confirmed. Add app-side schedules for water, movement, breaks, medications only if the user explicitly wants them, or routine tasks. Keep all reminders:

- user-configurable;
- snoozable;
- disabled by default when sensitive;
- aware of quiet hours, sleep schedule and DND;
- rate-limited to prevent notification fatigue.

Do not claim a phone-side reminder is a watch-native haptic reminder unless verified.

## 8.7 Find phone and phone silent mode

Gadgetbridge's Xiaomi-protobuf family list includes find phone/watch and phone silent mode from the watch. Verify whether the exact band exposes these actions. If the band can trigger a find-phone event, confirm the phone rings/vibrates under supported Android background conditions. Provide a test button inside a diagnostics flow only after the actual event/command exists.

Do not implement fake controls that only animate in the APK.

## 8.8 Camera remote shutter

Xiaomi advertises camera remote shutter in some markets and Gadgetbridge lists a camera-remote setting. Treat exact M2101B1 behaviour as a feasibility test.

Potential product design:

- Our phone app opens a CameraX preview and keeps a clear foreground camera session.
- A verified band shutter event triggers the phone camera capture.
- If Gadgetbridge exposes no usable event route, mark the remote shutter unavailable rather than inventing a callback.
- Do not use hidden/background camera capture, bypass camera indicators or capture without a visible user-initiated session.
- Offer an on-screen shutter/volume-button fallback.

## 8.9 Phone silent-mode control

If the band-to-phone silent-mode command works through Gadgetbridge, show its real state and explain Android Do Not Disturb/ringer restrictions. Request only the relevant policy access. Never silently change system notification or call settings.

## 8.10 Calendar, clock, stopwatch and timer experience

Xiaomi advertises calendar, clock, alarm, stopwatch and timer functions, and Gadgetbridge lists calendar-event sync for Xiaomi-protobuf devices. Validate each on M2101B1. If calendar events are supported, show concise event notifications and avoid sending duplicate reminders already delivered by Android Calendar. Treat the band's built-in stopwatch/timer as native on-device tools; our APK may provide phone-side timers and reminder notifications, but do not assume it can remotely open or control the band's native timer UI.

## 8.11 Phone unlock (MIUI) — vendor-only feasibility note

Xiaomi lists phone unlock for MIUI in some market specifications. This is vendor/OS-specific, not a general wearable API. Do not attempt to bypass Android lock security, use accessibility tricks to unlock the phone, or claim support on non-MIUI devices. Only investigate if Xiaomi documents a supported interface for the exact phone/OS combination. Otherwise mark unavailable to our custom APK.

---

# 9. Device Center: settings, goals, firmware and personalization

## 9.1 Device & connection panel

Display:

- connected/disconnected/connecting state;
- last successful sync time;
- battery percentage if available;
- model and firmware identifiers;
- Gadgetbridge version;
- selected M2101B1 device record;
- data freshness and export status;
- diagnostics and retry path.

Do not expose the raw Bluetooth address on the primary screen. If needed for diagnostics, place it behind an advanced details action and redact it from logs/screenshots.

## 9.2 Sensor/monitoring settings

The Xiaomi-protobuf family setting list includes candidates for:

- heart-rate monitoring enablement/interval;
- sleep detection;
- sleep breathing-quality/breathing-rate setting;
- high/low heart-rate alerts and irregular-rhythm alert;
- SpO₂ all-day/during-sleep monitoring and low alert;
- stress monitoring and relaxation reminder;
- sleep-mode schedule;
- standing reminder and DND period.

For each setting:

1. Verify the M2101B1 UI and Gadgetbridge source preference key.
2. Read current state if a reliable read path exists; otherwise label state unknown rather than assuming.
3. Change only through a documented safe control.
4. Explain battery impact when changing frequent monitoring or always-on features.
5. Confirm after the device responds or next sync; do not show success before acknowledgement.
6. Provide revert/default option.

Never use undocumented key strings or expose a generic free-form settings editor to ordinary users.

## 9.3 General settings and goals

Gadgetbridge family settings include profile/user information, activity goals (steps, calories, standing/active time), goal notifications, language, wearing mode, display items and screen-on-on-notifications. Determine exact supported M2101B1 settings. Show only supported controls.

Do not confuse an app-side goal with a band firmware goal. Clearly label where the setting is stored and which component enforces it.

## 9.4 Vibration and haptics

Vibration-pattern configuration is listed as experimental in Gadgetbridge. The app may provide a vibration test only if a stable documented path is found. Keep patterns conservative and user-initiated. Do not send rapid repeated commands or claim a particular haptic cadence until verified on the wrist.

Phone-side vibration is a separate fallback and must be labelled accordingly.

## 9.5 Watch faces and display customization

Xiaomi advertises 50+ watch faces and photo/album-style custom faces through its companion app. Gadgetbridge's Xiaomi-protobuf feature list includes watch-face management/flashing, but the exact M2101B1 package format and compatibility must be verified.

Build a **safe watch-face utility** in stages:

- Phase A: preview a design at the band's 194 × 368 pixel portrait resolution, with safe areas, time/date and visibility checks.
- Phase B: prepare a background image or photo suitable for the official photo-face workflow and provide clear handoff/setup instructions.
- Phase C: support import/installation only for a known-compatible, correctly signed/formatted package verified for this exact model/firmware and supported Gadgetbridge version.
- Never flash a random `.bin`, `.rpk`, firmware or package just because the extension looks correct.
- Preserve the current watch face and provide backup/recovery guidance before any install operation.

Do not claim the band can run arbitrary custom apps. The proprietary operating system is not a general Android/Zepp OS runtime.

## 9.6 Third-party watch apps and RPK/Vela JS feasibility

Gadgetbridge has a generic Xiaomi-protobuf watch-app messaging path for installed third-party RPK/Vela JS quick apps. That does not prove M2101B1 can install or execute such apps.

Research only if a compatible runtime/package is confirmed:

- identify firmware package/runtime compatibility;
- determine whether watch-app install is actually supported for this device;
- verify app ID and message payload semantics;
- build a tiny harmless test app only if documented and recoverable;
- test communication both ways if a receive path exists;
- document that phone-to-watch messaging is not the same as a general-purpose app platform.

If no compatible runtime exists, mark the feature unavailable and focus on notifications, watch-face design and phone-side widgets.

## 9.7 Firmware and low-level package safety

Firmware parsing/install is listed as incomplete or limited in Gadgetbridge's Xiaomi-protobuf documentation. Do not include a one-click firmware flasher in the normal app.

Any future firmware research must be isolated behind developer mode, require a verified model/firmware match, check package integrity, preserve backups, prevent interruptions and include a recovery plan. Never install firmware from an untrusted source or downgrade/flash based on a guess.

---

# 10. Daily Routines, personal context and optional wellness tools

Keep these together under **Daily Routines & Context**. They are phone-side experiences, not new band measurements.

## 10.1 Guided breathing

The band has a built-in breathing exercise feature according to Xiaomi's product material. Preserve the ability for the user to launch that native feature manually. Do not assume our APK can launch the band's breathing screen or read a breathing-session result unless a supported command/data source is proven.

Also create a calm phone animation/timer with configurable duration and inhale/exhale pace (e.g. 2–5 minutes). Give clear opt-in reminders. Do not depend on live band HR or custom haptics.

If historical HR samples bracket a session, show a coarse before/after observation only if the sampling resolution supports it. Do not call it RSA, vagal tone or real-time HRV improvement.

## 10.2 Movement and sedentary prompts

Use reliable steps/activity timestamps to estimate a low-movement streak. Let the user set interval, working hours, snooze and quiet time. If the band data is only synced later, use the phone clock/phone activity for timely reminders and show that historical band activity is retrospective.

Do not create a fake metabolic battery, arbitrary depletion/recharge percentages or claims about lipoprotein-lipase activity.

## 10.3 Meal, caffeine, hydration and perceived-effort notes

Provide small optional quick-log controls for:

- caffeine amount/time;
- meal time and optional meal-size note;
- hydration entry;
- perceived workout effort;
- subjective morning energy/sleep quality;
- optional stress/context note.

Use these to compare personal trends with subsequent sleep/HR/stress. Report correlation, not causation. Never claim the band automatically knows when the user eats, drinks caffeine or consumes alcohol.

## 10.4 Sleep routines and schedule coaching

Use historical bed/wake times to show regularity, schedule drift and user-defined sleep-window goals. Optional wind-down reminders may be scheduled locally. Do not prescribe melatonin/medications or claim exact biological phase from wristband data.

## 10.5 Focus/energy pattern exploration

Summarize time-of-day activity/HR/stress patterns where repeated low-movement samples exist. Name it “Daily Rhythm” or “Activity Pattern”, not cognitive performance, concentration score or measured ultradian rhythm.

## 10.6 Optional menstrual cycle log

If included, keep it off by default and entirely user-controlled. Gadgetbridge currently lists cycle tracking among missing Xiaomi-protobuf features even though Xiaomi advertises women's-health functions. Do not assume this band exports cycle data. Store any user-entered cycle information privately and locally by default, support complete deletion, and never infer ovulation, hormone levels or PMS from wearable signals.

## 10.7 Weather/environment context

Use a weather provider or phone-side context only with consent. Do not imply the band is measuring ambient temperature/humidity just because it has an ambient-light sensor. Prefer coarse location; ask for precise location only when necessary and justified.

---

# 11. Features that must not be fabricated or claimed

Unless future evidence and a validated data source become available, do not build or claim:

- true HRV/RMSSD/SDNN/pNN50 without valid beat-to-beat intervals;
- live third-party HR streaming from this Xiaomi-protobuf device;
- live PPG waveform access;
- real-time RSA or autonomic nervous-system scoring;
- sleep apnea, clinical ODI, clinical hypoxic burden or respiratory diagnosis;
- infection, fever, immune activation or pre-illness prediction;
- anxiety/panic attack detection or mental-health diagnosis;
- burnout, allostatic load or nervous-system exhaustion diagnosis;
- dehydration, heat illness, alcohol, food sensitivity or stimulant detection;
- ECG, blood pressure or arrhythmia diagnosis;
- skin/body temperature measurement from this model;
- on-band GPS or standalone route recording;
- microphone/speaker voice calling or voice assistant;
- NFC payments or transit passes;
- fall detection, gait asymmetry, limping or periodic limb movement detection without raw suitable motion data and validation;
- posture/typing/screen-staring classification from steps and one intensity scalar;
- a continuous SpO₂/HR curve across missing samples;
- arbitrary custom haptic patterns without a verified device command;
- custom watch apps or firmware installation without a proven compatible runtime/package;
- a real-time sleep-stage smart alarm without continuous live stage data and a proven alarm/notification path.

A deviation engine may describe personal signals that differ from the user's own recent range. It must list the measurements, data coverage, limitations and possible non-diagnostic context, without claiming a cause.

---

# 12. Data ingestion, schema and storage correctness

## 12.1 Candidate Gadgetbridge tables

Treat these as candidates only; inspect the real export:

- `DEVICE`;
- `BASE_ACTIVITY_SUMMARY`;
- `XIAOMI_ACTIVITY_SAMPLE`;
- `XIAOMI_STRESS_SAMPLE`;
- `XIAOMI_SPO2_SAMPLE`;
- any workout summary/details tables;
- any device-specific sleep or activity tables;
- `ACTIVITY_DESCRIPTION`, device attributes or metadata tables where relevant.

Older or different versions may use different names (for example `MI_BAND_ACTIVITY_SAMPLE`). Do not assume the names from a past prompt are accurate for the current export.

## 12.2 Candidate fields

Inspect for:

- timestamp and device ID;
- `HEART_RATE`;
- `RAW_INTENSITY`;
- `STEPS`;
- `STRESS`;
- `SPO2`;
- calories and distance;
- sleep start/end/stages;
- workout type/start/end/summary;
- workout time-series HR/cadence/speed/steps/SpO₂;
- training load, VO₂ max, body energy, vitality/PAI;
- GPS/route records.

Only query fields proven by `PRAGMA table_info`. Use a schema adapter and version-aware mapping.

## 12.3 Timestamp correctness

- Determine timestamp units independently for each table/source (Unix seconds, milliseconds or other).
- Normalize instants internally in UTC and display in the user's local timezone.
- Handle sleep sessions crossing midnight, timezone changes, daylight-saving where applicable and device clock drift.
- Preserve original timestamps for audit.
- Infer no sampling interval from a single adjacent pair; use distribution statistics.

## 12.4 Data validation and duplicate prevention

- Filter invalid/sentinel values based on observed device-specific behaviour, not assumptions.
- Preserve valid zeroes where zero is meaningful; do not turn missing/null into zero.
- Identify duplicate records using stable source identifiers where possible; otherwise use a carefully designed composite key.
- Make import idempotent, including partially overlapping exports.
- Keep records separated by device ID and source.
- Handle re-pairing, reset, replaced device and changed address.
- Use parameterized SQL and read-only source access.
- Import large files off the main thread with progress and cancellation.
- Keep a source-file fingerprint, table/column inventory, export time, selected device, import version and row counts.

## 12.5 Data quality and coverage

For each computed metric, retain:

- valid sample count;
- expected/observed sample coverage when inferable;
- median sampling interval and longest gap;
- artefact filtering and transformations;
- baseline period/sample count;
- algorithm version;
- confidence label: Good, Limited or Insufficient.

Never hide gaps behind smoothing. Never infer a measurement from zero-filled missing data.

## 12.6 Example query templates

Use these only after verifying the table and fields exist.

Stress samples during sleep:

```sql
SELECT TIMESTAMP, STRESS
FROM XIAOMI_STRESS_SAMPLE
WHERE TIMESTAMP >= :sleepStart
  AND TIMESTAMP <= :sleepEnd
ORDER BY TIMESTAMP ASC;
```

Heart-rate/activity rows during a selected interval:

```sql
SELECT TIMESTAMP, HEART_RATE, RAW_INTENSITY, STEPS
FROM XIAOMI_ACTIVITY_SAMPLE
WHERE TIMESTAMP >= :startTime
  AND TIMESTAMP <= :endTime
  AND HEART_RATE > 0
  AND HEART_RATE < 255
ORDER BY TIMESTAMP ASC;
```

These are illustrative. Check the actual sentinel values and field semantics from the current export before applying filters.

---

# 13. Baselines, scoring, insights and confidence

## 13.1 Baseline engine

- Initial calibration: 7 valid nights/days for provisional status.
- Preferred history: 14–30 valid nights for most recovery comparisons.
- Keep separate baselines for sleep, daytime rest, workout and overnight metrics.
- Prefer median/MAD or robust percentiles where outliers are common.
- Exclude clearly invalid days, but preserve the reason.
- Do not update a baseline using a low-quality value without recording that choice.

## 13.2 Standardized deviation

A z-score may be used only when the sample count and variance are adequate. If variance is near zero or the baseline is too small, suppress the classification or use robust deviation. Display simple phrases such as “above your recent range”; avoid over-precise decimals.

## 13.3 Insight generation

Each insight must contain:

- what changed;
- which source metrics support it;
- comparison period/baseline;
- sample quality/coverage;
- possible context to review (not a definitive cause);
- an optional benign action such as checking band fit, reviewing sleep consistency or taking an easy day.

Do not generate alarmist or diagnostic copy. No medical triage. If the user reports severe symptoms, direct them to appropriate medical care rather than treating the band as an emergency monitor.

## 13.4 Reproducibility

Store every readiness/insight calculation version, inputs, units, weights, normalized weights, baseline values, thresholds and source record IDs. The user must be able to open “How this was calculated”.

---

# 14. UI/UX, interaction and accessibility requirements

Create a premium, calm and useful native Android experience consistent with the existing brand. Prefer meaningful grouped destinations, clear visual hierarchy and progressive disclosure.

## 14.1 Screen composition

- Today dashboard: only the most useful summary metrics and a clear sync state.
- Health & Recovery: HR, recovery proxy, readiness, SpO₂ and measured-vs-derived clarity.
- Sleep & Circadian: sleep interval/stages, regularity, overnight curves and annotations.
- Activity & Training: steps, workouts, session details, routes and exports.
- Phone Companion: notifications, calls, media, navigation and phone utilities.
- Device Center: pairing, settings, goals, alarms, display, vibration and watch-face tools.
- Daily Routines: breathwork, reminders and manual context logs.
- Data & Privacy: import/export, integrations, permissions, deletion and diagnostics.

Use the current navigation architecture if it already has an equivalent structure. Do not add duplicate top-level tabs just to match this list.

## 14.2 Evidence labels

Every metric/control must be distinguishable as one of:

- **Measured/imported from band**;
- **Band summary supplied by Gadgetbridge**;
- **Calculated by this app**;
- **Phone-derived**;
- **User-entered**;
- **Experimental estimate**.

A single colour palette is not enough. Include a small source label and explanatory detail.

## 14.3 State design

Use distinct states:

- Not paired;
- Gadgetbridge missing;
- Permission required;
- Disconnected;
- Sync in progress;
- Sync failed;
- Waiting for export;
- No data yet;
- Stale data;
- Insufficient samples;
- Calibrating baseline;
- Unsupported by this band;
- Experimental/unverified;
- Ready/verified.

Do not render unsupported as zero, broken or loading forever.

## 14.4 Control feedback

For every device setting/action:

- show the target device;
- show the required permission/setting;
- ask for user confirmation when changing a sensitive setting;
- show pending state;
- report success only after actual acknowledgement or a verified next-sync confirmation;
- present a retry/fallback on failure;
- avoid repeated commands on double taps.

## 14.5 Visualizations

- responsive charts with daily/weekly/monthly ranges;
- accessible labels and readable axis units;
- sample dots for sparse signals rather than misleading continuous lines;
- tap/long-press detail for source/time/sample quality;
- no false precision;
- no alarmist status colours for ordinary deviations;
- keep advanced experimental cards collapsed by default.

## 14.6 Small-screen polish

Design for one-handed use, large tap targets, clear chart labels, safe areas and accessible contrast. Avoid overloading the home screen with dozens of cards. Group related settings behind a single Device Center flow.

---

# 15. Android permissions, background work, security and privacy

- Local processing is the default. No cloud upload of health, location, cycle or notification data without explicit consent and a clear data-flow explanation.
- Use SAF for user-selected files/folders.
- Request Bluetooth/nearby-device, notification-listener, notification-posting, location, camera, Health Connect and exact-alarm permissions only when the relevant feature is used and justified.
- Do not request background location for ordinary health analytics.
- GPS workout tracking must show an active foreground-service notification and an explicit stop action.
- Respect Android background execution limits. Use WorkManager for bounded import/aggregation tasks; do not maintain an always-on polling loop for nonexistent live HR.
- Store tokens/credentials only if absolutely required and use Android Keystore-backed protection. Prefer Gadgetbridge to manage the band's authentication token.
- Never expose Xiaomi auth tokens, encryption keys, phone notification text, precise routes or health values in logs/analytics/crash reports.
- Provide separate controls to delete band imports, phone GPS routes, user-entered context, cycle data and derived analytics.
- Explain that deleting our imported copy does not delete the records from Gadgetbridge or the band.
- Avoid reading all phone notifications in our app if Gadgetbridge already provides forwarding; one notification bridge is safer and simpler.
- For camera remote, camera preview and capture must be visible, user-initiated and foregrounded.
- For Health Connect, request only record types actually used, track source metadata and prevent data loops/duplicate re-imports.

---

# 16. Recommended engineering architecture

Adapt to the repository. Do not force class names if equivalent modules already exist.

## Integration and device layer

- `GadgetbridgeClient`: runtime package/version detection, documented intent calls, permission/setup status and event observation.
- `DeviceCapabilityRegistry`: per-model/firmware feature status and evidence.
- `DeviceRepository`: selected M2101B1 identity and data isolation.
- `DeviceSettingsRepository`: allowlisted settings, state/acknowledgement and rollback.
- `AlarmRepository`: optional supported device alarms and app-owned titles.
- `NotificationSetupGuide`: notification-access and app-filter setup, not a duplicate notification listener.
- `MediaIntegration`: phone MediaSession state and Gadgetbridge guide/diagnostics.
- `PhoneCompanionActions`: verified navigation, find-phone, camera, calendar and silent-mode actions.
- `PhoneCalendarRepository`: calendar permission/query only when the app actually displays or relays event information; avoid duplicate system reminders.

## Data and analytics layer

- `GadgetbridgeImport`: SAF SQLite/ZIP/FIT/GPX ingestion.
- `SchemaInspector`: table/column/index detection.
- `SchemaAdapter`: version/device-aware mapping.
- `WorkoutFileRepository`: FIT/GPX parsing and link to workout summaries.
- `SampleRepository`: HR, steps, activity, stress, SpO₂ and sleep reads.
- `DataQualityEngine`: validation, coverage, gaps and artefacts.
- `BaselineEngine`: per-metric baselines/calibration.
- `ReadinessEngine`: readiness estimate and evidence breakdown.
- `SleepAnalytics`, `RecoveryAnalytics`, `ActivityAnalytics`, `WorkoutAnalytics`, `StressAnalytics`.
- `InsightEngine`: neutral evidence-based personal observations.
- `ContextLogRepository`: meal/caffeine/hydration/effort/routine events.
- `GpsWorkoutService`: foreground phone-GPS tracking.
- `LocalAnalyticsDatabase`: normalized samples, source metadata, calculations and imports.

## UI layer

- grouped destinations described in Section 5;
- reusable metric card with data-source label;
- reusable quality/coverage indicator;
- reusable timeline/chart components;
- reusable action state component;
- capability-aware settings screen;
- diagnostics/import progress screen.

Engineering requirements:

- typed domain models and explicit units;
- parameterized SQL;
- transactions and migrations;
- background parsing;
- incremental recomputation;
- structured but redacted logs;
- robust cancellation/error handling;
- deterministic analytics functions with unit tests;
- no fake data in production;
- no unnecessary dependencies or architecture migration.

---

# 17. Testing and verification plan

Run on a real M2101B1 and record firmware/Gadgetbridge versions. Add automated tests for:

## 17.1 Device/integration tests

1. Pairing/authentication and reconnect.
2. Battery/device-info read where supported.
3. Activity-sync command success/failure/timeout.
4. Database and ZIP export success/failure and output discovery.
5. Notifications from multiple Android apps and sensitive-text replacement.
6. Call alerts, rejection and canned replies where supported.
7. Music transport and metadata.
8. Navigation notification text/icon rendering.
9. Alarm create/repeat/dismiss behaviour and protected personal alarm preservation.
10. Find-phone and phone-silent-mode behaviour.
11. Camera shutter event feasibility.
12. Monitoring settings, activity goals, standing reminders, quiet hours and sleep schedule.
13. Watch-face preview/install feasibility and package rejection safety.
14. Third-party watch-app message feasibility; do not count it as supported unless compatible app installation is proven.
15. Disconnection and re-pairing recovery.

## 17.2 Data tests

1. Actual M2101B1 schema discovery.
2. Multiple wearables in one export; isolate device ID.
3. Timestamp seconds vs milliseconds.
4. Sleep spanning midnight/timezone changes.
5. Duplicate and overlapping exports.
6. Null, sentinel, impossible HR/SpO₂/stress values.
7. Sparse sample intervals and large gaps.
8. Missing sleep stages/stress/SpO₂/workout details.
9. Missing R-R intervals; prove HRV is hidden.
10. FIT/GPX parsing and workout linking.
11. Re-pair/reset/device-address change.
12. Bad/corrupted/unsupported export handling.
13. User deletes data and resets baselines.

## 17.3 Analytics tests

1. Readiness with all components, missing components and inadequate coverage.
2. Calibration with 0, 1, 6, 7, 14 and 30 valid nights.
3. Baseline outliers and near-zero variance.
4. RHR filtering and sparse-sample fallback.
5. Stress proxy clearly kept separate from HRV.
6. SpO₂ trend without interpolation over gaps.
7. Overnight HR curve only when dense enough.
8. HRR and HR drift only when sampling supports the calculation.
9. No diagnosis labels from anomaly patterns.
10. Correct algorithm-version reproducibility.

## 17.4 UX and Android tests

1. Permission denied/revoked states.
2. Android notification access and restricted-settings guidance.
3. Foreground GPS service start/stop and location loss.
4. Battery saver/background restrictions.
5. Notification spam prevention, quiet hours and snooze.
6. Accessibility/contrast/small-screen chart layouts.
7. Feature cards change when capability status changes.
8. No-data/unsupported/experimental/low-confidence states.
9. No duplicate notifications or duplicate imports.
10. Privacy deletion/export flows.

Use synthetic records only as clearly marked test fixtures. Never seed the live app with invented measurements.

---

# 18. Implementation priority and release plan

## Phase 0 — audit and evidence

- Inspect project and existing feature map.
- Verify M2101B1 device identity and current support status.
- Import a real Gadgetbridge database.
- Discover available tables, fields, workout files and settings.
- Create the capability registry and test report.

## Phase 1 — stable foundation

- Robust Gadgetbridge integration and SAF import.
- Device identity, connection/sync status and diagnostics.
- Schema adapter, data validation and idempotent import.
- Today dashboard for actual available measurements.
- Device Center with confirmed connection and monitoring settings.

## Phase 2 — core grouped wellness experience

- HR/RHR trends.
- Stress Recovery Proxy (not HRV).
- Sleep summary/stages/regularity where exported.
- Overnight SpO₂ trends.
- Activity and workout history.
- Personal baselines and transparent readiness.

## Phase 3 — full phone companion

- Notification forwarding setup and privacy guide.
- Media controls/now-playing diagnostics.
- Call alert/reject/replies where supported.
- Navigation instruction relay.
- Alarm Intent API integration if this band accepts it.
- Find-phone, silent-mode and camera-remote feasibility tests.
- Local app notifications for reminders.

## Phase 4 — sports and phone-side capabilities

- Per-workout metrics and charts.
- FIT/GPX import/export/share.
- Phone-GPS running/walking/cycling/hiking companion.
- Route map, splits and post-sync linking.
- Activity patterns and training load with correct provenance.

## Phase 5 — advanced wellness and routine features

- Overnight HR curve.
- Stress-score recovery trend.
- Sleep movement/restlessness proxy.
- HRR/HR drift where data supports it.
- Guided breathing, movement breaks and daily rhythm.
- User-entered meal/caffeine/hydration/workout context.
- Optional private cycle log.

## Phase 6 — advanced device experiments

- Camera shutter command path.
- Phone silent mode/find-phone command path.
- Vibration pattern feasibility.
- Watch-face packaging/installation compatibility.
- RPK/Vela JS app compatibility only if the runtime is proven.
- Direct BLE/fork research only if a real product requirement cannot be met through Gadgetbridge.

Do not delay the stable analytics/device companion release for speculative watch-app or firmware experiments.

---

# 19. Acceptance criteria and final implementation report

The work is complete only when:

1. The existing app builds and its previous working features still function.
2. A real M2101B1 Gadgetbridge export imports without duplicate rows.
3. The app identifies the correct device ID and does not merge another wearable.
4. Every visible metric has a source label, time context and data-quality state.
5. HRV is unavailable unless valid R-R intervals are genuinely present.
6. Live third-party HR is not falsely shown.
7. Phone GPS tracking is clearly labelled as phone-side.
8. Device controls only appear when verified and send real commands.
9. All new modules are grouped into the information architecture in Section 5; no duplicate feature pages/cards exist.
10. Experimental features are off/collapsed by default and explain their uncertainty.
11. Data deletion, export and permission controls work.
12. The app has real-device test evidence and automated regression coverage.

Provide a final engineering report with:

- actual app stack and modules inspected;
- files changed;
- features added/upgraded/left unchanged;
- capability matrix with tested firmware/Gadgetbridge version;
- raw database tables and columns discovered;
- device actions tested and results;
- metrics enabled and disabled with reasons;
- automated and real-device test outcomes;
- limitations and next data needed;
- privacy/permission changes;
- build/install instructions.

Never write “fully supported” unless the exact M2101B1 behaviour was tested. Do not claim a feature is implemented merely because a screen or button exists.

---

# 20. Research references — verify again when implementing

Use primary/vendor sources and current Gadgetbridge documentation first. Pages were checked on **16 December 2026**; documentation and software support may change.

## Xiaomi product and manual sources

1. Xiaomi India — Redmi Smart Band Pro specifications:  
   https://www.mi.com/in/product/redmi-smart-band-pro/specs/
2. Xiaomi Global — Redmi Smart Band Pro specifications:  
   https://www.mi.com/global/product/redmi-smart-band-pro/specs/
3. Xiaomi Global — product features, sport modes, auto-detection, heart rate, SpO₂, sleep and breathing:  
   https://www.mi.com/global/product/redmi-smart-band-pro/
4. Xiaomi India — Redmi Smart Band Pro FAQ, Mi Fitness, SpO₂, tracking, watch faces, custom photo face, water resistance and supported phone integration:  
   https://www.mi.com/in/product/redmi-smart-band-pro/faq/
5. Redmi Smart Band Pro user manual (model M2101B1; mirror):  
   https://media.croma.com/image/upload/v1686510169/Croma%20Assets/Wearable/Wearable%20Devices/User%20Manual/248610_User%20Manual.pdf

## Gadgetbridge model/support and protocol sources

6. Gadgetbridge — Xiaomi wearable device list; Redmi Smart Band Pro support state and pairing requirement:  
   https://gadgetbridge.org/gadgets/wearables/xiaomi/
7. Gadgetbridge — Xiaomi-protobuf common features, activity sync, known limitations and missing features:  
   https://gadgetbridge.org/basics/topics/xiaomi-protobuf/
8. Gadgetbridge — public Intent API (connection, settings, sync, exports, alarms, watch-app messages and BLE GATT):  
   https://gadgetbridge.org/internals/automations/intents/
9. Gadgetbridge — Alarms Intent API:  
   https://gadgetbridge.org/internals/automations/intents/alarms/
10. Gadgetbridge — automatic SQLite/ZIP/GPX/FIT export:  
    https://gadgetbridge.org/internals/automations/auto-export/
11. Gadgetbridge — database schema/data management:  
    https://gadgetbridge.org/internals/development/data-management/
12. Gadgetbridge — music control and now-playing setup:  
    https://gadgetbridge.org/basics/features/music/
13. Gadgetbridge — notification relay and per-app filtering:  
    https://gadgetbridge.org/basics/features/notifications/
14. Gadgetbridge — navigation support:  
    https://gadgetbridge.org/basics/features/navigation/
15. Gadgetbridge — releases/changelog:  
    https://github.com/Freeyourgadget/Gadgetbridge/blob/master/CHANGELOG.md

## Final research discipline

Do not rely on a general Xiaomi-protobuf capability list as proof of M2101B1 support. Re-check current source code and release notes, then test the actual band. Keep vendor-published capabilities, Gadgetbridge implementation, exported data and app-derived features clearly separated throughout the code and UI.

**Final objective:** Build the most capable honest custom companion experience for the Redmi Smart Band Pro M2101B1. Maximize useful health insight, sport tracking, device control and phone integration, but never fabricate a sensor stream, measurement, control response or watch-app capability. Group related functionality into intuitive experiences, upgrade existing implementations instead of duplicating them, and make every enabled feature demonstrably work on the actual device.
