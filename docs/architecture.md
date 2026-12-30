# How Oriel is built

```text
 HomeActivity, Setup, MainActivity (desktop), ProgramActivity (one window)      app/       Java, Android's own views
        │  Session, Kernel, Link                     │ Core
        │  process, socket, shared memory            │ JNI: bytes in, bytes out
        ▼                                            ▼
 libpocketnt.so, the NT kernel in user mode     liborielcore.so                 kernel/    C++        core/   Blood
 libpntgpu.so, libpntsound.so, libpntsetup.so   judges, explains, cleans        driver/, setup/
        │
        ▼
 Windows' own DLLs and programs, with pntshell.exe and the pnt*.dll drivers     shell/, driver/   Windows programs, built with Zig
```

The engine is PocketNT's. [docs/engine](engine/README.md) has its own documentation, above all [architecture](engine/architecture.md).

## What does what

| Part | Its work | It does not |
| --- | --- | --- |
| `app/` | Everything Android: screens, touch, permissions, the service that keeps Windows running, files | decide what a crash means |
| `core/` | Health checks, the cause of an end, history, pauses between downloads, the rules for settings, cleaning of reports | touch files, the network or the clock |
| `kernel/` | Answers the system calls of Windows programs | know that there is a home screen |
| `driver/`, `shell/` | Graphics, sound, Start and the taskbar, inside of Windows | |
| `setup/` | Unpacks Microsoft's image into the app's folder | download it |

## Decisions

**The engine stays C++.** It is some 96,000 lines that lean on Linux, on ARM64 and on details of Windows that are written down nowhere. Another
language would cost features and bring none.

**Blood is for decisions, and only those.** Blood 0.0.27 calls itself pre-alpha, with known gaps in its ownership checker and
cryptography that nobody has audited. So the core has `caps: []`: it cannot open a file or a socket. It gets bytes and gives bytes back, through one
function, `oriel_call`. If it is missing, or a fault stops it, `Core.java` has an answer of its own, and Windows runs all the same. The checksum of the
Windows image is Android's `MessageDigest`, not Blood's.

**One function between Java and Blood.** A request is a name, a newline and JSON (`health`, `ended`, `history`, `retry`, `settings.read`, `settings.write`), or
plain text for `clean`. A new question needs a line in `api.blood` and a method in `Core.java`, and nothing in C.

**The home screen is drawn with Android's own views.** The app has no dependencies, and an APK of under 7 MB.

**Windows' internal names stay.** `libpocketnt.so`, `POCKETNT_*` and `Software\PocketNT` in the registry are not seen by users. Changing them
would make every fix from PocketNT a conflict. The license allows them.

## Taking fixes from PocketNT

The first commit is PocketNT unchanged. To merge what is new there:

```sh
git remote add upstream https://github.com/everettjf/PocketNT
git fetch upstream
git diff b4d415b upstream/main -- kernel driver shell setup tests | git apply --3way
```

`app/` moved to `org/oriel/app`, so changes there are carried over by hand. Put the new commit into `oriel.properties` and `NOTICE.md`.
