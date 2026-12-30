// The user's profile, loaded and unloaded as Task Scheduler and browsers do it: it stays the one of the person, and no
// temporary one is made.
#include <windows.h>
#include <userenv.h>
#include <stdio.h>
#include <string.h>
#pragma comment(lib, "userenv")
#pragma comment(lib, "advapi32")

static const wchar_t* kSid = L"S-1-5-21-1385281523-3014575127-2380912836-1000";

static int folders() {  // in C:\Users, temporary ones
    WIN32_FIND_DATAW f;
    HANDLE h = FindFirstFileW(L"C:\\Users\\TEMP*", &f);
    int n = 0;
    if (h != INVALID_HANDLE_VALUE) {
        do ++n;
        while (FindNextFileW(h, &f));
        FindClose(h);
    }
    return n;
}

static void look(const char* when, HANDLE token) {
    wchar_t path[300] = L"?", key[300] = L"SOFTWARE\\Microsoft\\Windows NT\\CurrentVersion\\ProfileList\\", dir[300] = L"?";
    wcscat(key, kSid);
    DWORD size = sizeof path;
    RegGetValueW(HKEY_LOCAL_MACHINE, key, L"ProfileImagePath", RRF_RT_ANY, 0, path, &size);
    size = 300;
    GetUserProfileDirectoryW(token, dir, &size);
    DWORD type = 99;
    GetProfileType(&type);
    printf("%s: %ls, %ls, type %lx\n", when, path, dir, type);
}

int main() {
    HANDLE token;
    if (!OpenProcessToken(GetCurrentProcess(), TOKEN_ALL_ACCESS, &token)) return printf("no token: %lu\n", GetLastError()), 1;
    const int before = folders();
    look("before", token);
    for (int i = 0; i < 2; ++i) {
        PROFILEINFOW p = {sizeof p, PI_NOUI, (wchar_t*)L"user"};
        SetLastError(0);
        const BOOL loaded = LoadUserProfileW(token, &p);
        const DWORD error = loaded ? 0 : GetLastError();
        look(loaded ? "loaded" : "not loaded", token);
        if (error) printf("  error %lu\n", error);
        HKEY env = 0;
        printf("  its registry: %s\n", p.hProfile && !RegOpenKeyExW((HKEY)p.hProfile, L"Environment", 0, KEY_READ, &env) ? "yes" : "no");
        if (env) RegCloseKey(env);
        if (loaded) {
            const BOOL gone = UnloadUserProfile(token, p.hProfile);
            const DWORD e = gone ? 0 : GetLastError();
            look(gone ? "unloaded" : "not unloaded", token);
            if (e) printf("  error %lu\n", e);
        }
        HKEY own = 0;
        printf("  the person's own registry: %s\n", RegOpenKeyExW(HKEY_CURRENT_USER, L"Environment", 0, KEY_READ, &own) ? "gone" : "there");
        if (own) RegCloseKey(own);
    }
    printf("temporary folders made: %d\n", folders() - before);
}
