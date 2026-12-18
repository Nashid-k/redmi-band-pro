# AI rules for this project

- Read `PROGRESS.md` first. It has the current task, what is done, what is left and the next steps.
- Update `PROGRESS.md` when the AI context is about 70% used, before a large rewrite, or before a long build.
- The update must list: the task, what is done, what is left, the exact next step, files changed, and build/test results.
- Keep BLE auth and connection behavior working. Do not change protocol crypto without a clear reason.
- Follow the "Feature build plan" in `PROGRESS.md`. Tick off items there as they are built. Phase 1 and Phase 2 both start now; features with no data yet must show an empty state.
- Do NOT copy or deliver a new APK until all phases are complete and the user says so. Compile checks are fine.
- Blood pressure is removed: Mi Fitness history is always empty. Do not build BP cards, pages or charts.
- Readiness/Recovery works without HRV (sleep score, sleep duration, resting HR baseline, training load). HRV is conditional: show it only if RR beats appear in the raw check; otherwise hide it and never show a fake value.
- Do not promise GPS routes or HRV: the band has no GPS, and HRV needs RR beats that are not confirmed yet.
- Add fluid animations with every new interaction and page change (press scale, animated expand/collapse, list item enter, animated values, short 150-350 ms tweens/springs, no new dependencies).
- The TEMP raw data export (RawDataAudit + Diagnostics button) stays until the user's new raw check is reviewed, then remove it.
- Never hardcode health values or fake data in UI; show an empty state when a field is missing.
- Build with:
  `cd redmi-band-pro-apple && ANDROID_HOME="$LOCALAPPDATA/Android/Sdk" ./gradlew.bat :app:assembleRelease --console=plain -q`
- The AI cannot test on the physical band. Say clearly what was not tested.
