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

Android takes an update of an app only if it is signed with the same key as the app that is there. With another key it asks to uninstall first, and
**that deletes Windows with everything in it.** So use one key, and keep it.

## Your key

```sh
./scripts/make_key.sh      # once: asks for a password, and puts the key into ~/.oriel
./scripts/switch_key.sh    # once for each phone that has an Oriel with this computer's debug key: keeps Windows
```

From then on Android Studio and the scripts sign with it, debug builds and releases alike, so one can be installed over the other. Without
`~/.oriel` they take the debug key of the computer.

- The key is outside the project, so that it cannot get to GitHub. `~/.oriel/signing.properties` has its password in plain text, for Gradle; only
  your user can read the folder.
- **Copy the folder to another place, and keep the password in a password manager.** If the key is lost, nobody can update the app any more. If
  somebody else gets both, they can make updates that phones accept.
- `switch_key.sh` lets the old key sign for the new one, which Android 9 and later accept. It never uninstalls anything: if Android refuses, all stays as
  it was. After `make_key.sh` run it **before** you press Run, because Android Studio would offer to uninstall.

## Publishing a version

1. Raise `versionName` and `versionCode` in `oriel.properties`, and write into `CHANGELOG.md` what is new.
2. `./scripts/sign_apk.sh` makes `release/Oriel-VERSION.apk`, signed with your key. With `--prebuilt` it takes `prebuilt/` as it is.
3. Commit and push, then make a release on GitHub with the tag `vVERSION`, for example `v1.0.0`, and attach that file under its name. The app looks there for new
   versions (`Brand.REPO`), and takes tags of this form only.

The GPL gives everybody who gets the APK a right to its source. The tag in the public repository is that source, so publish no APK whose changes are not
there. Android treats another `applicationId` as another app: leave it as it is.
