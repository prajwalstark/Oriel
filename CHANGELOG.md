# Changelog

## 1.0.1

**Changed**

- The engine, its files and its settings have Oriel's name now. A Windows that is there is taken over at the first start, with its programs and settings. Its
  computer name stays as it is; a new Windows is called ORIEL.
- *About* leads to where Oriel comes from, and who wrote what.

## 1.0.0

The first version. [NOTICE.md](NOTICE.md) says what it was made from.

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
- **Get programs says how it went.** Installing has no window in Windows, so nothing was to be seen after the download. Now the app shows that it installs,
  says when that is done, with a button that opens the program, and when it did not work. It asks to close a program before that is installed again, because VLC would
  lose its files otherwise. A download also gets installed if the desktop screen was closed meanwhile. The home screen shows these programs before others.

**Changed**

- Back leads from the desktop to the home screen, and from there out of the app. So does shutting Windows down. *Open the desktop at once* in the settings
  brings back a start without the home screen.
- Reports leave out more: addresses in the network, and paths on memory cards.
- Pauses between tries of a download vary a little, so that many phones do not all come back to the server at one moment.
- The app looks for new versions, and opens the form for a problem, in Oriel's own repository.
- Debug builds and releases are signed with the same key (`scripts/make_key.sh`), so that one can be installed over the other without losing Windows.
