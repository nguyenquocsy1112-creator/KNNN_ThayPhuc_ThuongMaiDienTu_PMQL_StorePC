@echo off
rem ============================================
rem  Build du an KNNN_CK (Java 17 compatible)
rem  Dung javac --release 17 de chay duoc ca
rem  Java 17 (Eclipse JustJ) lan Java 21 (JDK)
rem
rem  Class duoc ghi vao  out\  (khong dung bin\)
rem  -> bin\ la thu muc Eclipse tu quan ly; neu javac
rem     xoa/ghi de bin\ thi Eclipse se build lai bang
rem     cache cu va sinh class loi:
rem     "Unresolved compilation problem: AppIcons cannot be resolved"
rem  Sau khi build xong se dong bo out\ -> bin\ (neu co)
rem  de bam Run trong Eclipse van chay duoc.
rem ============================================
cd /d "%~dp0"
setlocal enabledelayedexpansion

if not exist "out" mkdir "out"

rem Xoa .class cu trong out\ (bin\ giu nguyen)
del /q /s "out\*.class" >nul 2>&1

set FILES=
for /r "src" %%f in (*.java) do set FILES=!FILES! "%%f"

echo Dang bien dich voi --release 17 ...
javac --release 17 -encoding UTF-8 -d out !FILES!
if errorlevel 1 (
    echo LOI: Bien dich that bai!
    exit /b 1
)

rem Dong bo sang bin\ de Eclipse "Run" dung class moi
rem (chi ghi de file .class, khong xoa -> khong kich hoat rebuild cua Eclipse)
if exist "bin" (
    xcopy "out\*" "bin\" /E /Y /I /Q >nul 2>&1
)

echo OK - thanh cong! Class file version 61 ^(Java 17^)
echo Thu muc class: out\   ^(chay bang run.bat^)
endlocal
