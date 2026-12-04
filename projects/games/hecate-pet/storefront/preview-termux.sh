#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT"

if ! command -v python >/dev/null 2>&1; then
  echo "Instala Python en Termux con: pkg install python"
  exit 1
fi

PORT="${HECATE_PREVIEW_PORT:-8081}"
echo "HÉCATE PET disponible en este dispositivo:"
echo "http://127.0.0.1:${PORT}/"
echo "Para detener la vista previa, pulsa CTRL+C."
exec python -m http.server "$PORT" --bind 127.0.0.1
