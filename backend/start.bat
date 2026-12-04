@echo off
setlocal enabledelayedexpansion

REM Jalankan Back End Rindawn (Ktor) dari folder backend/.
REM Pemakaian:
REM   backend\start.bat        -> jalankan migrasi Flyway + seed CSV + nyalakan server (port 8080)
REM   backend\start.bat seed   -> hanya migrasi Flyway + import ulang 3 dataset CSV lalu keluar

set "TASK=%~1"
if "%TASK%"=="" set "TASK=run"

REM Pilih JDK 21 (diperlukan oleh backend/build.gradle.kts)
if exist "%USERPROFILE%\.jdks\jbr-21.0.11\bin\java.exe" (
    set "JAVA_HOME=%USERPROFILE%\.jdks\jbr-21.0.11"
)

REM Cari Gradle 8.7 dari cache wrapper Android Studio
set "GRADLE_BIN="
for /d %%D in ("%USERPROFILE%\.gradle\wrapper\dists\gradle-8.7-bin\*") do (
    if exist "%%D\gradle-8.7\bin\gradle.bat" set "GRADLE_BIN=%%D\gradle-8.7\bin\gradle.bat"
)

if "%GRADLE_BIN%"=="" (
    echo [ERROR] Gradle 8.7 tidak ditemukan di %USERPROFILE%\.gradle\wrapper\dists\gradle-8.7-bin\
    echo Buka proyek ini sekali di Android Studio agar Gradle 8.7 terunduh otomatis.
    exit /b 1
)

echo Menjalankan Rindawn Backend (task: %TASK%)...

REM Otomatis set `adb reverse tcp:8080 tcp:8080` ke semua HP/Emulator yang terhubung (USB / Wireless Debugging)
set "ADB_BIN=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
if exist "%ADB_BIN%" (
    for /f "skip=1 tokens=1,2" %%A in ('"%ADB_BIN%" devices') do (
        if "%%B"=="device" (
            echo [ADB] Forwarding port 8080 untuk device %%A...
            "%ADB_BIN%" -s %%A reverse tcp:8080 tcp:8080 >nul 2>&1
        )
    )
)

pushd "%~dp0"
call "%GRADLE_BIN%" %TASK% --no-daemon
set "EXIT_CODE=%ERRORLEVEL%"
popd
exit /b %EXIT_CODE%
