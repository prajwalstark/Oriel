@echo off
reg add HKCU\Software\OrielTest /v Num /t REG_DWORD /d 42 /f > nul
reg add HKCU\Software\OrielTest /v Str /d "some text" /f > nul
reg query HKCU\Software\OrielTest
reg delete HKCU\Software\OrielTest /f > nul
reg query HKCU\Software\OrielTest > nul 2>&1
echo after delete rc=%errorlevel%
