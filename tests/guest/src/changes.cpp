// Hearing of changes in a directory, and file attributes and times.
#include <stdio.h>
#include <windows.h>

static const wchar_t kDir[] = L"C:\\t\\changes";
alignas(8) static BYTE g_buffer[4096];

static void show(DWORD size) {
    if (!size) printf("  (no details)\n");
    for (BYTE *p = g_buffer; size;) {
        auto *n = reinterpret_cast<FILE_NOTIFY_INFORMATION *>(p);
        printf("  action %lu %.*ls\n", n->Action, static_cast<int>(n->FileNameLength / 2), n->FileName);
        if (!n->NextEntryOffset) break;
        p += n->NextEntryOffset;
    }
}

static void write(const wchar_t *path, const char *text, DWORD attributes = 0) {
    HANDLE f = CreateFileW(path, GENERIC_WRITE, 0, nullptr, CREATE_ALWAYS, attributes, nullptr);
    DWORD n;
    printf("write: %d\n", f != INVALID_HANDLE_VALUE ? static_cast<int>(WriteFile(f, text, lstrlenA(text), &n, nullptr)) : -static_cast<int>(GetLastError()));
    if (f != INVALID_HANDLE_VALUE) CloseHandle(f);
}

static HANDLE g_dir;
static OVERLAPPED g_io;

static void listen(BOOL tree) {
    BOOL ok = ReadDirectoryChangesW(g_dir, g_buffer, sizeof g_buffer, tree, FILE_NOTIFY_CHANGE_FILE_NAME | FILE_NOTIFY_CHANGE_DIR_NAME | FILE_NOTIFY_CHANGE_LAST_WRITE, nullptr, &g_io, nullptr);
    if (!ok) printf("listen: %lu\n", GetLastError());
}

static void hear(const char *what) {
    DWORD n = 0;
    bool there = WaitForSingleObject(g_io.hEvent, 5000) == WAIT_OBJECT_0;
    BOOL ok = there && GetOverlappedResult(g_dir, &g_io, &n, FALSE);
    printf("%s: %d\n", what, ok);
    if (ok) show(n);
}

int main() {
    RemoveDirectoryW(L"C:\\t\\changes\\sub");
    CreateDirectoryW(kDir, nullptr);
    CreateDirectoryW(L"C:\\t\\changes\\sub", nullptr);

    g_dir = CreateFileW(kDir, FILE_LIST_DIRECTORY, 7, nullptr, OPEN_EXISTING, FILE_FLAG_BACKUP_SEMANTICS | FILE_FLAG_OVERLAPPED, nullptr);
    g_io.hEvent = CreateEventW(nullptr, TRUE, FALSE, nullptr);
    listen(TRUE);
    printf("before: %lu\n", WaitForSingleObject(g_io.hEvent, 50));
    CreateDirectoryW(L"C:\\t\\changes\\new", nullptr);
    hear("new directory");
    // What happens between two requests is not lost.
    MoveFileW(L"C:\\t\\changes\\new", L"C:\\t\\changes\\renamed");
    listen(TRUE);
    hear("rename");
    RemoveDirectoryW(L"C:\\t\\changes\\renamed");
    listen(TRUE);
    hear("remove");
    CreateDirectoryW(L"C:\\t\\changes\\sub\\deep", nullptr);
    listen(TRUE);
    hear("in a subdirectory");
    RemoveDirectoryW(L"C:\\t\\changes\\sub\\deep");
    listen(TRUE);
    hear("gone there");
    listen(TRUE);
    CancelIoEx(g_dir, &g_io);
    DWORD n;
    BOOL ok = GetOverlappedResult(g_dir, &g_io, &n, TRUE);
    printf("cancelled: %d %lu\n", ok, GetLastError());
    CloseHandle(g_dir);

    HANDLE h = FindFirstChangeNotificationW(kDir, FALSE, FILE_NOTIFY_CHANGE_FILE_NAME);
    printf("first: %lu\n", WaitForSingleObject(h, 50));
    write(L"C:\\t\\changes\\a.txt", "one");
    printf("then: %lu\n", WaitForSingleObject(h, 5000));
    printf("next: %d\n", FindNextChangeNotification(h));
    printf("quiet: %lu\n", WaitForSingleObject(h, 50));
    DeleteFileW(L"C:\\t\\changes\\a.txt");
    printf("deleted: %lu\n", WaitForSingleObject(h, 5000));
    FindCloseChangeNotification(h);

    const wchar_t *file = L"C:\\t\\changes\\b.txt";
    write(file, "two", FILE_ATTRIBUTE_HIDDEN);
    printf("attributes %lx\n", GetFileAttributesW(file));
    printf("set: %d\n", SetFileAttributesW(file, FILE_ATTRIBUTE_READONLY | FILE_ATTRIBUTE_SYSTEM));
    printf("attributes %lx\n", GetFileAttributesW(file));
    write(file, "three");
    ok = DeleteFileW(file);
    printf("delete: %d %lu\n", ok, ok ? 0 : GetLastError());
    SetFileAttributesW(file, FILE_ATTRIBUTE_NORMAL);
    printf("attributes %lx\n", GetFileAttributesW(file));
    HANDLE f = CreateFileW(file, GENERIC_READ | GENERIC_WRITE, 0, nullptr, OPEN_EXISTING, 0, nullptr);
    FILETIME t = {0x12345600, 0x01D00000}, got = {};
    SetFileTime(f, nullptr, nullptr, &t);
    GetFileTime(f, nullptr, nullptr, &got);
    printf("time: %d\n", CompareFileTime(&t, &got));
    CloseHandle(f);
    printf("delete: %d\n", DeleteFileW(file));
    RemoveDirectoryW(L"C:\\t\\changes\\sub");
    printf("remove: %d\n", RemoveDirectoryW(kDir));
    return 0;
}
