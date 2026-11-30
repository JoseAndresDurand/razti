# Jugar en tu equipo, con Docker y desarrollo

Para jugar por Internet desde un GitHub Codespace, mira el [README](../README.md). Esta página cubre los caminos en tu propio equipo (brief C29). La CI de clon limpio (`.github/workflows/ci.yml`, jobs `clean-clone` y `docker`) sigue estos mismos pasos.

## Camino 1: solo Docker

```bash
docker build -t razti .
docker run --rm -p 127.0.0.1:3000:3000 razti
```

Abre <http://127.0.0.1:3000>. El contenedor corre como usuario sin privilegios y solo se publica en tu equipo (`127.0.0.1`).

## Camino 2: toolchain

Requisitos: JDK 21, [Clojure CLI](https://clojure.org/guides/install_clojure) 1.12, Node 22 y pnpm (`corepack enable`).

```bash
pnpm install --frozen-lockfile --ignore-scripts
pnpm exec shadow-cljs release app
clojure -M:run
```

Abre <http://127.0.0.1:3000>.

Para probar con varios jugadores en el mismo equipo, cada uno necesita su propia sesión: usa ventanas normales y de incógnito, `127.0.0.1` y `localhost`, o navegadores distintos. Las pestañas de una misma ventana comparten la sesión.

## Jugar por Internet desde tu equipo

Con el toolchain instalado, el mismo atajo de Codespaces funciona en tu equipo (Linux o macOS con `bash` y `curl`):

```bash
bash dev/play.sh
```

Abre un Cloudflare Quick Tunnel, arranca el servidor con la URL permitida y muestra la URL para compartir. Tu equipo debe seguir encendido mientras juegan; Ctrl+C detiene el juego y el túnel.

## En tu red local

Por defecto el servidor solo escucha en `127.0.0.1`. Para que otros equipos de tu red se unan, arranca con la IP de tu equipo y permite ese origen:

```bash
RAZTI_HOST=192.168.1.20 RAZTI_ALLOWED_ORIGINS=http://192.168.1.20:3000 clojure -M:run
```

Los demás abren `http://192.168.1.20:3000`. Hazlo solo en redes de confianza y detén el servidor al terminar.

## Desarrollo

```bash
clojure -M:dev                        # servidor en http://127.0.0.1:3000
pnpm exec shadow-cljs watch app       # cliente con recarga en caliente
```

Con `clojure -M:dev`, la tecla **G** muestra la grilla lógica sobre el mapa.

Verificaciones (las mismas de la CI):

```bash
clojure -M:test                       # pruebas en la JVM (motor, servidor y 4 bots)
pnpm exec shadow-cljs compile test && node target/test/node-tests.js   # pruebas en Node
clj-kondo --lint src test
clojure -M:cljfmt check
pnpm exec shadow-cljs release app
clojure -T:build uber
clojure -M:smoke http://127.0.0.1:3000   # humo contra un servidor en marcha
```
