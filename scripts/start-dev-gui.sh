#!/bin/bash
# ============================================
#  PuntoVenta - Stack grafica completa (servidor Linux)
#
#  USO: VNC_PASS=<clave> ./scripts/start-dev-gui.sh
#       (o deja la clave en el archivo .vnc-pass, que NO se versiona)
#
#  Levanta:  Xvfb :99 -> x11vnc :5900 -> websockify :6080 -> nginx /vnc/
#
#  Variables de entorno (todas opcionales salvo la clave):
#    VNC_PASS     clave del VNC (obligatoria, no se guarda en el repo)
#    DISPLAY_NUM  display virtual      (por defecto :99)
#    VNC_PORT     puerto de x11vnc      (por defecto 5900)
#    WS_PORT      puerto de websockify  (por defecto 6080)
#    NOVNC_DIR    carpeta de noVNC      (por defecto /usr/share/novnc)
#    NOVNC_URL    URL publica que se muestra al final
#
#  Requisitos: xvfb, fluxbox, x11vnc, websockify (paquete noVNC) y nginx.
# ============================================
set -e

RAIZ="$(cd "$(dirname "$0")/.." && pwd)"
if [ -d "$RAIZ/PuntoVenta/src" ]; then
    cd "$RAIZ/PuntoVenta"
else
    cd "$RAIZ"
fi

DISPLAY_NUM="${DISPLAY_NUM:-:99}"
VNC_PORT="${VNC_PORT:-5900}"
WS_PORT="${WS_PORT:-6080}"
NOVNC_DIR="${NOVNC_DIR:-/usr/share/novnc}"
NOVNC_URL="${NOVNC_URL:-https://deepsoft.mx/vnc/}"
VNC_PASS="${VNC_PASS:-}"

LOGDIR="$RAIZ/logs"
mkdir -p "$LOGDIR"

# La clave se toma del entorno o del archivo local .vnc-pass (no versionado)
if [ -z "$VNC_PASS" ] && [ -f "$RAIZ/.vnc-pass" ]; then
    VNC_PASS="$(cat "$RAIZ/.vnc-pass")"
fi
if [ -z "$VNC_PASS" ]; then
    echo "❌ Falta la clave del VNC."
    echo "   Usa:  VNC_PASS=<clave> $0"
    echo "   o deja la clave en $RAIZ/.vnc-pass (no se versiona)."
    exit 1
fi

echo "=== Deteniendo procesos previos ==="
for pat in "Xvfb $DISPLAY_NUM" "x11vnc" "websockify" "fluxbox"; do
    for pid in $(pgrep -f "$pat" 2>/dev/null); do
        [ "$pid" = "$$" ] && continue
        cmd=$(tr '\0' ' ' < /proc/$pid/cmdline 2>/dev/null)
        case "$cmd" in
            *bash*|*sh\ -c*|*systemctl*|*start-dev-gui*) continue ;;
        esac
        sudo kill "$pid" 2>/dev/null || true
    done
done
sleep 2

echo "=== Xvfb ($DISPLAY_NUM, 1600x1000x24) ==="
sudo nohup Xvfb $DISPLAY_NUM -screen 0 1600x1000x24 -ac +extension GLX +render -noreset \
    > "$LOGDIR/xvfb.log" 2>&1 &
sleep 3

echo "=== Fluxbox ==="
sudo DISPLAY=$DISPLAY_NUM nohup fluxbox > "$LOGDIR/fluxbox.log" 2>&1 &
sleep 2

echo "=== x11vnc (:$VNC_PORT, con clave) ==="
sudo x11vnc -storepasswd "$VNC_PASS" "$LOGDIR/vnc.pass" > /dev/null 2>&1
sudo nohup x11vnc -display $DISPLAY_NUM -rfbport $VNC_PORT -rfbauth "$LOGDIR/vnc.pass" \
    -forever -shared -localhost -quiet > "$LOGDIR/x11vnc.log" 2>&1 &
sleep 3

echo "=== websockify (:$WS_PORT -> :$VNC_PORT) ==="
sudo nohup websockify --web "$NOVNC_DIR" "127.0.0.1:$WS_PORT" "localhost:$VNC_PORT" \
    > "$LOGDIR/websockify.log" 2>&1 &
sleep 3

echo ""
echo "=== Estado ==="
ss -tln 2>/dev/null | grep -E ":$VNC_PORT|:$WS_PORT" || echo "  (sin listeners)"
echo ""
echo "============================================"
echo "  URL iPad:  $NOVNC_URL"
echo "  Clave VNC: la que definiste (no se muestra)"
echo "  Usuario HTTP: el configurado en nginx (no se muestra)"
echo "============================================"
