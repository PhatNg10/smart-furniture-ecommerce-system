@echo off
rem Bam dup vao file nay de chay website, trang http://localhost:8080 tu mo khi san sang
setlocal
title Website noi that
set "DRIVE="
set "MADE="
set "SEPAY="
cd /d "%~dp0"

if not exist "backend\mvnw.cmd" goto wrong_folder
if not exist ".env" goto no_env

rem Website dang chay san thi chi mo trinh duyet
call :check_port localhost 8080
if not errorlevel 1 goto already_running

rem Can JDK 25 tro len, uu tien ban trong JAVA_HOME
set "JAVA_CMD=java"
if defined JAVA_HOME set "JAVA_CMD=%JAVA_HOME%\bin\java.exe"
set "JAVA_FULL="
set "JAVA_MAJOR="
"%JAVA_CMD%" -version 2>"%TEMP%\chay-website-java.txt"
for /f "usebackq tokens=3" %%v in (`findstr /i "version" "%TEMP%\chay-website-java.txt"`) do if not defined JAVA_FULL set "JAVA_FULL=%%~v"
del "%TEMP%\chay-website-java.txt" >nul 2>&1
if not defined JAVA_FULL goto no_java
for /f "delims=.-+" %%m in ("%JAVA_FULL%") do set "JAVA_MAJOR=%%m"
if %JAVA_MAJOR% LSS 25 goto old_java

rem Doc dia chi MySQL trong .env
set "DB_HOST=localhost"
set "DB_PORT=3306"
for /f "usebackq tokens=1,2 delims==" %%a in (".env") do (
  if "%%a"=="DB_HOST" if not "%%b"=="" set "DB_HOST=%%b"
  if "%%a"=="DB_PORT" if not "%%b"=="" set "DB_PORT=%%b"
)
call :check_port %DB_HOST% %DB_PORT%
if errorlevel 1 goto no_mysql

rem Java tren Windows co the loi khi duong dan co dau, nen gan thu muc du an vao mot o dia tam.
rem File danh dau giup nhan ra o dia da gan tu lan chay truoc de dung lai
set "MARK=.chay-website-%RANDOM%%RANDOM%.tmp"
type nul > "%MARK%"
for %%d in (S T U V W X Y Z R Q P O) do if not defined DRIVE if exist "%%d:\%MARK%" set "DRIVE=%%d:"
del "%MARK%" >nul 2>&1
if defined DRIVE goto run
for %%d in (S T U V W X Y Z R Q P O) do if not defined DRIVE call :map_drive %%d:
if not defined DRIVE goto no_drive

:run
call :start_sepay
echo Dang khoi dong, lan dau co the mat vai phut de tai thu vien.
echo Trinh duyet se tu mo khi website san sang.
echo Muon tat website: bam Ctrl+C hoac dong cua so nay.
echo.
start "" /b powershell -NoProfile -Command "for ($i = 0; $i -lt 300; $i++) { try { (New-Object Net.Sockets.TcpClient('localhost', 8080)).Close(); Start-Process 'http://localhost:8080'; break } catch { Start-Sleep 2 } }"
cd /d "%DRIVE%\backend"
call mvnw.cmd spring-boot:run
cd /d "%~dp0"
if defined SEPAY call :stop_sepay
if defined MADE subst %DRIVE% /d >nul 2>&1
echo.
echo Website da dung. Neu vua mo da dung thi doc dong co chu ERROR o phia tren.
echo Hay gap: sai DB_USERNAME, DB_PASSWORD trong .env, hoac chua tao co so du lieu smart_furniture.
goto end

:check_port
powershell -NoProfile -Command "try { (New-Object Net.Sockets.TcpClient('%1', %2)).Close(); exit 0 } catch { exit 1 }"
exit /b %errorlevel%

rem Nhan thong bao co tien tu SePay Test mode. Chua cai SePay CLI thi bo qua, website van chay
:start_sepay
set "PATH=%PATH%;%LOCALAPPDATA%\Programs\sepay"
set "FOUND="
for %%s in (sepay.exe sepay.cmd) do if not "%%~$PATH:s"=="" set "FOUND=1"
if not defined FOUND goto no_sepay
call sepay auth status >nul 2>&1
if not errorlevel 1 goto listen_sepay
echo Chua dang nhap SePay, hay xac nhan tren trinh duyet.
call sepay login
if errorlevel 1 goto no_login
:listen_sepay
set "SEPAY=1"
call :stop_sepay
if not exist "backend\logs" mkdir "backend\logs"
start "" /b cmd /c "sepay webhook listen --forward localhost:8080/api/webhooks/sepay --no-input >backend\logs\sepay.log 2>&1 <nul"
echo Da bat nhan thong bao SePay, ket qua ghi o backend\logs\sepay.log
exit /b
:no_sepay
echo Chua cai SePay CLI nen don hang khong tu nhan thong bao tu SePay Test mode.
exit /b
:no_login
echo Chua dang nhap duoc SePay, website van chay nhung khong nhan thong bao thanh toan.
exit /b

rem Chi tat lenh nhan thong bao cua website nay
:stop_sepay
powershell -NoProfile -Command "Get-CimInstance Win32_Process | Where-Object { $_.Name -in 'sepay.exe','node.exe' -and $_.CommandLine -like '*webhook*listen*localhost:8080/api/webhooks/sepay*' } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }" >nul 2>&1
exit /b

:map_drive
if exist %1\ exit /b
subst %1 "%CD%" >nul 2>&1
if errorlevel 1 exit /b
set "DRIVE=%1"
set "MADE=1"
exit /b

:already_running
echo Cong 8080 dang duoc dung, mo http://localhost:8080
echo Neu hien ra trang khac thi hay tat chuong trinh dang dung cong 8080 roi chay lai.
start "" http://localhost:8080
goto end

:wrong_folder
echo Khong thay thu muc backend. File nay phai nam o ngay dau thu muc du an.
goto end

:no_env
echo Chua co file .env. Hay chep .env.example thanh .env roi dien tai khoan MySQL va cac gia tri con trong.
goto end

:no_java
echo Chua cai JDK 25, hoac JAVA_HOME tro sai cho. Tai tai https://adoptium.net roi chay lai.
goto end

:old_java
echo Dang dung Java %JAVA_FULL%, du an can JDK 25. Hay cai JDK 25 hoac sua JAVA_HOME.
goto end

:no_mysql
echo Khong ket noi duoc MySQL o %DB_HOST%:%DB_PORT%. Hay bat MySQL roi chay lai.
goto end

:no_drive
echo Khong gan duoc o dia tam. Hay bo bot o dia da gan bang lenh subst roi chay lai.
goto end

:end
echo.
pause
