# Where Oriel comes from

Oriel is a changed version of [PocketNT](https://github.com/everettjf/PocketNT), commit
`b4d415bbd54b8f78441140f335aa31a09a32d78f` of 30 December 2026. PocketNT was written by Everett (everettjf) and its
contributors, whose copyright stays with them. Its authors did not make, check or endorse Oriel.

Changed since 30 December 2026, as the GPL asks to say:

- a name, icon, start animation and app ID of its own;
- a home screen, session history, health checks, log viewer and export of settings (`HomeActivity`, `Home`, `Ui`, `OrielView`, `Core`);
- a library in Blood that judges and explains (`core/`), and what it replaced in the app;
- PocketNT's links to its website, chats, releases and issues are gone from the app, as is the wish for a star on GitHub;
- since 1.0.1 PocketNT's name in the engine, its files, its settings and its tests, which is Oriel's now, and taking over what older versions kept under it;
- the words of the pages in `docs/engine`, which PocketNT's authors wrote, where they named PocketNT or led to its website;
- the build scripts, and a project for Android Studio.

`CHANGELOG.md` says more. The files' history begins with an unchanged import.

## Licenses

| Part | License |
| --- | --- |
| Oriel as a whole | [GPL-3.0](LICENSE), with PocketNT's [additional terms](ADDITIONAL-TERMS.md) |
| `gradle/wrapper/` | Apache License 2.0, by Gradle |
| Blood's runtime, which is linked into `liborielcore.so` | MIT, by the authors of [Blood](https://github.com/anomalyco/blood) |

Oriel contains no files of Windows. Setup downloads Windows from Microsoft, under Microsoft's own terms, and a license for it is
the user's to have. Windows is a trademark of Microsoft, Android one of Google.
