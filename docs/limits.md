# Known limits

**From the engine.** All limits of PocketNT are Oriel's as well: no Store apps, no printing, no AAC sound, Direct3D 9 and 12 without the GPU, and
Windows' security boundaries kept but not enforced. [analysis.md](analysis.md#2-limits-and-problems-found) has the list, and
[engine/programs.md](engine/programs.md) which programs were tried with PocketNT.

**From Android.** Android 12 and later end apps with many processes. Pages of 16 KB, which some new phones use, do not work.

**From Blood.** Version 0.0.27 is pre-alpha, and a later one may not compile `core/` without changes. `oriel.properties` pins the version. If the core
fails on a phone, health checks, history, and export and import of settings are missing; Windows runs.

**Of Oriel 1.0.0**

- The home screen is in English only. The rest has PocketNT's 25 languages.
- An open window tapped on the home screen opens in an Android window of its own. The engine has no request to bring a window on the desktop to the front.
- *Shut down* on the home screen ends Windows at once. Programs are not asked to save; Start's own *Shut down* inside Windows does ask.
- The APK in `release/` is signed with a debug key, for trying out. [Publishing](building.md#before-you-publish-it) needs your own.
