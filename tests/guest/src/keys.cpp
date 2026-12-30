// Keys by their place on the keyboard, as games know them: scan codes in messages and for SendInput, the tables, and the names.
#include <windows.h>
#include <initializer_list>
#include <cstdio>

static int g_right, g_wrong;
static void source(bool key) {
    static auto get = reinterpret_cast<BOOL(WINAPI*)(DWORD*)>(reinterpret_cast<void*>(GetProcAddress(GetModuleHandleW(L"user32.dll"), "GetCurrentInputMessageSource")));
    DWORD from[2] = {9, 9};
    if (get && get(from)) (key == (from[0] == 1 && from[1] == 1) ? g_right : g_wrong)++;
}

static LRESULT CALLBACK proc(HWND w, UINT m, WPARAM wp, LPARAM lp) {
    if (m == WM_KEYDOWN || m == WM_KEYUP) source(true);
    if (m == WM_USER) source(false);
    if (m == WM_KEYDOWN || m == WM_SYSKEYDOWN || m == WM_KEYUP || m == WM_SYSKEYUP)
        printf("%s vk %02x scan %02x%s%s\n", m == WM_KEYDOWN || m == WM_SYSKEYDOWN ? "down" : "up  ", (int)wp, (int)(lp >> 16 & 0xFF), lp & 1 << 24 ? " extended" : "",
               m == WM_KEYDOWN && lp & 1 << 30 ? " again" : "");
    if (m == WM_SYSKEYDOWN || m == WM_SYSKEYUP) return 0;
    return DefWindowProcW(w, m, wp, lp);
}

static void send(WORD vk, WORD scan, DWORD flags) {
    INPUT i{};
    i.type = INPUT_KEYBOARD;
    i.ki.wVk = vk, i.ki.wScan = scan, i.ki.dwFlags = flags;
    SendInput(1, &i, sizeof i);
}

int main() {
    setvbuf(stdout, nullptr, _IONBF, 0);
    int wrong = 0;
    for (UINT vk = 1; vk < 255; vk++) {  // there and back
        UINT scan = MapVirtualKeyW(vk, MAPVK_VK_TO_VSC_EX), back = scan ? MapVirtualKeyW(scan, MAPVK_VSC_TO_VK_EX) : vk;
        bool pad = (vk >= VK_NUMPAD0 && vk <= VK_NUMPAD9) || vk == VK_DECIMAL, side = vk >= VK_SHIFT && vk <= VK_MENU;
        if (back != vk && !pad && !side) wrong++, printf("%x is %x is %x\n", vk, scan, back);
    }
    printf("keys that do not come back: %d\n", wrong);
    for (UINT vk : {(UINT)'A', (UINT)'W', (UINT)VK_LEFT, (UINT)VK_RETURN, (UINT)VK_SHIFT, (UINT)VK_RSHIFT, (UINT)VK_NUMPAD5, (UINT)VK_F12}) printf("%02x:%02x ", vk, MapVirtualKeyW(vk, MAPVK_VK_TO_VSC));
    printf("\n");
    for (LONG at : {0x1E, 0x1D, 0x11D, 0x36, 0x236, 0x14B, 0x4B, 0x39, 0x57, 0x33, 0x153}) {
        WCHAR name[32] = {};
        int n = GetKeyNameTextW(at << 16, name, 32);
        printf("%03lx '%ls' %d; ", at, name, n);
    }
    printf("\n");

    WNDCLASSW c{};
    c.lpfnWndProc = proc, c.lpszClassName = L"keys";
    RegisterClassW(&c);
    HWND w = CreateWindowW(L"keys", L"keys", WS_POPUP | WS_VISIBLE, 100, 100, 300, 200, 0, 0, 0, 0);
    SetForegroundWindow(w);
    send('W', 0, 0), send('W', 0, 0), send('W', 0, KEYEVENTF_KEYUP);
    send(VK_LEFT, 0, 0), send(VK_LEFT, 0, KEYEVENTF_KEYUP);
    send(0, 0x20, KEYEVENTF_SCANCODE), send(0, 0x20, KEYEVENTF_SCANCODE | KEYEVENTF_KEYUP);
    send(0, 0x50, KEYEVENTF_SCANCODE | KEYEVENTF_EXTENDEDKEY), send(0, 0x50, KEYEVENTF_SCANCODE | KEYEVENTF_EXTENDEDKEY | KEYEVENTF_KEYUP);
    send(VK_RCONTROL, 0, 0), send(VK_RCONTROL, 0, KEYEVENTF_KEYUP);
    send(VK_RSHIFT, 0, 0), send(VK_RSHIFT, 0, KEYEVENTF_KEYUP);
    PostMessageW(w, WM_USER, 0, 0);
    MSG m;
    for (DWORD until = GetTickCount() + 300; (int)(until - GetTickCount()) > 0; Sleep(5))
        while (PeekMessageW(&m, 0, 0, 0, PM_REMOVE)) DispatchMessageW(&m);
    printf("source of a message: %d right, %d wrong\n", g_right, g_wrong);
}
