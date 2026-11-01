@echo off
rem Keystone dedicated server. Needs Java 25 on PATH.
cd /d "%~dp0"
java -jar keystone-installer.jar --server --dir . --if-missing || goto :end
java @.keystone/server.args nogui %*
:end
pause
