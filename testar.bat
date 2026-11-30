@echo off
rem Roda os testes JUnit 5 pelo Maven Wrapper (na primeira vez ele baixa o Maven sozinho).
chcp 65001 >nul
cd /d "%~dp0"

where java >nul 2>nul || (
    echo JDK nao encontrado. Instale o JDK 17 ou superior e tente de novo.
    pause
    exit /b 1
)

call mvnw.cmd -B test
set RESULTADO=%ERRORLEVEL%
echo.
pause
exit /b %RESULTADO%
