@REM Maven Wrapper script for Windows
@REM This script downloads and runs Maven

@echo off
setlocal

set MAVEN_PROJECTBASEDIR=%~dp0

set WRAPPER_JAR=%MAVEN_PROJECTBASEDIR%\.mvn\wrapper\maven-wrapper.jar
set WRAPPER_PROPERTIES=%MAVEN_PROJECTBASEDIR%\.mvn\wrapper\maven-wrapper.properties

@REM If Maven is installed locally, use it
where mvn >nul 2>nul
if %ERRORLEVEL% EQU 0 (
    mvn %*
    exit /b %ERRORLEVEL%
)

echo ERROR: Maven is not installed. Please install Maven or use an IDE with embedded Maven.
exit /b 1
