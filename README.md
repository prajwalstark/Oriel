# Oriel

**Run Windows programs on an Android phone.** ARM64 programs run directly on the phone's processor, x64 and 32-bit ones through the
translator that Windows 11 for Arm brings. There is no virtual machine, and the phone needs no root.

Oriel is based on [PocketNT](https://github.com/everettjf/PocketNT) by Everett and contributors, whose engine does the running. Oriel adds a home
screen, health checks, a history that explains why Windows stopped, and a core written in [Blood](https://github.com/anomalyco/blood).
[NOTICE.md](NOTICE.md) says what is whose.

## What you need

- A 64-bit Arm phone or tablet with Android 10 or later, whose memory pages are 4 KB. Oriel checks this for you.
- About 14 GB of free space.
- A license for Windows 11. Oriel contains no Windows files; Setup downloads them from Microsoft.

## Start

1. Download the APK from [Releases](https://github.com/prajwalstark/Oriel/releases/latest) on the phone and open it. Android asks whether the browser may
   install apps. To change the app, build it yourself: [Building](docs/building.md). Stay with one of the two: they are signed with different keys
   ([why that matters](docs/building.md#installing)).
2. Open Oriel and tap **Set up Windows**. Choose a language, read and accept Microsoft's terms, and let it download 6.4 GB.
3. Tap **Start Windows**.

On the desktop a tap is a click, a long press a right click, one finger scrolls and two zoom. The button with three lines in the taskbar
opens a menu with the keyboard, the virtual mouse, the display and programs to install. Back leads to Oriel's home screen, with Windows
still running.

## If something goes wrong

| What you see | What to do |
| --- | --- |
| A red or yellow mark on the home screen | Tap the button beside it. It opens what fixes it |
| *Ended by Android* under Sessions | Tap *What to do* on the home screen: Android limits background processes |
| Windows stops before its desktop appears | After the second time, Oriel offers to start without the GPU. The switch is also in Settings |
| Programs draw wrongly | Settings → *Use the GPU* off, then start Windows again |
| Storage is full | Home → *Free up space*. It works while Windows does not |
| Anything else | Sessions → *Report a problem* writes a text file, without the names of your files |

**Security.** Windows' own protections do not hold here: file permissions and the sandboxes of browsers are kept but not enforced, and every
program can do what the app can. Do not open anything in it that you do not trust.

## Documentation

| | |
| --- | --- |
| [Analysis of PocketNT and improvements](docs/analysis.md) | What it does, its limits, what was improved, what is left |
| [Features](docs/features.md) | Each feature of PocketNT and where it is here |
| [Architecture](docs/architecture.md) | The parts, the decisions, taking fixes from PocketNT |
| [Building](docs/building.md) | Android Studio, the scripts, dependencies, publishing |
| [Tests](docs/testing.md) | What was tested, where, and what was not |
| [Known limits](docs/limits.md) | |
| [The engine](docs/engine/README.md) | PocketNT's own documentation |

## License

[GPL-3.0](LICENSE) with [additional terms](ADDITIONAL-TERMS.md) on PocketNT's name and icon. If you give the app to others, you have to
offer them its source under the same license.
