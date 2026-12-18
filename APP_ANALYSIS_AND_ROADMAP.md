# App Analysis & Roadmap — Redmi Smart Band Pro (M2101B1) Companion

**Source:** `Redmi_Smart_Band_Pro_Master_Implementation_Prompt.md` + current repository state  
**App:** `redmi-band-pro-apple/` — Native Android (Kotlin + Jetpack Compose, Material 3)  
**Integration:** Direct BLE V1 protocol (openmemeband), NOT Gadgetbridge  
**Band MAC:** `44:27:F3:4C:A9:D2`  
**Latest build:** `BandPro-v0.3.3-release.apk` (root folder, 34 MB, release build PASSED)

---

## 1. Current Integration Architecture

| Item | Detail |
|------|--------|
| Protocol | BLE V1 (openmemeband) |
| Command read | characteristic `0051` |
| Command write | characteristic `0052` |
| Activity data | characteristic `0053` (chunked) |
| Auth | Xiaomi token/key imported from Mi Fitness logs |
| Connection owner | This APK (direct BLE) |
| Gadgetbridge | NOT used — no SQLite/ZIP/FIT/GPX import, no intent API |

**Constraint:** The app owns the single BLE connection. A second BLE connection to the band must not be opened. Gadgetbridge-only features (notification forwarding, music remote, navigation relay, alarm intent API, find-phone, camera remote via band, calendar sync to band) cannot be added without switching to a Gadgetbridge companion architecture.

---

## 2. What the App Currently Has (v0.3.2, all built)

### Connection & Device
- BLE V1 auth/encrypt, connect/disconnect, auto-connect on app open (when MAC + key saved)
- Scan, connect, disconnect, battery read, device info read, sync time to band
- Connection phase UI with 3-step progress (Link / Sign in / Sync)
- Status pill (Connected / Disconnected / connecting color)

### Health Data (band-measured)
- Steps, active kcal, total kcal, distance (motion-based, no GPS)
- Standing hours + standing mask (hour-by-hour)
- Heart rate: avg/min/max + max/min timestamps
- SpO₂: avg/min/max + max/min timestamps
- Stress: daily avg/min/max
- Body energy, training load (day/week), recovery hours, vitality total
- Live stats from BLE notifications

### Sleep
- Sleep entries with start/end, nap flag, source
- 4 stages: deep, light, REM, awake (minutes each)
- Sleep score (computed when stages missing)
- Bedtime, wake time, sleep duration
- Night HR and SpO₂ averages
- Sleep debt vs 480 min goal, bedtime regularity
- Sleep timeline (segments) and 7-night chart
- Hint to enable Advanced monitoring in Mi Fitness for REM stages

### Workouts
- 110+ sport modes with names/emojis
- Duration, distance, active/total kcal, avg/max/min HR
- Pace, speed, cadence, ascent, steps
- VO₂ max, training load, recovery hours, aerobic/anaerobic effect
- HR zones, personal records, auto-detected activities
- Training status (fitness/fatigue/form zone, estimated if load missing)

### Device Settings (V1, write + read)
- Heart rate: on/off, interval (smart/1/10/30 min), high/low alerts
- SpO₂: off/sleep/all-day, low alert
- Stress: all-day, relax reminders
- Standing reminders: on/off, schedule
- Sleep tracking: advanced, breathing quality, respiratory rate
- Always-on display: off/smart/schedule
- Night mode: off/sunset/schedule
- Raise to wake: on/off/schedule
- Sleep mode: on/off + schedule
- Workout list shown/hidden per sport
- App menu items shown/hidden
- Language (write-only, band does not report current)

### Alarms
- Add, edit, delete, toggle enable/disable
- Time picker, repeat (once/daily/Mon-Fri)

### Profile & Goals
- Height, weight, birth year, sex (saved to band via `UserProfile`)
- Step, calorie, standing, moving goals

