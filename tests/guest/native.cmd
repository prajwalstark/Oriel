@echo off
rem ngen compiles a library ahead of time, as the shell has it do for those of PowerShell (shell/native.cpp).
set N=C:\Windows\Microsoft.NET\FrameworkArm64\v4.0.30319\ngen.exe
for %%l in (mscoree mscorlib) do if not exist C:\Windows\Microsoft.NET\Framework64\v4.0.30319\%%l.tlb copy C:\Windows\Microsoft.NET\FrameworkArm64\v4.0.30319\%%l.tlb C:\Windows\Microsoft.NET\Framework64\v4.0.30319 > nul
echo public class Native { public static int Main() { System.Console.WriteLine("runs"); return 0; } } > C:\t\native.cs
C:\Windows\Microsoft.NET\FrameworkArm64\v4.0.30319\csc.exe /nologo /out:C:\t\native.exe C:\t\native.cs
%N% install C:\t\native.exe /nodependencies /silent /nologo
echo compiled: %errorlevel%
dir /s /b C:\Windows\assembly\NativeImages_v4.0.30319_ARM64\native.ni.exe 2> nul | find /c "native.ni.exe"
C:\t\native.exe
%N% uninstall C:\t\native.exe /silent /nologo
echo removed: %errorlevel%
del C:\t\native.cs C:\t\native.exe
