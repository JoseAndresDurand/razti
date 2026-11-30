#!/usr/bin/env bash
# RAZTI · jugar por Internet con un solo comando (Codespaces o tu equipo).
#
# Uso:   bash dev/play.sh [--no-build]
#
# 1. Compila el cliente (shadow-cljs release), salvo con --no-build.
# 2. Descarga cloudflared (versión fija) si no está instalado.
# 3. Abre un Cloudflare Quick Tunnel hacia http://127.0.0.1:$RAZTI_PORT.
# 4. Lee la URL pública del túnel y arranca el servidor permitiendo ese origen.
# 5. Muestra la URL para compartir. Ctrl+C detiene el servidor y el túnel.
#
# El servidor sigue escuchando solo en 127.0.0.1: el túnel entra por localhost.

set -euo pipefail

CLOUDFLARED_VERSION="2026.10.7"
PORT="${RAZTI_PORT:-3000}"
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WORK="$ROOT/target/play"
TUNNEL_LOG="$WORK/tunnel.log"
SERVER_LOG="$WORK/server.log"
BUILD=1

for arg in "$@"; do
  case "$arg" in
    --no-build) BUILD=0 ;;
    -h|--help) sed -n '2,12p' "${BASH_SOURCE[0]}"; exit 0 ;;
    *) echo "Opción desconocida: $arg (usa --no-build o --help)" >&2; exit 2 ;;
  esac
done

say()  { printf '\n\033[1m▶ %s\033[0m\n' "$*"; }
fail() { printf '\n\033[1;31m✖ %s\033[0m\n' "$*" >&2; exit 1; }

cd "$ROOT"
mkdir -p "$WORK"

# --- Requisitos -------------------------------------------------------------
for cmd in java clojure node pnpm curl; do
  command -v "$cmd" >/dev/null 2>&1 || fail "Falta '$cmd'. En un Codespace se instala solo al crearlo; en tu equipo, mira docs/jugar-en-local.md."
done

if (exec 3<>"/dev/tcp/127.0.0.1/$PORT") 2>/dev/null; then
  fail "El puerto $PORT ya está en uso. ¿Hay otro servidor de RAZTI corriendo? Deténlo (Ctrl+C) y vuelve a intentarlo."
fi

# --- cloudflared -------------------------------------------------------------
CLOUDFLARED="$(command -v cloudflared || true)"
if [ -z "$CLOUDFLARED" ]; then
  case "$(uname -m)" in
    x86_64|amd64)  ARCH=amd64 ;;
    aarch64|arm64) ARCH=arm64 ;;
    *) fail "Arquitectura no soportada por este script: $(uname -m)" ;;
  esac
  CLOUDFLARED="$HOME/.local/bin/cloudflared"
  if [ ! -x "$CLOUDFLARED" ]; then
    say "Descargando cloudflared $CLOUDFLARED_VERSION ($ARCH)"
    mkdir -p "$(dirname "$CLOUDFLARED")"
    tmp="$(mktemp -d)"
    curl -fsSL -o "$tmp/cloudflared" \
      "https://github.com/cloudflare/cloudflared/releases/download/${CLOUDFLARED_VERSION}/cloudflared-linux-${ARCH}"
    chmod +x "$tmp/cloudflared"
    mv "$tmp/cloudflared" "$CLOUDFLARED"
    rm -rf "$tmp"
  fi
fi

# --- Cliente -----------------------------------------------------------------
if [ "$BUILD" -eq 1 ]; then
  say "Compilando el cliente (shadow-cljs release)"
  pnpm exec shadow-cljs release app
elif [ ! -f resources/public/js/main.js ]; then
  fail "No existe resources/public/js/main.js: ejecuta sin --no-build la primera vez."
fi

# --- Túnel y servidor --------------------------------------------------------
TUNNEL_PID=""
SERVER_PID=""
TAIL_PID=""
CLEANED=0
cleanup() {
  [ "$CLEANED" -eq 1 ] && return
  CLEANED=1
  for pid in "$TAIL_PID" "$SERVER_PID" "$TUNNEL_PID"; do
    [ -n "$pid" ] && kill "$pid" 2>/dev/null || true
  done
  wait 2>/dev/null || true
  printf '\nServidor y túnel detenidos. La URL ya no funciona.\n'
}
trap cleanup EXIT
trap 'exit 130' INT TERM

say "Abriendo el túnel de Cloudflare"
: > "$TUNNEL_LOG"
"$CLOUDFLARED" tunnel --no-autoupdate --url "http://127.0.0.1:$PORT" >"$TUNNEL_LOG" 2>&1 &
TUNNEL_PID=$!

URL=""
for _ in $(seq 1 60); do
  URL="$(grep -o 'https://[a-z0-9-]*\.trycloudflare\.com' "$TUNNEL_LOG" | head -1 || true)"
  [ -n "$URL" ] && break
  kill -0 "$TUNNEL_PID" 2>/dev/null || { cat "$TUNNEL_LOG" >&2; fail "cloudflared terminó sin crear el túnel (arriba, su salida)."; }
  sleep 1
done
[ -n "$URL" ] || { tail -20 "$TUNNEL_LOG" >&2; fail "No apareció la URL del túnel en 60 s (arriba, las últimas líneas de cloudflared)."; }

say "Arrancando el servidor (permitiendo $URL)"
: > "$SERVER_LOG"
RAZTI_PORT="$PORT" RAZTI_ALLOWED_ORIGINS="$URL" clojure -M:run >"$SERVER_LOG" 2>&1 &
SERVER_PID=$!

for _ in $(seq 1 120); do
  curl -fsS "http://127.0.0.1:$PORT/health" >/dev/null 2>&1 && break
  kill -0 "$SERVER_PID" 2>/dev/null || { cat "$SERVER_LOG" >&2; fail "El servidor terminó al arrancar (arriba, su salida)."; }
  sleep 1
done
curl -fsS "http://127.0.0.1:$PORT/health" >/dev/null 2>&1 || { tail -20 "$SERVER_LOG" >&2; fail "El servidor no respondió en 120 s."; }

cat <<EOF

  ┌──────────────────────────────────────────────────────────────────────┐
     RAZTI está en línea. Comparte esta URL con los demás jugadores:

     $URL

     · Puede tardar unos segundos en abrir la primera vez.
     · La barra inferior debe decir «Conexión: WebSocket».
     · Ctrl+C aquí detiene el juego y el túnel.
  └──────────────────────────────────────────────────────────────────────┘

  Registro del servidor (también en target/play/server.log):

EOF

tail -n +1 -f "$SERVER_LOG" &
TAIL_PID=$!
wait "$SERVER_PID"