### Wellness & Analytics
- Recovery score (0–100): sleep score 35% + sleep length 20% + resting HR vs 7-day baseline 20% + training load 15%; HRV 40% only if RR beats arrive
- Level: Ready / Steady / Take it easy
- HRV: nightly RMSSD only when RR beats present in all-day sleep file; hidden otherwise (never faked)
- Insights engine (top 3 on Summary): resting HR change, sleep vs goal, goal progress, days with data
- Streaks: steps, calories, standing
- Weekly report (7-day vs previous, shareable text)
- Trends page: 7-day charts for steps, calories, resting HR, SpO₂, stress, sleep

### Phone-Side Features
- Guided breathing timer (inhale/hold/exhale animation)
- Manual cycle log (private, on-phone only; period start logging, next period + fertile window predictions)
- Health Connect sync: steps, active calories, HR, SpO₂, sleep (stages when present)
- CSV export to Downloads/BandPro
- JSON backup & restore
- Home screen widgets (today rings, last night sleep, goal reached, bedtime reminder)
- Phone notifications (goal reached, daily summary)

### UI / UX
- 5 bottom tabs: Summary, Activity, Sleep, Workouts, Device
- Detail pages: Steps, Heart, Sleep, SpO₂, Stress, Calories, Workout, Recovery, HRV (conditional), Trends, Calendar, Cycle, Report, Band Settings, Alarms, Quick Actions, Profile, Language, Export
- Animated cards, rings, charts, progress bars, staggered insights
- Lucide icons throughout
- Empty states for all missing data (no fake data)
- Source labels on metrics (measured/imported vs calculated vs phone-derived vs user-entered)
- Blood pressure: REMOVED (never shown, per user rule)

---

## 3. What CAN Be Done With Current Direct BLE (No Gadgetbridge Needed)

These are implementable now using the existing V1 protocol and phone-side Android APIs:

| Feature | Implementation | Status |
|---------|---------------|--------|
| Phone-GPS workout companion | Foreground service, phone GNSS, route/pacing/splits, GPX export, FIT export, post-sync time-overlap linking with band summary | Can build now |
| Daily Routines & Context | Movement breaks, hydration, caffeine/meal notes, perceived effort, mood/energy notes (user-entered, phone-side) | Can build now |
| Weather context | Phone-side weather API with consent, coarse location | Can build now |
| Guided breathing | Phone animation/timer (already built as dialog) | Done |
| Cycle tracking | Manual period log, private on phone (already built) | Done |
| Health Connect export | Steps, kcal, HR, SpO₂, sleep stages (already built) | Done |
| CSV / JSON backup & restore | Already built | Done |
| Widgets + phone notifications | Already built | Done |
| Device settings | All V1 setting kinds already implemented | Done |
| Alarms | Add/edit/delete/toggle via V1 (already built) | Done |

---

## 4. What CANNOT Be Done With Direct BLE (Needs Gadgetbridge Companion)

Per the Master Prompt, these require Gadgetbridge as the BLE owner. They cannot be added to the current direct-BLE APK without a major architecture rewrite:

| Feature | Why It Needs Gadgetbridge |
|---------|--------------------------|
| Notification forwarding to band (app alerts, SMS, calls) | Gadgetbridge owns the notification listener bridge |
| Call alerts / reject / quick replies to band | Gadgetbridge intent API + BLE command path |
| Music/media remote to band | Gadgetbridge media-session integration |
| Navigation instruction relay to band | Gadgetbridge navigation notification path |
| Alarm Intent API (set/dismiss alarms on band) | Gadgetbridge alarm intent API |
| Find phone / phone silent-mode from band | Gadgetbridge command path |
| Camera remote shutter via band | Gadgetbridge camera event route |
| Calendar event sync to band | Gadgetbridge calendar sync |
| Gadgetbridge SQLite/ZIP/FIT/GPX import | Reads Gadgetbridge's own database/exports |
| Gadgetbridge device settings via intent API | Gadgetbridge `SET_DEVICE_SETTING` intent |

---

## 5. Information Architecture — Grouping Related Features (Master Prompt Section 5)

To enhance user experience, the app should organize features into top-level areas rather than a flat list. Related functions should be grouped so the user journey is coherent:

