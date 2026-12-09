@echo off
setlocal
title Core Client build
echo.
echo  == 1/3  Building the client mod (needs Java 21 JDK) ==
cd /d "%~dp0client-mod"
call gradlew.bat build
if errorlevel 1 goto fail

echo.
echo  == 2/3  Bundling the mod into the launcher ==
cd /d "%~dp0"
if not exist launcher\mods mkdir launcher\mods
del /q launcher\mods\*.jar 2>nul
copy /y client-mod\build\libs\core-client-*.jar launcher\mods\ >nul
if errorlevel 1 goto fail

echo.
echo  == 3/3  Building the launcher installer (needs Node.js) ==
cd /d "%~dp0launcher"
call npm install
if errorlevel 1 goto fail
call npm run dist:win
if errorlevel 1 goto fail

echo.
echo  Done! Your installer is in launcher\dist\
explorer "%~dp0launcher\dist"
pause
exit /b 0

:fail
echo.
echo  Build failed. Scroll up to see the error.
pause
exit /b 1
