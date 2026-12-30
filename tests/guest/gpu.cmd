@echo off
rem The same scenes drawn by WARP and by the GPU driver have to look the same (src\gpu.cpp).
C:\t\gpu.exe
echo exit code %errorlevel%
