@echo off
cd /d "%~dp0"
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -d out -encoding UTF-8 @sources.txt
del sources.txt
if errorlevel 1 (
    echo Compilation failed!
    pause
    exit /b 1
)
java -cp out Main
if errorlevel 1 pause
