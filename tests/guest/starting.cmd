@echo off
echo a line| C:\t\starting.exe 2>&1
C:\t\starting.exe > C:\t\starting.txt 2>&1 < nul
type C:\t\starting.txt
del C:\t\starting.txt
