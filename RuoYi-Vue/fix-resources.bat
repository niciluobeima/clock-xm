@echo off
REM Fix missing resources in target/classes (causes generator.yml / application.yml not found)
REM Usage: double-click this file when backend fails to start with FileNotFoundException
setlocal
set "JAVA_HOME=C:\Program Files\Java\jdk-21.0.11"
set "MVN=E:\maven\apache-maven-3.9.16\bin\mvn.cmd"

cd /d "%~dp0"
echo [1/2] Copying resources to target/classes ...
call "%MVN%" -q process-resources
if errorlevel 1 (
    echo [ERROR] mvn process-resources failed.
    pause
    exit /b 1
)

echo [2/2] Verifying ...
if exist "ruoyi-generator\target\classes\generator.yml" (echo   OK  generator.yml) else (echo   MISS generator.yml)
if exist "ruoyi-admin\target\classes\application.yml" (echo   OK  application.yml) else (echo   MISS application.yml)
if exist "ruoyi-admin\target\classes\application-druid.yml" (echo   OK  application-druid.yml) else (echo   MISS application-druid.yml)

echo.
echo Done. Now restart RuoYiApplication in IDEA.
pause
