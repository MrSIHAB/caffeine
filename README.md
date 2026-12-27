<div align="center">

# CAFFEINE

**Minimalist keep-screen-awake utility for Android & Nothing OS.**  
Keep your display awake for `15m`, `30m`, `45m`, `1h`, or `∞` without touching system timeout settings.

[![Version](https://img.shields.io/github/v/release/MrSIHAB/Caffeine?style=for-the-badge&logo=github&color=D71921)](https://github.com/MrSIHAB/caffeine/releases)
[![License](https://img.shields.io/badge/License-MIT-121214?style=for-the-badge)](license.txt)
![GitHub Downloads (all assets, all releases)](https://img.shields.io/github/downloads/MrSIHAB/Caffeine/total?style=for-the-badge&logo=GitHub&color=000)
<!-- [![Offline](https://img.shields.io/badge/Privacy-100%25%20Offline%20%26%20Ad--Free-121214?style=for-the-badge)](docs/privacy.html) -->

[![Support Developer](https://img.shields.io/badge/Support-Patreon%20%26%20Coffee-D71921?style=for-the-badge&logo=buymeacoffee&logoColor=white)](https://bit.ly/m/shoaibhossain)


<br />
<!-- AppGallery -->
<a href="https://appgallery.huawei.com/app/C120050281">
  <img src="https://commons.wikimedia.org/wiki/Special:FilePath/Huawei_AppGallery_Badge_Black_EN.svg" alt="Explore it on AppGallery" height="56" />
</a>
<!-- Github -->
<a href="https://github.com/MrSIHAB/caffeine/releases">
  <img src="https://github.com/MrSIHAB/badge/blob/main/github/outlined.png?raw=true" alt="Get it on GitHub" height="56" />
</a>
<!-- ApkPure -->
<a href="https://apkpure.com/p/com.mrsihab.caffeine">
  <img src="https://github.com/MrSIHAB/badge/blob/main/apkpure/outlined.png?raw=true" alt="Download on Apkpure" height="56" />
</a>
<a href="https://rookieenough.github.io/Orion-Data/app/?id=caffeine">  <img src="https://raw.githubusercontent.com/RookieEnough/Orion-Store/main/assets/orion-badge.png" alt="Get it on Orion Store" height="60"></a>


</div>

---

## Features

- **Dot-Matrix Glyph Dial** — Tap the coffee cup to start or stop keeping your screen awake, or swipe left/right with haptic detents to step through `15m`, `30m`, `45m`, `1h`, and `∞`.
- **M3E** — Material 3 expressive design. Smooth and modern Ui enhancement.
- **2×2 Home Screen Widget** — Interactive dot-matrix and m3e coffee widget with live countdown, quick preset, and automatic **Light & Dark mode** support.
- **Quick Settings Tile** — Add Caffeine to your Android Control Center: Single press **Instant Toggle**, and long press **Duration Picker Dialog**.
- **Smart Hardware Safeguards** — Automatically stops when you lock the screen or when an unplugged battery drops below `10%`, `15%`, or `20%`.
- **Live Notification Controls** — Extend active timers by `+5 MIN` or `STOP` directly from the notification shade.
- **100% Offline & Private** — Requests **no internet permission**, shows zero ads, and collects zero analytics or telemetry.

---

## Screenshots

<div align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" height="120" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/8.png" height="120" />
  <br />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" height="350" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" height="350" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" height="350" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/7.png" height="350" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" height="350" />
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" height="350" />
</div>

---

## Permissions

Caffeine requests only the minimum system permissions needed to keep your display awake:

- `WAKE_LOCK` — Holds a screen wake lock while a session is active.
- `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` — Keeps the countdown timer reliable in the background.
- `POST_NOTIFICATIONS` *(optional, Android 13+)* — Shows the active timer notification with `+5 MIN` and `STOP` actions.
- `VIBRATE` — Provides subtle tactile feedback on dial gestures and taps.

> **No `INTERNET` permission** — all preferences stay strictly on your device.

---

## Developer & Support

Built by **Shoaib Hossain** ([@MrSIHAB](https://github.com/MrSIHAB)) · [Portfolio](https://port.sihab.deno.net) · [Source Repository](https://github.com/MrSIHAB/caffeine)

If Caffeine helps keep your screen and workflow awake, consider supporting continued open-source development:

[![Patreon & Buy Me a Coffee](https://img.shields.io/badge/Support%20Shoaib-Patreon%20%26%20Buy%20Me%20a%20Coffee-D71921?style=for-the-badge&logo=patreon&logoColor=white)](https://bit.ly/m/shoaibhossain)

---

## License

Licensed under the **MIT License** — see [`license.txt`](license.txt) for details.
