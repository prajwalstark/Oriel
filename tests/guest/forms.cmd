@echo off
rem A WinForms and a WPF window, compiled here.
set F=C:\Windows\Microsoft.NET\FrameworkArm64\v4.0.30319
%F%\csc.exe /nologo /nowarn:1701 /lib:%F%\WPF /r:PresentationFramework.dll,PresentationCore.dll,WindowsBase.dll,System.Xaml.dll /out:C:\t\forms.exe C:\t\forms.cs
C:\t\forms.exe
echo exit code %errorlevel%
del C:\t\forms.exe
