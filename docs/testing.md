# Test report, Oriel 1.0.0

30 December 2026. *Not tested* means exactly that: it may work, and nobody has seen it.

## Built

| What | Where | Result |
| --- | --- | --- |
| Engine: `oriel`, `pntgpu`, `pntsound`, `pntsetup` | Linux, NDK r29 | All 136 steps, no errors |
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
| Signing with a key of one's own (`make_key.sh`, `sign_apk.sh`) | Linux, with a key for the test | Works, also with signs like `\` and `"` in the password. Wrong entries are asked again |
| The same in Android Studio | The Mac, with a key for the test | The debug APK is signed with that key |
| Moving a phone to one's own key (`switch_key.sh`) | The Mac and the same phone, by its owner; before that Linux, with a program in the place of `adb` | Works: Android took it as an update, with the date of the first installation kept. With a foreign key, two phones, or a refusal it stops and changes nothing (Linux only) |
| Taking over what version 1.0.0 kept in Windows (`scripts/test_takeover.sh`) | ARM64 Linux, the engines of both versions, a made-up registry | Settings, programs, types of files, programs' own hives and the computer's name are there after the first and the second start |

## Tested with Windows on the phone

Samsung Galaxy S23 Ultra (SM-S918B), Android 17, Windows 11 build 26300.10251 in English, installed with Oriel by its owner.

| What | Result |
| --- | --- |
| Download and installation | Done by the phone's owner; Windows ran afterwards |
| Desktop, Start, taskbar, clock | Work. From the start to the shell it takes 1 to 2 seconds |
| Task Manager, File Explorer, Command Prompt, Notepad, Microsoft Edge | Open, four of them at once. Edge shows its first page |
| A YouTube video in Microsoft Edge | Its picture plays, seen while the owner used it |
| *Get programs*: 7-Zip and VLC | Installed by the phone's owner, with icons on the desktop. VLC's window opens |
| *Get programs*: Notepad++ | Installed with Windows off at first, and twice over itself. "Installing", "is installed" and its *Open* show and work |
| *Get programs* while the program is open | The app asks to close it first. Before that check was there: "was not installed", after 7-Zip could not replace its file |
| The APK of version 1.0.0, a release and no debug build | Installed by the phone's owner over the debug build: Windows and its programs stay. Desktop, a web page in Edge, and *Shut down* work |
| VLC | Plays a video, with picture and sound (the owner's test of the release) |
| Keyboard of the phone | Comes by itself for Command Prompt, with the row of PC keys |
| Home screen while Windows runs | State, time, open windows with titles and icons, programs, storage |
| Back from the desktop, *Open desktop*, *Sleep*, *Resume* | Work; windows are as they were |
| A window in an Android window of its own | Works, with Task Manager |
| A program from the home screen while Windows is off | Starts Windows, then Notepad |
| *Shut down* on the home screen, and in Windows' Start | Both lead to the home screen, and are in the history |
| History: number, length and reason of 5 sessions | As they were |
| The app ended from outside while Windows ran | In the history after the next start |
| Windows without the GPU | Starts, Task Manager draws |
| Log viewer, *Display* from the home screen, light and dark | Work |
| *Free up space* while Windows is off | Finds 6.7 MB. Nothing was deleted, on purpose |
| Updates over the installed app | Six times; Windows and its programs stay |
| Version 1.0.1 over 1.0.0, both releases, with the Windows of 1.0.0 | Works, by the phone's owner: Windows was taken over |

## Found on the phone, and fixed

1. Back on the home screen closed it, and could show the last picture of a Windows that was off. Android 16 and later ask activities to register for
   Back. `check_tree.py` looks for this now.
2. After *Shut down* on the home screen the old desktop stayed behind it.
3. A program started without the desktop left the home screen at "Windows is starting", and the session would have counted as a failed start.
4. A session that ended because Android ended the whole app was missing from the history.
5. Texts: "Running for" while asleep, "about 1 seconds", "0 minutes ago", and a restart announced while Windows was off.
6. *Get programs* installed VLC, but nothing was to be seen of it: `get.cmd` runs without a window, and a maximised window hid the
   icon. The app now shows that it installs, and says how it went. The home screen shows these programs.
7. A program that was open could not be installed again, and the reason given was free space. VLC and Chrome would have lost their other files.

## Not tested yet

- *Get programs* when the desktop screen is closed during the download, when Windows is shut down meanwhile, and when it takes longer than 15 minutes;
  VLC and Chrome installed again while they are open;
- recording, and sound in other programs than VLC, controllers, printers, the external screen, USB drives, x64 and 32-bit programs, installers, Chrome and Everything;
- a crash of Windows and an end by Android as they really happen: the reasons for them are tested in `core/` only. So is the offer to start without
  the GPU, though starting without it works;
- deleting with *Free up space*, *Install Windows again*, export and import of settings on a phone;
- Android 10 to 16, tablets, languages written from right to left, a screen reader, large text, other makers' phones;
- long use: the longest session was three minutes;
- the engine's own tests (`tests/guest`), which need an ARM64 computer with Windows' files. Oriel changed only names in the engine, and what
  `scripts/test_takeover.sh` tests;
- the other scripts on macOS: `make_key.sh`, `switch_key.sh` and `sign_apk.sh --prebuilt` were run there; those that build the engine and the core were not.

## Running the tests

```sh
cd core && blood test            # the core
blood test --seeds 5000          # its random tests, longer
./scripts/check_tree.py          # translations, and that nothing of Windows is in the repository
./scripts/test_app.sh            # the app on a phone with Windows; not adapted to the home screen yet
```
