@echo off
rem ============================================
rem  Chay ung dung KNNN_CK - SVT STORE
rem  Tu dong build lai bang javac roi chay tu out\
rem  (khong phu thuoc class cu trong bin\ cua Eclipse)
rem ============================================
cd /d "%~dp0"

call build.bat
if errorlevel 1 (
    echo.
    echo BUILD THAT BAI - xem loi phia tren.
    exit /b 1
)

java -cp "out;lib\mssql-jdbc-13.6.3.jre11.jar" TrangChu.TrangChu
