// Pictures in the clipboard: whatever format a program gives, another gets the one it asks for.
#include <windows.h>
#include <stdio.h>
#include <initializer_list>
#pragma comment(lib, "user32")
#pragma comment(lib, "gdi32")

static DWORD color(int x, int y) { return 0xFF000000 | (x * 40) << 16 | (y * 60) << 8 | (x + y); }

static HGLOBAL dib(DWORD header, WORD bits, bool down) {
    const int w = 5, h = 3, stride = (w * bits / 8 + 3) & ~3;
    HGLOBAL g = GlobalAlloc(GMEM_MOVEABLE | GMEM_ZEROINIT, header + stride * h);
    auto* b = static_cast<BITMAPV5HEADER *>(GlobalLock(g));
    b->bV5Size = header, b->bV5Width = w, b->bV5Height = down ? -h : h, b->bV5Planes = 1, b->bV5BitCount = bits;
    if (header > 40) b->bV5Compression = BI_BITFIELDS, b->bV5RedMask = 0xFF0000, b->bV5GreenMask = 0xFF00, b->bV5BlueMask = 0xFF, b->bV5AlphaMask = 0xFF000000;
    auto* p = reinterpret_cast<BYTE *>(b) + header;
    for (int y = 0; y < h; ++y)
        for (int x = 0; x < w; ++x) {
            DWORD v = color(x, y);
            memcpy(p + (down ? y : h - 1 - y) * stride + x * bits / 8, &v, bits / 8);
        }
    GlobalUnlock(g);
    return g;
}

// How many of the 15 pixels are right.
static int right(HBITMAP b, HDC dc) {
    BITMAPINFO i = {{sizeof(BITMAPINFOHEADER), 5, -3, 1, 32}};
    DWORD p[15] = {};
    GetDIBits(dc, b, 0, 3, p, &i, DIB_RGB_COLORS);
    int n = 0;
    for (int k = 0; k < 15; ++k) n += (p[k] & 0xFFFFFF) == (color(k % 5, k / 5) & 0xFFFFFF);
    return n;
}

static void look(const char *what) {
    HDC dc = GetDC(nullptr);
    OpenClipboard(nullptr);
    printf("%s: %d formats, ", what, CountClipboardFormats());
    for (UINT f : {CF_BITMAP, CF_DIB, CF_DIBV5}) {
        HANDLE h = IsClipboardFormatAvailable(f) ? GetClipboardData(f) : nullptr;
        if (f == CF_BITMAP) {
            printf("bitmap %d", h ? right(static_cast<HBITMAP>(h), dc) : -1);
        } else if (h) {
            auto *b = static_cast<BITMAPINFO *>(GlobalLock(h));
            const DWORD skip = b->bmiHeader.biSize == 40 && b->bmiHeader.biCompression == BI_BITFIELDS ? 12 : 0;
            HBITMAP made = CreateDIBitmap(dc, &b->bmiHeader, CBM_INIT, reinterpret_cast<BYTE *>(b) + b->bmiHeader.biSize + skip, b, DIB_RGB_COLORS);
            printf(", header of %lu: %d", b->bmiHeader.biSize, right(made, dc));
            GlobalUnlock(h);
        } else {
            printf(", none");
        }
    }
    printf("\n");
    CloseClipboard();
    ReleaseDC(nullptr, dc);
}

static void give(UINT format, HANDLE h) {
    OpenClipboard(nullptr);
    EmptyClipboard();
    SetClipboardData(format, h);
    CloseClipboard();
}

int main() {
    give(CF_DIB, dib(40, 24, false));
    look("24 bits");
    give(CF_DIB, dib(40, 32, true));
    look("32 bits, from the top");
    give(CF_DIBV5, dib(124, 32, false));
    look("version 5");
    HDC dc = GetDC(nullptr);
    HBITMAP b = CreateCompatibleBitmap(dc, 5, 3);
    HGLOBAL g = dib(40, 32, false);
    auto *i = static_cast<BITMAPINFO *>(GlobalLock(g));
    SetDIBits(dc, b, 0, 3, reinterpret_cast<BYTE *>(i) + 40, i, DIB_RGB_COLORS);
    give(CF_BITMAP, b);
    look("a bitmap");
    return 0;
}
