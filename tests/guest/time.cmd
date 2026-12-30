@echo off
rem The phone's time zone is Windows' too. The script gives _helper.cmd a time of 0:00 UTC.
rem How a date is written depends on the language of Windows.
for %%f in (C:\t\_helper.cmd) do set t=%%~tf
echo %t% | findstr 2026 | findstr 01/15 | findstr 05:30 >nul && echo January 15, 5:30
for /f "tokens=3" %%b in ('reg query HKLM\SYSTEM\CurrentControlSet\Control\TimeZoneInformation /v ActiveTimeBias') do set /a bias=%%b
for /f "tokens=2,*" %%a in ('reg query HKLM\SYSTEM\CurrentControlSet\Control\TimeZoneInformation /v TimeZoneKeyName') do echo zone %%b
echo bias %bias%
