# Test report, Oriel 1.0.0

30 December 2026. *Not tested* means exactly that: it may work, and nobody has seen it.

## Built

| What | Where | Result |
| --- | --- | --- |
| Engine: `pocketnt`, `pntgpu`, `pntsound`, `pntsetup` | Linux, NDK r29 | All 136 steps, no errors |
| Windows programs: shell and drivers for ARM64, x64 and x86 | Linux, Zig 0.17.0 | No errors |
| Core and its bridge for Android ARM64 | Linux, Blood 0.0.27 | No errors; the bridge has no warnings with `-Wall -Wextra -Werror` |
| APK with `scripts/build_apk.sh --prebuilt` | Linux | 6.7 MB. No call to anything that Android 10 lacks (`check_api.py`) |
| APK with Gradle | macOS, Android Studio 2026.2.1 | Syncs, builds, installs |

## Tested

| What | How | Result |
| --- | --- | --- |
| Core: 35 tests, 5 of them with random input | `blood test`; the 5 with 5,000 seeds each | Pass |
| Whether those tests notice mistakes | 7 mistakes put in on purpose | All found, one of them after a test was added for it |
| Bridge to Java | A Java VM on Linux: 160,000 calls from 8 threads, 6 MB of log, null, answers longer than the question | No wrong answer |
| Memory of the core | 2,000,000 calls | Stays at 2 MB |
| Start on an emulator | Android 17, ARM64, light | Home screen, checks; says rightly that there is too little space, and that its GPU does not fit |
| Start on a phone | Samsung Galaxy S23 Ultra (SM-S918B), Android 17, dark | Home, Sessions and Settings; core answers; GPU passes the engine's drawing test |
| Update over an installed version | The same phone, from Android Studio | Works |
| Setup up to Microsoft's terms | The same phone | Works, says 14.1 GB needed and 114.7 GB free |

## Not tested yet

These need Windows on the phone, which needs its owner to accept Microsoft's terms:

- downloading and installing Windows with Oriel; starting it, the desktop, any Windows program, sound, controllers, the external screen;
- the home screen while Windows runs: open windows, programs, *Sleep*, *Shut down*, the light in the window;
- session history and the reasons for an end, as Android reports them; the offer to start without the GPU;
- *Free up space* and *Install Windows again* from the home screen;
- the log viewer with a real log.

The engine's code for Windows itself is PocketNT's, changed only in names that can be seen. Its own tests (`tests/guest`) need an ARM64 computer with
Windows' files, and were not run for Oriel.

Also not tested: export and import of settings on a phone (the rules are tested in `core/`), Android 10 to 16, tablets, languages written from right to left,
a screen reader, large text, other makers' phones, and the scripts on macOS.

## Running the tests

```sh
cd core && blood test            # the core
blood test --seeds 5000          # its random tests, longer
./scripts/check_tree.py          # translations, and that nothing of Windows is in the repository
./scripts/test_app.sh            # PocketNT's test of the app on a phone with Windows; not adapted to the home screen yet
```
