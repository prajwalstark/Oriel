// Whether windows get the frames that AdjustWindowRectEx tells programs to expect.
#pragma once
#include <windows.h>

#include <cstdio>

static void frames() {
    static const struct {
        const char *name;
        DWORD style, ex;
    } kinds[] = {
        {"overlapped", WS_OVERLAPPEDWINDOW, 0},
        {"caption", WS_POPUP | WS_CAPTION | WS_SYSMENU, 0},
        {"dialog", WS_POPUP | WS_CAPTION | WS_SYSMENU | DS_MODALFRAME, WS_EX_DLGMODALFRAME},
        {"tool window", WS_POPUP | WS_CAPTION, WS_EX_TOOLWINDOW},
        {"dialog frame", WS_POPUP | WS_DLGFRAME, 0},
        {"sizing only", WS_POPUP | WS_THICKFRAME, 0},
        {"border", WS_POPUP | WS_BORDER, 0},
        {"client edge", WS_CHILD, WS_EX_CLIENTEDGE},
        {"static edge", WS_CHILD, WS_EX_STATICEDGE},
    };
    for (const auto &k : kinds) {
        RECT r{}, w, c;
        AdjustWindowRectEx(&r, k.style, FALSE, k.ex);
        HWND h = CreateWindowExW(k.ex, L"STATIC", L"", k.style, 100, 100, 400, 300,
                                 k.style & WS_CHILD ? GetDesktopWindow() : nullptr, nullptr, nullptr, nullptr);
        GetWindowRect(h, &w);
        GetClientRect(h, &c);
        MapWindowPoints(h, nullptr, reinterpret_cast<POINT *>(&c), 2);
        const bool same = w.left - c.left == r.left && w.top - c.top == r.top && w.right - c.right == r.right &&
                          w.bottom - c.bottom == r.bottom;
        printf("%s: %ld,%ld,%ld,%ld %s\n", k.name, r.left, r.top, r.right, r.bottom, same ? "as created" : "but created otherwise");
        DestroyWindow(h);
    }
}
