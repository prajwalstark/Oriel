// A screen with 192 DPI: what programs are told, whatever they say of themselves, and what they get.
#include <windows.h>

#include <cstdio>
#include <initializer_list>

#include "frames.hpp"

static int height_of(HFONT font) {
    HDC dc = GetDC(nullptr);
    HGDIOBJ old = SelectObject(dc, font);
    TEXTMETRICW m;
    GetTextMetricsW(dc, &m);
    SelectObject(dc, old);
    ReleaseDC(nullptr, dc);
    return m.tmHeight;
}

int main() {
    // This program has no manifest: it does not say that it knows about DPI.
    HDC dc = GetDC(nullptr);
    printf("system %u, device %d x %d\n", GetDpiForSystem(), GetDeviceCaps(dc, LOGPIXELSX), GetDeviceCaps(dc, LOGPIXELSY));
    ReleaseDC(nullptr, dc);
    printf("awareness %d\n", GetAwarenessFromDpiAwarenessContext(GetThreadDpiAwarenessContext()));
    printf("screen %d x %d\n", GetSystemMetrics(SM_CXSCREEN), GetSystemMetrics(SM_CYSCREEN));
    static const struct { const char *name; int id; } metrics[] = {
        {"caption", SM_CYCAPTION}, {"scroll bar", SM_CXVSCROLL}, {"icon", SM_CXICON}, {"small icon", SM_CXSMICON},
        {"menu", SM_CYMENU}, {"border", SM_CXBORDER},
    };
    for (const auto &m : metrics) {
        printf("%s %d:", m.name, GetSystemMetrics(m.id));
        for (UINT dpi : {96u, 120u, 144u, 192u, 288u}) printf(" %d", GetSystemMetricsForDpi(m.id, dpi));
        printf("\n");
    }
    for (UINT dpi : {0u, 96u, 144u, 192u}) {
        NONCLIENTMETRICSW n{sizeof n};
        if (dpi) SystemParametersInfoForDpi(SPI_GETNONCLIENTMETRICS, sizeof n, &n, 0, dpi);
        else SystemParametersInfoW(SPI_GETNONCLIENTMETRICS, sizeof n, &n, 0);
        printf("message font at %u: %ld\n", dpi, n.lfMessageFont.lfHeight);
    }
    const LONG units = GetDialogBaseUnits();
    printf("dialog units %d x %d\n", LOWORD(units), HIWORD(units));
    // 30 in one language, 32 in another; about half of it at 96 DPI
    const int high = height_of(static_cast<HFONT>(GetStockObject(DEFAULT_GUI_FONT)));
    printf("font of the user interface: %s\n", high >= 26 && high <= 34 ? "26 to 34 high" : "of another height");

    HWND h = CreateWindowExW(0, L"STATIC", L"", WS_OVERLAPPEDWINDOW, 100, 100, 400, 300, nullptr, nullptr, nullptr, nullptr);
    printf("window %u\n", GetDpiForWindow(h));
    MONITORINFO mi{sizeof mi};
    HMONITOR monitor = MonitorFromWindow(h, MONITOR_DEFAULTTONEAREST);
    GetMonitorInfoW(monitor, &mi);
    printf("monitor %ld x %ld\n", mi.rcMonitor.right, mi.rcMonitor.bottom);
    DestroyWindow(h);
    frames();
    printf("set awareness: %d\n", SetProcessDpiAwarenessContext(DPI_AWARENESS_CONTEXT_PER_MONITOR_AWARE_V2));
    printf("awareness %d, system %u\n", GetAwarenessFromDpiAwarenessContext(GetThreadDpiAwarenessContext()), GetDpiForSystem());
    printf("caption %d\n", GetSystemMetrics(SM_CYCAPTION));
    frames();
}