### 5.1 Today — One Daily Overview
- Recovery estimate (when sufficiently supported)
- Last night's sleep duration and timing
- Overnight SpO₂ summary when available
- Current-day steps and activity
- Next workout / goal / reminder
- Sync freshness and battery/device status
- Small number of high-confidence insights

### 5.2 Health & Recovery
- Heart-rate history and resting-HR trend
- Stress Recovery Proxy (not HRV)
- Daily readiness and component breakdown
- SpO₂ history and nightly variability
- Workout recovery summaries
- Personal baseline deviations
- Breathing sessions and recovery context

### 5.3 Sleep & Circadian
- Sleep start/end and total duration
- Deep/light/REM stage summaries
- Bedtime/wake-time regularity
- Sleep midpoint and weekday/weekend shifts
- Overnight HR shape
- Overnight SpO₂ trend
- Movement/restlessness proxy
- Sleep annotations, wind-down routines

### 5.4 Activity & Training
- Daily steps, distance, estimated calories
- Activity goals and active/standing time
- Sport/workout history (110+ modes)
- Workout detail and per-sport charts
- HR zones where sample quality supports them
- Training load, vitality/PAI, VO₂ max, body energy (source-provided only)
- Phone-GPS route tracking and route replay
- FIT/GPX export and sharing
- Workout comparisons, pace/speed, cadence, splits

### 5.5 Phone Companion
- Notification forwarding/filter guidance (needs Gadgetbridge)
- Call alerts and supported reject/reply actions (needs Gadgetbridge)
- Music/media control (needs Gadgetbridge)
- Navigation instruction relay (needs Gadgetbridge)
- Calendar event notifications/sync where supported (needs Gadgetbridge)
- Phone alarm/reminder integration
- Find-phone action (needs Gadgetbridge)
- Phone silent-mode control (needs Gadgetbridge)
- Camera shutter remote (needs Gadgetbridge)
- Phone-GPS workout companion

### 5.6 Device Center & Personalization
- Connection, pairing and sync state
- Device model, firmware and battery
- HR/SpO₂/stress monitoring configuration
- Sleep detection and sleep-mode schedule
- Standing reminders, goals and goal alerts
- Screen/display options, language, display-item ordering
- Vibration patterns (experimental)
- Alarm management
- Watch-face/customization tools
- Firmware/watch-face package diagnostics
- Supported/unsupported feature list and troubleshooting

### 5.7 Daily Routines & Context
- Guided breathing timer
- Movement breaks
- Hydration reminders (phone-side, user-configurable)
- Caffeine/meal timing notes
- Workout effort and perceived recovery notes
- Optional mood/energy notes
- Sleep wind-down and wake routines
- Optional menstrual cycle logs (private, disabled by default)

### 5.8 Data, Privacy & Integrations
- Import/export history
- Current Gadgetbridge link and permissions (N/A for direct BLE)
- Data freshness and coverage
- Per-device data source selection
- Health Connect export
- FIT/GPX share workflow
- Data deletion, personal-data export and baseline reset
- Privacy/permission management
- Capability diagnostics and logs with sensitive data redacted

---

## 6. Capability Registry — M2101B1 (Starting Classification)

