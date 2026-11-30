#!/usr/bin/env bash
# ==========================================================================
#  CEmestre - Etapa 4 (Java): compila y empaqueta dist/CEmestre.jar
#
#  Uso (desde cualquier carpeta):
#      ./etapa4_java/build.sh          compila y genera el jar
#      ./etapa4_java/build.sh test     ademas corre las pruebas unitarias
#
#  Requiere JDK 17 o superior (javac y jar). Usa JAVA_HOME si esta definido;
#  si no, usa los que esten en el PATH.
# ==========================================================================
set -euo pipefail
cd "$(dirname "$0")"

LIB_JSON="lib/json-20260814.jar"
CLASES="build/classes"
JAR_SALIDA="dist/CEmestre.jar"

if [ -n "${JAVA_HOME:-}" ]; then
    JAVAC="$JAVA_HOME/bin/javac"; JAR="$JAVA_HOME/bin/jar"; JAVA="$JAVA_HOME/bin/java"
else
    JAVAC="javac"; JAR="jar"; JAVA="java"
fi

if ! "$JAVAC" -version >/dev/null 2>&1; then
    echo "[ERROR] No se encontro javac. Instala un JDK 17+ y define JAVA_HOME o agregalo al PATH." >&2
    exit 1
fi

echo "[1/4] Limpiando compilacion anterior..."
rm -rf build
mkdir -p "$CLASES" dist

echo "[2/4] Compilando fuentes..."
find src -name '*.java' > build/fuentes.txt
"$JAVAC" -encoding UTF-8 --release 17 -cp "$LIB_JSON" -d "$CLASES" @build/fuentes.txt

echo "[3/4] Incluyendo la libreria org.json dentro del jar..."
(cd "$CLASES" && "$JAR" xf "../../$LIB_JSON")
# Se quitan el manifest y la parte multi-release de org.json para usar el nuestro
rm -f "$CLASES/META-INF/MANIFEST.MF"
rm -rf "$CLASES/META-INF/versions"

echo "[4/4] Empaquetando $JAR_SALIDA..."
rm -f "$JAR_SALIDA"
"$JAR" --create --file "$JAR_SALIDA" --manifest MANIFEST.MF -C "$CLASES" .

echo
echo "Listo: $(pwd)/$JAR_SALIDA"
echo "Ejecutar desde la raiz del proyecto:  java -jar etapa4_java/$JAR_SALIDA"

if [ "${1:-}" = "test" ]; then
    echo
    echo "Ejecutando pruebas unitarias..."
    "$JAVA" -cp "$JAR_SALIDA" com.cemestre.test.PruebasUnitariasEtapa4
fi
