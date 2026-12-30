@echo off
setlocal
set "MAVEN_VERSION=3.9.9"
set "CACHE_DIR=%USERPROFILE%\.m2\wrapper\dists\apache-maven-%MAVEN_VERSION%"
if exist "%CACHE_DIR%\apache-maven-%MAVEN_VERSION%\bin\mvn.cmd" goto run
where mvn >nul 2>nul
if %ERRORLEVEL% EQU 0 goto installed
if not exist "%CACHE_DIR%" mkdir "%CACHE_DIR%"
curl.exe -fsSL "https://archive.apache.org/dist/maven/maven-3/%MAVEN_VERSION%/binaries/apache-maven-%MAVEN_VERSION%-bin.tar.gz" -o "%CACHE_DIR%\maven.tar.gz"
if errorlevel 1 goto download_failed
tar.exe -xzf "%CACHE_DIR%\maven.tar.gz" -C "%CACHE_DIR%"
if errorlevel 1 goto extract_failed
del "%CACHE_DIR%\maven.tar.gz"
:run
call "%CACHE_DIR%\apache-maven-%MAVEN_VERSION%\bin\mvn.cmd" -f "%~dp0pom.xml" %*
exit /b %ERRORLEVEL%
:installed
call mvn -f "%~dp0pom.xml" %*
exit /b %ERRORLEVEL%
:download_failed
echo Maven bootstrap failed. Check network access to archive.apache.org.
exit /b 1
:extract_failed
echo Maven archive extraction failed. Remove the incomplete cache and retry.
exit /b 1
