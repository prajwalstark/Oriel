# Building Oriel

## With Android Studio, for the app alone

Open the folder, wait for the sync, and press Run. `prebuilt/` has the engine, the Windows programs and the core already built,
so this needs no NDK, Zig or Blood. It is how to work on everything in `app/`.

`prebuilt/` is not in Git (`.gitignore`). After a fresh clone, build everything once as below.

## Everything, from a terminal

| Needed | Version | Where from |
| --- | --- | --- |
| Android SDK platform and build tools | 37 and 36.0.0 | Android Studio's SDK Manager |
| Android NDK | 29.0.14206865 | the same, under *SDK Tools* |
| JDK | 17 or later | Android Studio brings one |
| CMake, Ninja | any recent | `brew install cmake ninja` |
| Zig | 0.17.0 | `brew install zig`, or `pip install ziglang==0.17.0` |
| Blood | 0.0.27 | see below |

On macOS, Blood needs version 15 or later on Apple silicon, and the Xcode Command Line Tools. Read its installer first, as with any script from the web:

```sh
curl -fsSLO https://raw.githubusercontent.com/anomalyco/blood/HEAD/tools/install/install.sh
less install.sh
sh install.sh --version 0.0.27
export PATH="$HOME/.blood/bin:$PATH"
```

Then:

```sh
./scripts/build_apk.sh              # everything: build-apk/Oriel.apk
./scripts/build_apk.sh --prebuilt   # only the app, with prebuilt/ as it is
./scripts/build_core.sh             # only the core, after its tests
```

The scripts run on macOS and Linux.

## Installing

`release/Oriel-1.0.0-debug.apk` is ready to install: copy it to the phone and open it, or run `adb install -r release/Oriel-1.0.0-debug.apk`.
Android Studio signs with your computer's debug key and this APK was signed with another one, so Android refuses to put one over the
other: uninstall first. **That deletes Windows with everything in it.**

## Before you publish it

1. Choose the app ID in `oriel.properties` for good. Android treats another ID as another app.
2. Put your GitHub repository into `Brand.REPO`. That turns on the search for new versions and the form for problems.
3. Make a key of your own and keep it safe. Without it nobody can update the app:
   `keytool -genkeypair -keystore oriel.keystore -alias oriel -keyalg RSA -keysize 4096 -validity 10000`
4. Build: `ORIEL_RELEASE=1 ORIEL_KEYSTORE=oriel.keystore ORIEL_KS_PASS=... ./scripts/build_apk.sh`
5. Publish the source with it. The GPL gives everybody who gets the APK a right to it.
