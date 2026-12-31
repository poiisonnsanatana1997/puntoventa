#!/bin/bash
# ============================================
#  PuntoVenta - Reiniciar la app en el display virtual
#
#  USO: ./scripts/restart-app.sh
#
#  Detiene el proceso java de PuntoVenta y lo vuelve a levantar desde dist/.
#  El log queda en <raiz>/logs/app.log.
#
#  Requisitos: Java 8+ y el display virtual yalevantado
#  (scripts/start-dev-gui.sh).
# ============================================
set -e

RAIZ="$(cd "$(dirname "$0")/.." && pwd)"
if [ -d "$RAIZ/PuntoVenta/src" ]; then
    cd "$RAIZ/PuntoVenta"
else
    cd "$RAIZ"
fi
PROJECT_DIR="$(pwd)"

LOGDIR="$RAIZ/logs"
APPDIR="$PROJECT_DIR/dist"
mkdir -p "$LOGDIR"

# Detener instancia previa (solo procesos java, nunca el shell invocador)
for pid in $(pgrep -x java 2>/dev/null); do
    cmd=$(tr '\0' ' ' < /proc/$pid/cmdline 2>/dev/null)
    case "$cmd" in
        *PuntoVenta*) sudo kill "$pid" 2>/dev/null || true ;;
    esac
done
sleep 2

export DISPLAY="${DISPLAY:-:99}"

cd "$APPDIR"
nohup java -jar PuntoVenta.jar > "$LOGDIR/app.log" 2>&1 &
sleep 8

echo "=== Estado ==="
for pid in $(pgrep -x java 2>/dev/null); do
    cmd=$(tr '\0' ' ' < /proc/$pid/cmdline 2>/dev/null)
    case "$cmd" in
        *PuntoVenta*) echo "PID $pid | cwd=$(readlink /proc/$pid/cwd) | $cmd" ;;
    esac
done
echo ""
echo "=== Ventanas ==="
DISPLAY="${DISPLAY:-:99}" xdotool search --name "." getwindowname %@ 2>/dev/null | head -6
echo ""
echo "=== Log ==="
head -10 "$LOGDIR/app.log"
