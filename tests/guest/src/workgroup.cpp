// Whether the computer is in a domain, which the Workstation service knows. It starts when somebody asks.
#include <windows.h>
#include <lm.h>
#include <cstdio>

int main() {
    LPWSTR name = nullptr;
    NETSETUP_JOIN_STATUS status{};
    DWORD r = NetGetJoinInformation(nullptr, &name, &status);
    std::printf("join information: %lu, status %d, %ls\n", r, status, name ? name : L"-");
    if (name) NetApiBufferFree(name);
}
