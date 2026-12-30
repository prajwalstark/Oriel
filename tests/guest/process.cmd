@echo off
cmd /c exit 3
echo child rc=%errorlevel%
cmd /c "echo nested & exit /b 0"
echo rc=%errorlevel%
call %~dp0_helper.cmd alpha
echo back rc=%errorlevel%
for /f "tokens=2 delims==" %%v in ('cmd /c set PROCESSOR_ARCHITECTURE') do echo arch=%%v
for /f %%l in ('echo captured') do echo got %%l
