// A program that starts another without a word about standard handles, and lets it inherit none: what the other prints goes
// where its own output does. With "say", it is the other one.
#include <windows.h>
#include <cstdio>
#include <cstring>

int main(int argc, char **argv) {
    if (argc > 1 && !strcmp(argv[1], "say")) {
        printf("said by the child\n");
        fprintf(stderr, "and to its errors\n");
        char line[64] = {};
        if (fgets(line, sizeof line, stdin)) printf("it read: %s", line);
        return 7;
    }
    char self[MAX_PATH], command[MAX_PATH + 16];
    GetModuleFileNameA(nullptr, self, MAX_PATH);
    snprintf(command, sizeof command, "\"%s\" say", self);
    STARTUPINFOA si = {sizeof si};
    PROCESS_INFORMATION pi;
    if (!CreateProcessA(nullptr, command, nullptr, nullptr, FALSE, 0, nullptr, nullptr, &si, &pi)) return printf("error %lu\n", GetLastError());
    WaitForSingleObject(pi.hProcess, INFINITE);
    DWORD code = 0;
    GetExitCodeProcess(pi.hProcess, &code);
    printf("child %lu\n", code);
    fflush(stdout);

    // A file for cmd.exe is no program, and is started all the same: with cmd.exe.
    const char *batch = "C:\\t\\a batch.cmd";
    FILE *f = fopen(batch, "wb");
    if (!f) return 1;
    fputs("@echo batch: %1 %2\r\n@exit 5\r\n", f);
    fclose(f);
    snprintf(command, sizeof command, "\"%s\" one two", batch);
    if (!CreateProcessA(nullptr, command, nullptr, nullptr, FALSE, 0, nullptr, nullptr, &si, &pi)) {
        printf("batch: error %lu\n", GetLastError());
    } else {
        WaitForSingleObject(pi.hProcess, INFINITE);
        GetExitCodeProcess(pi.hProcess, &code);
        printf("batch %lu\n", code);
    }
    DeleteFileA(batch);
}
