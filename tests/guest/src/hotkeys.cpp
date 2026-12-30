// Hot keys, input that a program sends, and what the shell hears of windows.
#include <windows.h>
#include <stdio.h>

static UINT g_shell;
static HWND g_other;

static LRESULT CALLBACK proc(HWND w, UINT m, WPARAM wp, LPARAM lp) {
    if (m == g_shell && m && (HWND)lp != w) {
        if (wp == 7) printf("shell: task list\n");
        else if ((HWND)lp == g_other || wp == 1)
            printf("shell: %s\n", wp == 1 ? "created" : wp == 2 ? "destroyed" : wp == 4 || wp == 0x8004 ? "activated" : wp == 6 ? "redraw" : wp == 0x8006 ? "flash" : "?");
        return 0;
    }
    if (m == WM_HOTKEY) printf("hot key %d: modifiers %x, key %x\n", (int)wp, LOWORD(lp), HIWORD(lp));
    if (m == WM_CHAR) printf("character %c\n", (int)wp);
    if (m == WM_LBUTTONDOWN) printf("click at %d, %d\n", (short)LOWORD(lp), (short)HIWORD(lp));
    return DefWindowProcW(w, m, wp, lp);
}

static void pump(int ms) {
    DWORD until = GetTickCount() + ms;
    MSG m;
    while ((int)(until - GetTickCount()) > 0) {
        while (PeekMessageW(&m, 0, 0, 0, PM_REMOVE)) {
            if (!m.hwnd && m.message == WM_HOTKEY) printf("hot key %d for the thread\n", (int)m.wParam);
            TranslateMessage(&m);
            DispatchMessageW(&m);
        }
        Sleep(5);
    }
}

static void press(int n, const WORD *keys) {
    INPUT in[16] = {};
    for (int i = 0; i < n; i++) {
        in[i].type = in[2 * n - 1 - i].type = INPUT_KEYBOARD;
        in[i].ki.wVk = in[2 * n - 1 - i].ki.wVk = keys[i];
        in[2 * n - 1 - i].ki.dwFlags = KEYEVENTF_KEYUP;
    }
    printf("sent %u: ", SendInput(2 * n, in, sizeof(INPUT)));
    for (int i = 0; i < n; i++) printf("%x ", keys[i]);
    printf("\n");
    pump(100);
}
#define PRESS(...) do { const WORD k[] = {__VA_ARGS__}; press(sizeof k / sizeof *k, k); } while (0)

int main() {
    setvbuf(stdout, 0, _IONBF, 0);
    WNDCLASSW c{};
    c.lpfnWndProc = proc;
    c.lpszClassName = L"hot";
    RegisterClassW(&c);
    HWND w = CreateWindowW(L"hot", L"hot keys", WS_POPUP | WS_VISIBLE, 100, 100, 300, 200, 0, 0, 0, 0);
    SetForegroundWindow(w);
    pump(200);

    printf("register: %d %d\n", RegisterHotKey(w, 1, MOD_ALT, VK_TAB), RegisterHotKey(w, 2, MOD_WIN, 'E'));
    printf("thread: %d\n", RegisterHotKey(0, 3, MOD_CONTROL | MOD_SHIFT, 'K'));
    SetLastError(0);
    BOOL again = RegisterHotKey(w, 4, MOD_ALT, VK_TAB);
    printf("again: %d, error %lu\n", again, GetLastError());
    PRESS(VK_MENU, VK_TAB);
    PRESS(VK_LWIN, 'E');
    PRESS(VK_CONTROL, VK_SHIFT, 'K');
    PRESS('A');
    PRESS(VK_SHIFT, 'B');
    printf("unregister: %d %d\n", UnregisterHotKey(w, 2), UnregisterHotKey(w, 2));
    PRESS(VK_LWIN, 'E');

    INPUT mouse[3] = {};
    mouse[0].mi.dx = MulDiv(150, 65536, GetSystemMetrics(SM_CXSCREEN)) + 1;
    mouse[0].mi.dy = MulDiv(120, 65536, GetSystemMetrics(SM_CYSCREEN)) + 1;
    mouse[0].mi.dwFlags = MOUSEEVENTF_MOVE | MOUSEEVENTF_ABSOLUTE;
    mouse[1].mi.dwFlags = MOUSEEVENTF_LEFTDOWN;
    mouse[2].mi.dwFlags = MOUSEEVENTF_LEFTUP;
    printf("sent %u\n", SendInput(3, mouse, sizeof(INPUT)));
    pump(100);

    g_shell = RegisterWindowMessageW(L"SHELLHOOK");
    printf("shell hook: %d\n", RegisterShellHookWindow(w));
    g_other = CreateWindowW(L"STATIC", L"other", WS_OVERLAPPEDWINDOW | WS_VISIBLE, 500, 100, 200, 100, 0, 0, 0, 0);
    pump(200);
    SetWindowTextW(g_other, L"renamed");
    pump(100);
    FLASHWINFO f{sizeof f, g_other, FLASHW_ALL | FLASHW_TIMERNOFG, 3, 0};
    FlashWindowEx(&f);
    pump(100);
    PRESS(VK_LWIN);
    PRESS(VK_CONTROL, VK_ESCAPE);
    DestroyWindow(g_other);
    pump(100);
    DestroyWindow(w);
    printf("after its window: %d\n", RegisterHotKey(0, 5, MOD_ALT, VK_TAB));
    return 0;
}
