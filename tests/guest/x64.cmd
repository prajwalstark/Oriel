@echo off
C:\t\x64.exe
echo ended %errorlevel%
rem The other way: an ARM64 program that an x64 one starts, and back.
C:\t\x64.exe child
echo child %errorlevel%
