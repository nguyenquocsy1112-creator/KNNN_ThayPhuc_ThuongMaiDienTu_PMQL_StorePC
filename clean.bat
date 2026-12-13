@echo off
rem ============================================
rem  Don sach class + build lai tu dau
rem  !!! HAY DONG ECLIPSE TRUOC KHI CHAY FILE NAY !!!
rem  (Eclipse dang mo ma xoa bin\ se lam Eclipse
rem   build lai bang cache cu -> sinh class loi)
rem ============================================
cd /d "%~dp0"

echo Xoa out\ ...
if exist "out" rd /s /q "out"

echo Xoa bin\ ...
if exist "bin" rd /s /q "bin"

echo.
echo Da xoa xong. Buoc tiep theo:
echo   1) Mo Eclipse, bam F5 (Refresh) tren project KNNN_CK
echo   2) Project ^> Clean...  roi chon KNNN_CK
echo   3) Run lai TrangChu  (hoac dung run.bat)
echo.
pause
