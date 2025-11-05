@echo off
echo ================================================
echo COBOL Parser Python Wrapper Setup
echo ================================================
echo.

rem Check Python
echo [1/4] Checking Python installation...
where python >nul 2>nul
if %errorlevel% neq 0 (
    echo ERROR: Python is not installed or not in PATH
    echo Please install Python from https://www.python.org/
    pause
    exit /b 1
)
python --version
echo.

rem Check Java
echo [2/4] Checking Java installation...
where java >nul 2>nul
if %errorlevel% neq 0 (
    echo ERROR: Java is not installed or not in PATH
    echo Please install Java JDK
    pause
    exit /b 1
)
java -version
echo.

rem Check Maven
echo [3/4] Checking Maven installation...
where mvn >nul 2>nul
if %errorlevel% neq 0 (
    echo ERROR: Maven is not installed or not in PATH
    echo Please install Maven
    pause
    exit /b 1
)
mvn -version
echo.

rem Build JAR
echo [4/4] Building COBOL Parser JAR...
if exist "pom.xml" (
    echo Building from source...
    call mvn clean package
    if %errorlevel% equ 0 (
        echo.
        echo ✓ JAR built successfully: target\cobol-parser-cli.jar
        echo.
        echo ================================================
        echo Setup Complete!
        echo ================================================
        echo.
        echo Usage:
        echo   python cobol_parser.py target\cobol-parser-cli.jar your-file.cbl
        echo   python cobol_ast_analyzer.py target\cobol-parser-cli.jar cobol-folder
        echo.
    ) else (
        echo.
        echo ERROR: Build failed
        pause
        exit /b 1
    )
) else (
    echo ERROR: pom.xml not found
    echo Please ensure you're in the correct directory
    pause
    exit /b 1
)

pause