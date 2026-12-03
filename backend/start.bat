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
pushd "%~dp0"
call "%GRADLE_BIN%" %TASK% --no-daemon
set "EXIT_CODE=%ERRORLEVEL%"
popd
exit /b %EXIT_CODE%
