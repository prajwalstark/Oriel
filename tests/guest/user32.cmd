@echo off
rem Tools that load user32, which needs win32k.
echo apple banana | findstr /i "BANANA"
echo rc=%errorlevel%
