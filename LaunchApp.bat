@echo off
cd /d "%~dp0"
call mvnw.cmd javafx:run
if %errorlevel% neq 0 (
    echo.
    echo Failed to launch Expense Tracker. See error details above.
    pause
)
