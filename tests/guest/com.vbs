' In-process objects from the registry, a child process, and the registry through WScript.Shell.
Set f = CreateObject("Scripting.FileSystemObject")
WScript.Echo "fso " & f.FolderExists("C:\Windows")
Set s = CreateObject("WScript.Shell")
WScript.Echo "shell " & s.ExpandEnvironmentStrings("%SystemRoot%")
Set d = CreateObject("Scripting.Dictionary")
d.Add "a", 1
WScript.Echo "dict " & d.Count
Set e = s.Exec("cmd.exe /c echo from child")
WScript.Echo "exec " & Trim(Replace(e.StdOut.ReadAll, vbCrLf, ""))
s.RegWrite "HKCU\Software\PntTest\V", 7, "REG_DWORD"
WScript.Echo "reg " & s.RegRead("HKCU\Software\PntTest\V")
s.RegDelete "HKCU\Software\PntTest\V"
Set x = CreateObject("MSXML2.DOMDocument.6.0")
x.loadXML "<a><b>text</b></a>"
WScript.Echo "xml " & x.selectSingleNode("/a/b").text
On Error Resume Next
Set n = CreateObject("No.Such.Class")
WScript.Echo "missing " & Err.Number
