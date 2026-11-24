@echo off
cd /d "%~dp0prototype-java-3d"
if not exist "build\install\fortressguard-java-3d\lib" (
    call gradlew.bat installDist --no-daemon
    if errorlevel 1 pause & exit /b 1
)
java -cp "build\install\fortressguard-java-3d\lib\*" id.ac.kampus.fortressguard.ui3d.App3D
if errorlevel 1 pause
