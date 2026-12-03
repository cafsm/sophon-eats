@echo off
chcp 65001 >nul
title SOPHON EATS
cd /d %~dp0

if not exist target\sophon-auth.jar (
    echo [ERROR] target\sophon-auth.jar not found.
    echo Build it first:  mvn -DskipTests package
    echo Or run SophonAuthApplication in IntelliJ IDEA.
    pause
    exit /b 1
)

echo ============================================================
echo   SOPHON EATS  /  http://localhost:8090
echo   Admin : admin / 123456
echo   User  : 13800001111 / 123456
echo ============================================================
echo.

java -jar target\sophon-auth.jar

pause
