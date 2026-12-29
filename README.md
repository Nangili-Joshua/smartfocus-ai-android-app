# SmartFocus AI

A personal, offline Android app that helps you notice and interrupt distracting phone use.

**Status:** Version 1.1.0. All ten phases are built. What changed since 1.0.0 is in [docs/CHANGES_1.1.md](docs/CHANGES_1.1.md). Recognition in the real YouTube, Instagram and Facebook still has to be checked on a phone (see [docs/PHASE_9.md](docs/PHASE_9.md)).

**[Download the app (APK, version 1.1.0)](https://github.com/Nangili-Joshua/smartfocus-ai-android-app/raw/apk/SmartFocusAI-1.1.0.apk)**

To install the finished app, follow [docs/PHASE_10.md](docs/PHASE_10.md). To open the project in Android Studio, follow [docs/PHASE_1.md](docs/PHASE_1.md). Each phase has its own guide in `docs`.

## Roadmap

| Phase | What it adds | Where the code goes (`app/src/main/java/com/smartfocus/ai/`) |
|---|---|---|
| 1 ✅ | Project setup, theme, navigation | `ui/` |
| 2 ✅ | Dashboard cards and charts, first ViewModel | `ui/dashboard/`, `data/usage/` |
| 3 ✅ | App usage monitoring, Room database | `data/`, `work/`, `ui/monitoring/` |
| 4 ✅ | Screen detection through the accessibility service | `accessibility/`, `data/detection/`, `ui/settings/` |
| 5 ✅ | On-device content classification | `classifier/` (training scripts: `training/`) |
| 6 ✅ | Warnings, blocking, grace period, emergency override, settings | `blocking/`, `ui/settings/` |
| 7 ✅ | Focus sessions, limits, schedules | `ui/focus/`, `data/focus/` |
| 8 ✅ | Reports, PDF/CSV export, AI assistant | `data/report/`, `assistant/`, `ui/reports/`, `ui/assistant/` |
| 9 ✅ | Testing and optimisation | all |
| 10 ✅ | Signed APK and installation | `app/build.gradle.kts` |

## What Android allows

| Goal | What is possible |
|---|---|
| Close another app | A normal app cannot force-stop another app. SmartFocus covers it with its own screen and can send you to the home screen. |
| See time spent per app | Possible after you turn on Usage Access by hand. Android keeps detailed events for only a few days, so the app stores its own history. |
| Recognise Shorts and Reels | Possible through the accessibility service, but it depends on how YouTube, Instagram and Facebook build their screens. Their updates can break detection. |
| Tell learning from entertainment | Titles are not always readable, so some guesses will be wrong. When unsure, the app asks you instead of blocking. |
| Turn on the accessibility service | On Android 13 and later, an app installed from an APK file may first need **App info > ⋮ > Allow restricted settings**. |
| Run all day | Xiaomi, Oppo, Vivo, Samsung and others may stop background apps. You may have to exempt SmartFocus from battery optimisation. |
| Make blocking unbreakable | Not possible. You can always turn off the permission or uninstall the app. |

## Privacy

- The app has no internet permission, so Android prevents it from sending data anywhere.
- Backups are turned off, so usage history stays on the phone.
- Only the apps you choose are examined. Reading video titles is off until you turn it on, and titles are never saved.
- No screenshots are taken. Text boxes and passwords are ignored.
- **Settings > Your data** deletes your history at any time.
- Reports leave the app only when you save one yourself.