| Capability | Classification | Rule |
|------------|---------------|------|
| Heart-rate sensor + historical HR | Xiaomi-published; sync depends on BLE export | Import available samples; no live HR assumption |
| SpO₂ manual/night | Xiaomi-published; sync conditional | Verify sample tables and coverage |
| Stress tracking | Xiaomi-published; sync conditional | Display source stress values + separate derived proxy |
| Sleep duration/stages | Xiaomi-published; stages conditional | Verify sleep summary and stage encoding |
| Steps/calories/activity | Xiaomi-published; sync conditional | Use exact source fields/units |
| 6-axis IMU | Physical sensor confirmed; raw export unverified | No raw-motion claims unless sample arrays exist |
| Ambient-light sensor | Physical sensor confirmed; export unverified | Do not display lux without actual readings |
| Vibration motor | Physical output confirmed | Use only verified notification/setting/haptic paths |
| 110+ sports modes | Xiaomi-published | Verify activity names/data exports |
| Auto-detection: treadmill/run/walk | Xiaomi-published | Do not assume app can start/control auto-detection |
| Genuine R-R HRV | Not documented for this band | Unavailable unless validated R-R intervals present |
| Third-party live HR access | Explicitly unsupported for Xiaomi-protobuf | Do not implement as working feature |
| On-band GPS | Not listed in M2101B1 hardware specs | Use phone GPS; do not claim standalone GPS |
| Phone notification forwarding | Gadgetbridge family feature | Requires Gadgetbridge (not available in direct BLE) |
| Calendar event sync | Gadgetbridge family feature | Requires Gadgetbridge |
| Call alerts/reject/replies | Gadgetbridge family feature | Requires Gadgetbridge |
| Music playback controls | Gadgetbridge family feature | Requires Gadgetbridge |
| Navigation instructions | Gadgetbridge Xiaomi-protobuf feature | Requires Gadgetbridge |
| Device alarms | Gadgetbridge family + Alarm Intent API | Requires Gadgetbridge |
| Find phone / phone silent mode | Gadgetbridge family feature | Requires Gadgetbridge |
| Camera remote shutter | Xiaomi-published in supported markets | Requires Gadgetbridge feasibility test |
| Weather | Phone-side feature | Phone/network-provided, not band sensor |
| Watch-face install | Gadgetbridge family feature | Verify package compatibility |
| Phone GPS workout route | Phone-side feature | Implement with Android location permissions |
| Women's health/cycle | Xiaomi-published; GB cycles missing | Optional local user-entered log only |
| Skin temp, BP, ECG, body temp | Not documented for this model | Do not display as band measurements |

---

## 7. Features That Must NOT Be Fabricated or Claimed

Unless future evidence and a validated data source become available, do not build or claim:
- True HRV/RMSSD/SDNN/pNN50 without valid beat-to-beat intervals
- Live third-party HR streaming from this Xiaomi-protobuf device
- Live PPG waveform access
- Real-time RSA or autonomic nervous-system scoring
- Sleep apnea, clinical ODI, clinical hypoxic burden or respiratory diagnosis
- Infection, fever, immune activation or pre-illness prediction
- Anxiety/panic attack detection or mental-health diagnosis
- Burnout, allostatic load or nervous-system exhaustion diagnosis
- Dehydration, heat illness, alcohol, food sensitivity or stimulant detection
- ECG, blood pressure or arrhythmia diagnosis
- Skin/body temperature measurement from this model
- On-band GPS or standalone route recording
- Microphone/speaker voice calling or voice assistant
- NFC payments or transit passes
- Fall detection, gait asymmetry, limping or periodic limb movement detection without raw suitable motion data
- Posture/typing/screen-staring classification from steps and one intensity scalar
- Continuous SpO₂/HR curve across missing samples
- Arbitrary custom haptic patterns without a verified device command
- Custom watch apps or firmware installation without a proven compatible runtime
- Real-time sleep-stage smart alarm without continuous live stage data

---

## 8. Build & Test Notes

**Build command:**
```
cd redmi-band-pro-apple
$env:ANDROID_HOME = "C:\Users\dell\AppData\Local\Android\Sdk"
./gradlew.bat :app:assembleRelease --console=plain -q
```

**Output:** `app/build/outputs/apk/release/app-release.apk` → copied to root as `BandPro-v0.3.3-release.apk`

**Not tested:**
- Not tested on a phone by the AI
- Not tested on the physical Redmi Smart Band Pro band by the AI
- BLE behaviour and UI must be verified by the user on the phone

**User rules (from AGENTS.md / PROGRESS.md):**
- Do NOT copy or deliver a new APK until all phases are complete and the user says so
- Blood pressure is removed — do not build BP cards, pages or charts
- Readiness/Recovery works without HRV; HRV conditional on RR beats
- Do not promise GPS routes or HRV — band has no GPS, HRV needs unconfirmed RR beats
- Add fluid animations with every new interaction (150–350 ms tweens/springs, no new dependencies)
- TEMP raw data export stays until the user's new raw check is reviewed, then remove it
- Never hardcode health values or fake data; show empty state when a field is missing
- Keep BLE auth and connection behavior working; do not change protocol crypto without a clear reason
