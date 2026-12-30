@echo off
echo hi | find "hi"
echo rc=%errorlevel%
echo nope | find "zzz"
echo rc=%errorlevel%
(echo pear& echo apple& echo fig) | sort
echo cherry> %TEMP%\s.txt
echo banana>> %TEMP%\s.txt
sort < %TEMP%\s.txt
type %TEMP%\s.txt | find /n "an"
del %TEMP%\s.txt
echo one two | more
