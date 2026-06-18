@echo off
setlocal EnableDelayedExpansion

set "_JDK17="

for /d %%J in ("C:\Program Files\Java\jdk-17*") do set "_JDK17=%%J"
if not defined _JDK17 if exist "C:\Program Files\Java\jdk-17" set "_JDK17=C:\Program Files\Java\jdk-17"
for /d %%J in ("C:\Program Files\Eclipse Adoptium\jdk-17*") do if not defined _JDK17 set "_JDK17=%%J"

if not defined _JDK17 if defined JAVA_HOME (
    "%JAVA_HOME%\bin\java.exe" -version 2>&1 | findstr /C:"version \"17" >nul
    if not errorlevel 1 set "_JDK17=!JAVA_HOME!"
)

if not defined _JDK17 (
    echo ERROR: Java 17+ not found. Install JDK 17 or set JAVA_HOME to a JDK 17 install.
    echo Example: set JAVA_HOME=C:\Program Files\Java\jdk-17.0.18
    exit /b 1
)

set "JAVA_HOME=%_JDK17%"
echo Using JAVA_HOME=%JAVA_HOME%

mvn %*
