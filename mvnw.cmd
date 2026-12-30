@echo off
setlocal
set "MAVEN_VERSION=3.9.9"
set "CACHE_DIR=%USERPROFILE%\.m2\wrapper\dists\apache-maven-%MAVEN_VERSION%"
if exist "%CACHE_DIR%\bin\mvn.cmd" goto run
where mvn >nul 2>nul
if %ERRORLEVEL% EQU 0 goto installed
if not exist "%CACHE_DIR%" mkdir "%CACHE_DIR%"
curl.exe -fsSL "https://archive.apache.org/dist/maven/maven-3/%MAVEN_VERSION%/binaries/apache-maven-%MAVEN_VERSION%-bin.zip" -o "%CACHE_DIR%\maven.zip"
powershell -NoProfile -Command "Expand-Archive -Force '%CACHE_DIR%\maven.zip' '%CACHE_DIR%\unpack'; Move-Item '%CACHE_DIR%\unpack\apache-maven-%MAVEN_VERSION%\*' '%CACHE_DIR%\'; Remove-Item -Recurse -Force '%CACHE_DIR%\unpack'; Remove-Item '%CACHE_DIR%\maven.zip'"
:run
call "%CACHE_DIR%\bin\mvn.cmd" -f "%~dp0pom.xml" %*
exit /b %ERRORLEVEL%
:installed
call mvn -f "%~dp0pom.xml" %*
exit /b %ERRORLEVEL%
