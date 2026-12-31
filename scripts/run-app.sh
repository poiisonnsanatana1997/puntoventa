#!/bin/bash
# ============================================
#  PuntoVenta - Ejecutar la app en el display virtual
#
#  USO: ./scripts/run-app.sh
#
#  La app lee db.properties / ticket.properties / imagenes/ desde
#  System.getProperty("user.dir"), por eso corre desde dist/.
#
#  Si no hay Xvfb en el display, este script llama a start-dev-gui.sh.
#
#  Requisitos: Java 8+ y un display grafico (Xvfb).
# ============================================
set -e

RAIZ="$(cd "$(dirname "$0")/.." && pwd)"
if [ -d "$RAIZ/PuntoVenta/src" ]; then
    cd "$RAIZ/PuntoVenta"
else
    cd "$RAIZ"
fi
PROJECT_DIR="$(pwd)"

export DISPLAY="${DISPLAY:-:99}"

# Verificar que Xvfb este corriendo
if ! pgrep -f "Xvfb $DISPLAY" > /dev/null; then
    echo "⚠️  Xvfb no esta corriendo en $DISPLAY. Iniciando entorno GUI..."
    "$RAIZ/scripts/start-dev-gui.sh"
fi

# Verificar que exista la configuracion
if [ ! -f "$PROJECT_DIR/dist/db.properties" ]; then
    echo "❌ Falta db.properties en $PROJECT_DIR/dist"
    echo "   Copia dev/db.properties (o dist/db.properties) ahi."
    exit 1
fi

cd "$PROJECT_DIR/dist"
echo "=== Iniciando PuntoVenta en $DISPLAY (cwd=$(pwd)) ==="
java -jar PuntoVenta.jar
