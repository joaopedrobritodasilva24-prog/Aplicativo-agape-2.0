@echo off
setlocal
chcp 65001 >nul
cd /d "%~dp0"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "PATH=%JAVA_HOME%\bin;%PATH%"
java -Dfile.encoding=UTF-8 tools\Previa.java
if errorlevel 1 (
  echo Falha ao gerar a pagina. Confira o JDK e as mensagens acima.
) else (
  echo Interface local gerada. O servidor detecta automaticamente se houve mudancas.
  echo Para hospedagem na internet, publique a nova versao no mesmo servico.
)
pause
endlocal
