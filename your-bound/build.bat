@echo off
cd /d "%~dp0"
echo ============================================
echo  Compilando o Your Bound
echo ============================================
echo.
echo %~dp0 | findstr /i "\\Temp\\" >nul
if not errorlevel 1 (
  echo ERRO: voce abriu de dentro do .zip. Extraia o zip primeiro ^(botao direito - Extrair tudo^) e rode de novo.
  pause
  exit /b 1
)

rem --- procura um Java 17 instalado
set "JH="
for /d %%D in ("C:\Program Files\Eclipse Adoptium\jdk-17*" "C:\Program Files\Java\jdk-17*" "C:\Program Files\Microsoft\jdk-17*" "C:\Program Files\Zulu\zulu-17*" "C:\Program Files\Amazon Corretto\jdk17*" "C:\Program Files\BellSoft\LibericaJDK-17*") do set "JH=%%~fD"
if defined JH (
  set "JAVA_HOME=%JH%"
  set "PATH=%JH%\bin;%PATH%"
)

java -version 2>&1 | findstr /c:"version \"17" >nul
if errorlevel 1 (
  echo ============================================
  echo  Falta o Java 17 ^(o seu PC tem outra versao^).
  echo  Vou abrir a pagina de download: escolha o instalador .msi
  echo  do Temurin 17 ^(Windows x64^), instale com as opcoes padrao
  echo  e depois rode este build.bat de novo.
  echo ============================================
  start "" "https://adoptium.net/temurin/releases/?version=17&os=windows&arch=x64&package=jdk"
  pause
  exit /b 1
)

echo Usando:
java -version
echo.
echo Isso precisa de internet; na 1a vez demora 5-10 min. Nao feche a janela.
echo.
call gradlew.bat build --console=plain > build-log.txt 2>&1
type build-log.txt
echo.
if errorlevel 1 (
  echo ============================================
  echo  FALHOU. Mande para o Claude o arquivo build-log.txt
  echo  ^(ou as ultimas 30 linhas acima^).
  echo ============================================
  pause
  exit /b 1
)
dir /b build\libs\*.jar >nul 2>&1
if errorlevel 1 (
  echo FALHOU: o build terminou mas nao achei o .jar. Mande o build-log.txt para o Claude.
  pause
  exit /b 1
)
echo ============================================
echo  SUCESSO! O mod esta em: build\libs
echo ============================================
explorer build\libs
pause
