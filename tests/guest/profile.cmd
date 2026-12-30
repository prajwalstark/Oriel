@echo off
rem The user's profile stays the person's own when a program loads it (src\profile.cpp).
sc start ProfSvc >nul 2>&1
for /l %%i in (1,1,20) do sc query ProfSvc | find "RUNNING" >nul || ping -n 2 127.0.0.1 >nul
C:\t\profile.exe
echo exit code %errorlevel%
