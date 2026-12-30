@echo off
set D=%TEMP%\pnt_files
if exist "%D%" rmdir /s /q "%D%"
mkdir "%D%"
cd /d "%D%"
echo line one> a.txt
echo line two>> a.txt
type a.txt
copy a.txt b.txt > nul
ren b.txt c.txt
mkdir sub
echo x> sub\y.txt
dir /b
dir /b /s *.txt | find /c ".txt"
del a.txt
if exist a.txt (echo a still there) else (echo a deleted)
xcopy /q /i sub sub2 > nul
type sub2\y.txt
rem A second name of a file (a copy where Android forbids links).
mklink /h link.txt c.txt > nul && type link.txt
mklink /h link.txt c.txt 2> nul || echo no second link of that name
cd /d %TEMP%
rmdir /s /q "%D%"
if exist "%D%" (echo dir remains) else (echo cleaned up)
