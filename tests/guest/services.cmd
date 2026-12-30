@echo off
rem Windows' own service manager, lsass and RpcSs, started on demand.
sc query rpcss | find "SERVICE_NAME"
sc query rpcss | find /c "STOPPED"
sc qc rpcss | find "BINARY_PATH_NAME"
sc query nosuchservice >nul
echo missing: %errorlevel%
