@echo off
REM ==========================================================================
REM  CEmestre - Etapa 4 (Java): compila y empaqueta dist\CEmestre.jar
REM
REM  Uso (desde cualquier carpeta):
REM      etapa4_java\build.bat          compila y genera el jar
REM      etapa4_java\build.bat test     ademas corre las pruebas unitarias
REM
REM  Requiere JDK 17 o superior (javac y jar). Usa JAVA_HOME si esta definido;
REM  si no, usa los que esten en el PATH.
REM ==========================================================================
setlocal enabledelayedexpansion
cd /d "%~dp0"

set "LIB_JSON=lib\json-20260814.jar"
set "CLASES=build\classes"
set "JAR_SALIDA=dist\CEmestre.jar"

if defined JAVA_HOME (
    set "JAVAC=%JAVA_HOME%\bin\javac.exe"
    set "JAR=%JAVA_HOME%\bin\jar.exe"
    set "JAVA=%JAVA_HOME%\bin\java.exe"
) else (
    set "JAVAC=javac"
    set "JAR=jar"
    set "JAVA=java"
)

"%JAVAC%" -version >nul 2>&1
if errorlevel 1 (
    echo [ERROR] No se encontro javac. Instala un JDK 17+ y define JAVA_HOME o agregalo al PATH.
    exit /b 1
)

echo [1/4] Limpiando compilacion anterior...
if exist build rmdir /s /q build
mkdir "%CLASES%"
if not exist dist mkdir dist

echo [2/4] Compilando fuentes...
REM Lista de fuentes con rutas relativas y "/" (las comillas evitan problemas con espacios)
for /r src %%f in (*.java) do (
    set "ruta=%%f"
    set "ruta=!ruta:%CD%\=!"
    set "ruta=!ruta:\=/!"
    echo "!ruta!">> build\fuentes.txt
)
"%JAVAC%" -encoding UTF-8 --release 17 -cp "%LIB_JSON%" -d "%CLASES%" @build\fuentes.txt
if errorlevel 1 (
    echo [ERROR] La compilacion fallo.
    exit /b 1
)

echo [3/4] Incluyendo la libreria org.json dentro del jar...
pushd "%CLASES%"
"%JAR%" xf "..\..\%LIB_JSON%"
popd
REM Se quitan el manifest y la parte multi-release de org.json para usar el nuestro
if exist "%CLASES%\META-INF\MANIFEST.MF" del /q "%CLASES%\META-INF\MANIFEST.MF"
if exist "%CLASES%\META-INF\versions" rmdir /s /q "%CLASES%\META-INF\versions"

echo [4/4] Empaquetando %JAR_SALIDA%...
if exist "%JAR_SALIDA%" del /q "%JAR_SALIDA%"
"%JAR%" --create --file "%JAR_SALIDA%" --manifest MANIFEST.MF -C "%CLASES%" .
if errorlevel 1 (
    echo [ERROR] No se pudo crear el jar.
    exit /b 1
)

echo.
echo Listo: %CD%\%JAR_SALIDA%
echo Ejecutar desde la raiz del proyecto:  java -jar etapa4_java\%JAR_SALIDA%

if /i "%~1"=="test" (
    echo.
    echo Ejecutando pruebas unitarias...
    "%JAVA%" -cp "%JAR_SALIDA%" com.cemestre.test.PruebasUnitariasEtapa4
    if errorlevel 1 exit /b 1
)

endlocal
exit /b 0
