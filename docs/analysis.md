# The original app: what it is, its limits, and what Oriel does about them

This looks at the app that Oriel was made from ([NOTICE.md](../NOTICE.md)), as it was on 30 December 2026. It rests on its source, its documentation and its issue references. The engine was read
in parts, not line by line: its entry point, start, access checks and the protocol to the app closely, the rest by its structure and documentation.

## 1. What it does

It is an **Android app**, not a program for Windows. It plays the part of the Windows kernel, so that unmodified Windows programs and
Microsoft's own DLLs run in Android processes.

1. **Setup** downloads Microsoft's image of Windows 11 for Arm (6.4 GB, 19 languages), checks its SHA-256, and unpacks it into the app's folder.
2. **Start** launches the kernel. Each Windows process is a Linux process. A seccomp filter turns every Windows system call into a signal, which
   the kernel answers. It has handlers for 843 of them.
3. **The desktop** is drawn into shared memory, which the app shows. Touches, keys and the clipboard go back over a socket.
4. **Graphics** go from Direct3D 11 or OpenGL through its own driver to the phone's Vulkan. x64 and x86 programs run through Prism, Microsoft's translator.

| Part | Lines | Language |
| --- | --- | --- |
| `kernel/` | 62,419 | C++ |
| `driver/` | 25,945 | C++ |
| `app/` | 14,499 | Java |
| `shell/` | 5,571 | mostly C++ |
| `setup/` | 1,925 | C++ |
| `tests/` | 16,613 | C++, C# |

**Permissions:** network, microphone (when a program records), notifications, a foreground service, and all files if the user allows it. No root.
**Updates:** it asks GitHub once a day, and the browser downloads the new version.

## 2. Limits and problems found

| # | Finding | Kind |
| --- | --- | --- |
| 1 | File permissions, restricted tokens and app containers of Windows are kept, not enforced | Security, by design |
| 2 | Android ends Windows when all apps together have more than about 32 child processes | Android's limit |
| 3 | Direct3D 9 and 12 are drawn by the processor | Engine |
| 4 | No Store apps, printing, scheduled tasks that run, or debugging with breakpoints | Engine |
| 5 | Phones with memory pages of 16 KB cannot run it | Windows' own limit |
| 6 | The Windows image comes over plain HTTP. The pinned SHA-256 is what protects it, and it is checked | Accepted risk |
| 7 | The app opens straight into Windows. Whether the phone fits, or why Windows stopped last time, is only seen when something fails | Use |
| 8 | A GPU driver that crashes at every start leaves the user in a loop. The switch that helps is under *Help and feedback* | Reliability |
| 9 | *Free up space* is only in the desktop's menu. With full storage Windows does not start, so it cannot be reached | Bug |
| 10 | *Install Windows again* is there, too, though a Windows that no longer starts needs it most | Bug |
| 11 | Reports leave out names of files, but not network addresses or paths on memory cards | Privacy |
| 12 | Pauses between tries of a download are the same on every phone | Small |
| 13 | Settings cannot be taken to another phone | Use |

## 3. Improvements recommended, and 4. what was done

| For | Improvement | In Oriel 1.0.0 |
| --- | --- | --- |
| 7 | A home screen with status, health checks and history | Done |
| 2, 7 | Say why Windows ended, and lead to the setting that helps | Done |
| 8 | Offer to start without the GPU after the second failed start | Done |
| 9, 10 | Both work from the home screen, without starting Windows | Done |
| 11 | Take network addresses and memory card paths out, too | Done |
| 12 | Vary the pauses | Done |
| 13 | Export and import, with checked values | Done |
| | A log viewer that shows what matters first | Done |
| | Tests for the app's decisions, which had none that run without a phone | Done, in `core/` |

## 5. What needs research or more testing

| Improvement | What stands in the way |
| --- | --- |
| Direct3D 9 and 12 on the GPU | The original project plans it through Vulkan for Windows programs. A large piece of work on the driver |
| Enforcing file permissions | Each program would need a process of another user, which Android gives no app |
| HTTPS for the Windows image | Whether Microsoft's delivery server offers it for these files has to be tried. The checksum makes it less urgent |
| Fewer processes, so that Android ends Windows less often | Services already share processes. More of that risks their stability |
| The new screens in the 25 languages of the app | They need people who speak them. Until then these screens are in English |
| Speed and memory | Only worth touching with measurements on several phones. `scripts/bench.sh` is a start |
| Store apps | Need Windows' licensing service. Oriel does not work around it |
