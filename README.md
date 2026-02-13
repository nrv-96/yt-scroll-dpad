# yt-scroll-dpad

Android TV helper app that provides a floating D-Pad controller to repeatedly send `DPAD_DOWN` into YouTube TV at a fixed interval.

## Features
- Floating overlay with `DOWN`, `START`, `STOP`, and interval selector (5s–11s)
- Accessibility-backed automation loop with single active timer (never stacks timers)
- Escape safety controls:
  - Double BACK (within 2s)
  - BACK long-press (>1.5s)
  - VOL+ and VOL- pressed together
- Focus-aware dispatch: only sends when YouTube is active, overlay focus is released, and includes retry with focus recovery
- Automatic stop when YouTube loses foreground
- Persisted interval and overlay position

## Build locally
```bash
./gradlew assembleDebug
```
APK output:
`app/build/outputs/apk/debug/app-debug.apk`

## Device setup
1. Install APK on Android TV.
2. Open app and enable accessibility service: **YT Scroll DPad**.
3. Grant draw-over-other-apps permission.
4. Open YouTube TV app.
5. Start floating controller and press **START**.

## Git flow + GitHub Actions APK flow
This repo includes `.github/workflows/build-apk.yml`.

Suggested flow:
1. Create feature branch from `main`:
   ```bash
   git checkout -b feature/overlay-improvements
   ```
2. Commit and push branch.
3. Open PR to `main`.
4. GitHub Actions runs **Build APK** on each push and uploads artifact `yt-scroll-dpad-debug-apk`.
5. Download artifact from the workflow run page and sideload to device.

For release distribution, add a second workflow job for `assembleRelease` + signing secrets.
