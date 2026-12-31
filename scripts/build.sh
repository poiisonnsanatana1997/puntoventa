#!/bin/bash
# ============================================
#  PuntoVenta - Build para Linux (servidor)
#  Java 8 target (class version 52)
#
#  Funciona en las dos carpetas:
#    - en el repo:     <raiz>/scripts/build.sh  -> el proyecto es <raiz>
#    - en el servidor: <raiz>/scripts/build.sh  -> el proyecto es <raiz>/PuntoVenta
# ============================================
set -e

RAIZ="$(cd "$(dirname "$0")/.." && pwd)"
if [ -d "$RAIZ/PuntoVenta/src" ]; then
    cd "$RAIZ/PuntoVenta"
else
    cd "$RAIZ"
fi

PROJECT_DIR="$(pwd)"
LIBS="lib/mysql-connector-java-5.1.47-bin.jar:lib/jcalendar-1.4.jar"

echo "=== PuntoVenta Build (Java 8 target) ==="
echo "JDK: $(javac -version 2>&1)"
echo "Proyecto: $PROJECT_DIR"

echo ""
echo "--- Limpiando compilaciones anteriores ---"
# Se borra build/classes para que el JAR no arrastre clases de archivos que
# ya no existen (por ejemplo, cuando una clase se renombra). javac solo
# sobrescribe: sin esta limpieza, la clase vieja se queda en el JAR.
rm -rf build/classes
mkdir -p build/classes

echo ""
echo "--- Compilando ---"
find src -name "*.java" -print0 | xargs -0 javac \
    -target 8 -source 8 \
    -encoding UTF-8 \
    -cp "$LIBS" \
    -sourcepath src \
    -d build/classes

echo ""
echo "--- Verificando version de clases ---"
MAJOR_VER=$(javap -v build/classes/Ventas/ticket.class 2>/dev/null | grep "major version" | awk '{print $3}')
if [ "$MAJOR_VER" = "52" ]; then
    echo "✅ Class version: $MAJOR_VER (Java 8) OK"
else
    echo "❌ Class version: $MAJOR_VER (esperado 52)"
    exit 1
fi

echo ""
echo "--- Preparando JAR portable ---"
rm -rf build/portable
mkdir -p build/portable
cp -r build/classes/* build/portable/
unzip -qo lib/mysql-connector-java-5.1.47-bin.jar -d build/portable/
unzip -qo lib/jcalendar-1.4.jar -d build/portable/
cp -r src/imagenes build/portable/
# db.properties y ticket.properties NUNCA dentro del JAR (ver CLAUDE.md).
# Se dejan junto al JAR en dist/, que es el directorio de ejecucion.

jar cfm dist/PuntoVenta.jar manifest.mf -C build/portable .

echo ""
echo "--- Verificando que NO haya db.properties en el JAR ---"
if jar tf dist/PuntoVenta.jar | grep -q "^db.properties$"; then
    echo "❌ db.properties quedo dentro del JAR. Revisar build.sh."
    exit 1
else
    echo "✅ db.properties NO esta dentro del JAR (correcto)"
fi

# Los archivos de configuracion y recursos viven junto al JAR
mkdir -p dist/imagenes
cp -r src/imagenes/. dist/imagenes/ 2>/dev/null || true
if [ -f dev/db.properties ]; then
    cp dev/db.properties dist/db.properties
fi
if [ -f dev/ticket.properties ]; then
    cp dev/ticket.properties dist/ticket.properties
fi

echo ""
echo "=== ✅ Build Complete ==="
echo "JAR: dist/PuntoVenta.jar ($(du -h dist/PuntoVenta.jar | cut -f1))"
echo ""
echo "Para ejecutar:"
echo "  ./scripts/run-app.sh"
