#!/bin/bash
# ============================================
#  PuntoVenta - Captura de pantalla
#
#  USO: ./scripts/screenshot.sh [nombre]
#  Ej:   ./scripts/screenshot.sh arqueo
#        -> guarda <raiz>/arqueo.png
#
#  El display se toma de DISPLAY (por defecto :99).
#  Requisitos: ImageMagick (import) o xwd + convert.
# ============================================
RAIZ="$(cd "$(dirname "$0")/.." && pwd)"

export DISPLAY="${DISPLAY:-:99}"
OUT="$RAIZ/${1:-screenshot}.png"

import -window root "$OUT" 2>/dev/null || xwd -root -silent | convert xwd:- "$OUT"
echo "✅ Captura guardada: $OUT"
