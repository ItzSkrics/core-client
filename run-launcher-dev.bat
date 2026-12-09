@echo off
rem Starts the launcher without packaging it (handy while changing the UI).
cd /d "%~dp0client-mod"
call gradlew.bat build || (pause & exit /b 1)
cd /d "%~dp0"
if not exist launcher\mods mkdir launcher\mods
del /q launcher\mods\*.jar 2>nul
copy /y client-mod\build\libs\core-client-*.jar launcher\mods\ >nul
cd /d "%~dp0launcher"
call npm install && call npm start
