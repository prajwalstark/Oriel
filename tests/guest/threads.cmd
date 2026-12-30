@echo off
c:\t\threads.exe
start /b /wait /low C:\t\threads.exe class
rem What stays behind the others passes that on.
start /b /wait /low cmd /c C:\t\threads.exe class
C:\t\threads.exe class
