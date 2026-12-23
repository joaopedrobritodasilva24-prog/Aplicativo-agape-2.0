@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"
title Agape Church - teste em Wi-Fi privado
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "PATH=%JAVA_HOME%\bin;%PATH%"
where java.exe >nul 2>&1
if errorlevel 1 (
  echo Instale o JDK 17 ou 21 e abra este arquivo novamente.
  pause
  exit /b 1
)
echo Iniciando o teste local. Use dados ficticios e uma rede privada.
for %%v in (AGAPE_ORIGEM AGAPE_DADOS AGAPE_CONTAINER AGAPE_PORTA AGAPE_SENHA_ADM AGAPE_YOUVERSION_APP_KEY AGAPE_RESEND_API_KEY AGAPE_EMAIL_DE) do set "%%v="
java -Dfile.encoding=UTF-8 servidor\Servidor.java --wifi
if errorlevel 1 pause
endlocal
