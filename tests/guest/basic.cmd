@echo off
echo basic: start
set A=5
set /a B=A*3+1
echo.
echo B=%B%
if %B% GTR 10 (echo big) else (echo small)
for %%i in (one two three) do echo item %%i
for /l %%n in (1,2,7) do echo n=%%n
set S=Hello World
echo %S:World=PocketNT%
echo %S:~0,5%
setlocal
set A=inner
endlocal
echo A=%A%
call :sub x y
echo after sub %errorlevel%
goto :eof
:sub
echo sub got %1 %2
exit /b 7
