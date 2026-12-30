@echo off
reg add HKCU\Software\PocketNTTest /v Num /t REG_DWORD /d 42 /f > nul
reg add HKCU\Software\PocketNTTest /v Str /d "some text" /f > nul
reg query HKCU\Software\PocketNTTest
reg delete HKCU\Software\PocketNTTest /f > nul
reg query HKCU\Software\PocketNTTest > nul 2>&1
echo after delete rc=%errorlevel%
