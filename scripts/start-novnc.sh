#!/bin/bash
# ============================================
#  PuntoVenta - Gateway web para iPad (noVNC)
#
#  USO: ./scripts/start-novnc.sh
#
#  Levanta websockify para publicar la sesion VNC por el navegador.
#  nginx es el que termina el HTTPS y el usuario/clave del sitio.
#
#  Variables de entorno (opcionales):
#    VNC_PORT   puerto de x11vnc      (por defecto 5900)
#    WS_PORT    puerto de websockify  (por defecto 6080)
#    NOVNC_DIR  carpeta de noVNC      (por defecto /usr/share/novnc)
#    NOVNC_URL  URL publica que se muestra al final
#
#  Requisitos: websockify (paquete noVNC) y nginx.
# ============================================
set -e

VNC_PORT="${VNC_PORT:-5900}"
WS_PORT="${WS_PORT:-6080}"
NOVNC_DIR="${NOVNC_DIR:-/usr/share/novnc}"
NOVNC_URL="${NOVNC_URL:-https://deepsoft.mx/vnc/}"

echo "=== Deteniendo instancia previa ==="
sudo pkill -f "websockify.*$WS_PORT" 2>/dev/null || true
sleep 1

echo "=== Iniciando websockify ($WS_PORT -> $VNC_PORT) ==="
sudo nohup websockify --web "$NOVNC_DIR" "$WS_PORT" "localhost:$VNC_PORT" > /tmp/websockify.log 2>&1 &
sleep 3

echo ""
echo "============================================"
echo "  noVNC:  localhost:$WS_PORT"
echo "  URL:    $NOVNC_URL"
echo "  Usuario/clave: los configurados en nginx (no se muestran)"
echo "============================================"
