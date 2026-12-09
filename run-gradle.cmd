@echo off
setlocal
for %%I in ("%~dp0..") do set "FROST_ROOT=%%~fI"
set "JAVA_HOME=%FROST_ROOT%\tools\jdk21\jdk-21.0.13.1+2"
set "GRADLE_USER_HOME=%FROST_ROOT%\gradle-home"
set "PATH=%JAVA_HOME%\bin;%PATH%"
call "%FROST_ROOT%\tools\gradle\gradle-9.2.0\bin\gradle.bat" --no-daemon %*
endlocal
