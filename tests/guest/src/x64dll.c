// A library for x64.cpp, built twice: the same code in the same place, and other data in another.
__declspec(dllexport) char room[ROOM] = {1};
__declspec(dllexport) volatile int value = VALUE;
__declspec(dllexport) __declspec(noinline) int answer(int x) { return value * 100 + x; }
