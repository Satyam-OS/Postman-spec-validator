@echo off
echo ==========================================
echo OpenAPI Postman Validator (Java 21)
echo ==========================================
echo.

java -version >nul 2>&1
if errorlevel 1 (
    echo ERROR: Java not installed!
    pause
    exit /b 1
)

echo Starting application...
echo.
mvn spring-boot:run
pause
