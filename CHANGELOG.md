# Changelog

## 1.0.0

The first version, made from PocketNT 0.3.3 and what came after it up to commit b4d415b.

**New**

- **A home screen.** It says whether Windows is off, starting, running or asleep, and starts it, opens it, lets it sleep or shuts it down.
  Below are the open windows, the programs, the storage, and what about the phone helps Windows or keeps it from running.
- **Health checks with a way to fix each:** Android's version and the processor, storage, memory, the GPU, background limits, notifications, and
  access to files.
- **Why Windows stopped.** Each session is kept with its length and the reason it ended. If Windows crashes twice before its desktop
  comes, the app offers to start it without the GPU. A session is also written down when Android ends the whole app.
- **A log viewer** that shows what matters first.
- **Settings in a file,** to take to another phone. Values that are out of range or unknown are left out.
- **Light and dark** in one new set of colours, for the whole app.
- **Get programs says how it went.** It never opens a setup wizard; before, its small window closed without a word, or stayed behind others. Now the app
  says when a program is installed, with a button that opens it, and when it did not work. A download also gets installed if the desktop screen was closed meanwhile.

**Changed**

- Back leads from the desktop to the home screen, and from there out of the app. So does shutting Windows down. *Open the desktop at once* in the settings
  brings back the start that PocketNT has.
- Reports leave out more: addresses in the network, and paths on memory cards.
- Pauses between tries of a download vary a little, so that many phones do not all come back to the server at one moment.
- The app looks for new versions, and opens the form for a problem, only once `Brand.REPO` names a repository. Until then a report is saved or shared.
