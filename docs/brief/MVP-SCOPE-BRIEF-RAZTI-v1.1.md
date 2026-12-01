# MVP Scope Brief — RAZTI · Multiplayer 2D Tactical Arena

- **Versión:** 1.1
- **Fecha:** 2026-11-15 · **Actualizado:** 2026-11-17 (C29 y C30)
- **Versión anterior:** 1.0, `01-SCOPE_ MVP RAZTI — Multiplayer 2D Tactical Arena.pdf`
- **Autor:** José Andrés Durand (jandres@unsa.edu.pe) · redactado con Claude Code
- **Tipo de proyecto (IteraStack):** producto académico · **Perfil:** `clojure-game` (nuevo, ver §10)
- **Estado:** APROBADO por el líder el 2026-11-17. Fuente de `docs/01-SCOPE.md` (`/itera-scope`). Inicio del M1: 2026-11-17.

> **Naturaleza del documento.** Este brief es el contrato anti-*scope creep* del MVP: dice **qué** se construye y con qué límites. **No lleva sprints:** el plan operativo (sprints, estados, cambios fechados) vive en `docs/01-SCOPE.md`, que cita esta versión. Directiva de gobernanza (GH-600): ningún archivo de código se genera fuera del stack, las reglas y los NO-GOS declarados aquí.

## 0. Cambios respecto a la v1.0

| # | Cambio | Motivo |
|---|---|---|
| C1 | **Un solo origen.** El servidor del juego sirve el cliente estático y el WebSocket, en cualquier entorno (local, Docker, Codespaces); se elimina Vercel. | El handshake de Sente usa un token CSRF de sesión con cookie, que entre dominios distintos choca con SameSite y CORS. Además: 1 deploy en vez de 2, sin CORS y con una superficie menos. |
| C2 | Proxy inverso **Caddy** (antes Nginx / Traefik), **post-MVP** junto con Hetzner (C30). | TLS automático y `wss://` con la configuración mínima. |
| C3 | La dirección de escucha va por variable de entorno (`RAZTI_HOST`), con `127.0.0.1` por defecto. Dentro del contenedor de Docker vale `0.0.0.0` y el host publica solo `127.0.0.1:3000`. | Resuelve la contradicción entre "prohibido `0.0.0.0`" y Docker. |
| C4 | Tick rate fijo de **20 Hz**. | Es el único valor que cuadra con `ticks-left 50` para una bomba de 2500 ms. |
| C5 | Las bombas y los blasts se miden **solo en ticks** dentro del estado. core.async (o `ScheduledExecutorService`) se limita a generar el reloj del tick. | Determinismo y testabilidad: no hay temporizadores fuera del estado. |
| C6 | Las **reglas del lobby son funciones puras** en `cljc` (`lobby.cljc`). `lobby.clj` del servidor solo aplica `swap!`. | El escenario BDD 3 era del servidor pero se exigía en el Hito 1 (contradicción de la v1.0). |
| C7 | Ruta única del código compartido: `src/cljc/razti/shared/`. | La v1.0 daba dos rutas distintas (§2A y §3). |
| C8 | Las entradas se **encolan** en la sala y `tick-game` las consume en orden. | Un solo escritor por tick y estado reproducible. |
| C9 | Malli valida en la **frontera** (eventos entrantes del servidor). Las invariantes del estado se validan solo en tests y en desarrollo. | Validar el estado completo 20 veces por segundo no aporta en producción. |
| C10 | IDs deterministas con un contador en el estado (`:room/next-id`). | Sin aleatoriedad dentro de funciones puras. |
| C11 | Los snapshots no incluyen la grilla. La grilla se envía solo cuando cambia (`:room/grid-version`). | Menos tráfico por tick. |
| C12 | La predicción del cliente cubre **solo el movimiento propio**, con número de secuencia de input. Los demás jugadores se interpolan. | Es lo mínimo suficiente en un juego de grilla. |
| C13 | Las pruebas `.cljc` corren en **JVM y en Node**, y se añade un test de **replay** con `test.check`. | Demuestra el isomorfismo y la pureza, que es el objetivo académico. |
| C14 | Se completan las reglas de juego que faltaban (§5.1), elegidas con los valores clásicos del género. | Sin ellas el motor no es determinista. |
| C15 | Sprites en **PNG** con transparencia (antes JPEG). | Un JPEG no tiene canal alfa. |
| C16 | Hitos rebalanceados: la vertical jugable en local se adelanta al Hito 2, y el Hito 3 tiene una **condición WAN** verificable. | La v1.0 dejaba todo el riesgo de jugabilidad al final y no verificaba el objetivo WAN. |
| C17 | Controles mínimos de seguridad del servidor público (§7). | La superficie real de un servidor de juego expuesto. |
| C18 | JVM con `-XX:+UseZGC -XX:+ZGenerational` y heap fijo pequeño. | ZGC generacional en JDK 21. |
| C19 | Canvas de **800×800** y grilla de **20×20 celdas de 40 px** (antes 768×768 y 16×16 de 48 px). | El mapa limpio mide 2048×2048 y el script de assets lo reduce a 800×800 (C26). Sus caminos miden 50–90 px en el original, y con celdas de 128 px (16×16) muchas quedarían mitad edificio y mitad camino. |
| C20 | Las apariciones son **datos** (`SPAWNS` en `grid.cljc`), elegidas en zonas abiertas cerca de cada esquina del campus. | Las esquinas fijas `[1 1]`, `[14 1]`… caen sobre avenidas o edificios en el mapa real. |
| C21 | El fondo es una **versión limpia** de `img/map.jpeg`, con el mismo diseño y sin los personajes, bombas ni explosiones dibujados. | En partida se confundirían con elementos reales del juego. |
| C22 | Personaje: **hoja de sprites PNG** inspirada en `img/personaje.jpeg`, con 3 direcciones × 3 cuadros. El lado izquierdo se obtiene volteando el derecho, y los 4 colores de jugador salen de un cambio de paleta en código. | La imagen de referencia no tiene transparencia, ni cuadros de caminar, ni variantes de color. |
| C23 | Bombas, explosiones y soft-blocks **dibujados con código** en el M2; los sprites son opcionales en el M3. | No hay assets para ellos, y dibujarlos con código no bloquea la vertical jugable. |
| C24 | **CI en GitHub Actions** desde el M1: gates de prueba, lint y formato en cada PR. | Lo exige el workflow IteraStack (§11.3) y lo anticipa `arquitectura-1.pdf`. |
| C25 | `arquitectura-1.pdf` se adopta como **arquitectura objetivo post-MVP** (§12). Los NO-GOs del MVP se mantienen. | Confirmado por el líder el 2026-11-15. |
| C26 | Assets aceptados el 2026-11-15: `img/map-2.jpeg` (mapa limpio, 2048×2048) e `img/personaje-1.jpeg` (hoja de 3×3 sobre fondo gris). Los procesa un **script de assets en Clojure** (`dev/assets.clj`, con `javax.imageio` y sin dependencias), que genera los archivos de `resources/public/assets/`. | Es reproducible y versionado, y no requiere instalar herramientas de imagen. |
| C27 | **Área jugable de 16×15 celdas** (columnas 2–17, filas 3–17). Las filas 0–2 y 18–19 y las columnas 0–1 y 18–19 son avenidas y muro (`:hard-block`). | Es lo que muestra la grilla dibujada sobre el mapa. Un tamaño parecido al del género (13×11). |
| C28 | **Overlay de depuración** en desarrollo: una tecla dibuja la grilla lógica sobre el mapa (celdas bloqueadas en rojo translúcido). `INITIAL-GRID` y `SPAWNS` viven solos en `src/cljc/razti/shared/campus.cljc`, que solo contiene datos y sirve igual al cliente y al servidor. | Los caminos del campus miden 10–25 px a escala 800, menos que una celda, y muchos caen justo sobre las líneas de la grilla. El trazado se ajusta mirando el juego, no a ciegas. |
| C29 | **Clonar y jugar en local.** El repo es **público**. Su `README.md` tiene un inicio rápido con dos caminos: **solo Docker** (`docker build` + `docker run -p 127.0.0.1:3000:3000`) y **toolchain** (JDK 21, Clojure CLI, Node 22, pnpm), más cómo jugar en una red local con `RAZTI_HOST`. Un job de la CI sigue el README en una máquina limpia: construye, arranca el servidor y comprueba `/health` y un WebSocket. Aprobado por el líder el 2026-11-17. | Cualquier persona debe poder probar el MVP desde el enlace del repo. Si el README deja de funcionar, la CI falla. |
| C30 | **Pruebas WAN sin VPS, con GitHub Codespaces.** El repo incluye `.devcontainer/devcontainer.json` con el toolchain en versiones fijas. Quien hospeda abre el repo en Codespaces, arranca el juego, marca el puerto 3000 como público y comparte la URL `https://…-3000.app.github.dev`; los demás solo abren el enlace. El respaldo es un Cloudflare Quick Tunnel desde una PC. **Al inicio del M2** se despliega ahí un esqueleto (`/health` + WebSocket de eco) para validar la red real antes de construir el juego. **Hetzner, Docker rootless en VPS, Caddy y dominio pasan a post-MVP** (§12). Aprobado por el líder el 2026-11-17. | Sin infraestructura ni costo fijo, el enlace sale del propio repo de GitHub y el riesgo de red se valida pronto. El soporte de WebSocket en los puertos públicos de Codespaces y en Quick Tunnels se confirma con el esqueleto. |

## 1. Pitch y apetito fijo (Shape Up)

- **Proyecto:** RAZTI.
- **Objetivo técnico y académico:** un videojuego multijugador 2D en tiempo real, del género arena de bombas, construido con programación funcional pura, estructuras de datos inmutables y concurrencia síncrona en **Clojure / ClojureScript**. Debe permitir que **4 jugadores** en navegadores y **redes distintas (WAN)** creen o se unan a una sala con un código alfanumérico y compitan con latencia mitigada.
- **Apetito de tiempo:** 2 semanas y 3 hitos.
- **Apetito FinOps / tokens:** tope estricto. No se crean herramientas secundarias (editores de mapas, paneles de administración) ni bases de datos.
- **Repo público y reproducible:** cualquiera clona el repo y juega en local (C29), o se une a una partida desde un enlace compartido (C30).
- **Entorno local (hardening):** EndeavourOS. Todo servidor local (shadow-cljs, http-kit) escucha **solo en `127.0.0.1`**. Sin demonios residentes (`systemctl enable` prohibido en la máquina de desarrollo).

## 2. Stack tecnológico

### A. Lógica isomórfica compartida (`.cljc`)
- Clojure / ClojureScript en `src/cljc/razti/shared/`.
- **metosin/malli:** esquemas de eventos de red, estado de sala y configuración.
- **Responsabilidad:** reglas puras (movimiento, bombas, propagación en cruz, reacción en cadena, victoria), matriz de colisiones y **reglas del lobby** (crear, unirse, capacidad, inicio). Se comparte entre la predicción del cliente y la reconciliación del servidor.

### B. Cliente web
- ClojureScript compilado con **shadow-cljs** (`shadow-cljs.edn`). El `package.json` es mínimo y la instalación se hace con `--ignore-scripts`.
- **Render:** Canvas 2D nativo a 60 FPS con `requestAnimationFrame`.
- **Assets** (los provee el autor; los originales viven en `1-files/img/`, fuera del repo):
  - `resources/public/assets/map-campus.jpeg`: `img/map-2.jpeg`, la versión limpia de `img/map.jpeg` (C21, C26), reducida a 800×800 px. Es pixel art cenital del campus de Ingenierías con sus cuatro avenidas (Independencia, Paucarpata, Universitaria, Vía Rápida Venezuela). **Su diseño no se modifica.**
  - `resources/public/assets/player-sprites.png`: hoja con transparencia, cuadros de 40×40, 3 filas (frente, espalda, lado derecho) × 3 columnas (quieto, paso izquierdo, paso derecho). Inspirada en `img/personaje.jpeg` (estudiante con gorra, casaca varsity y mochila); puede variar. La gorra y la casaca usan un azul base que el código reemplaza por el color de cada jugador.
  - Bombas, explosiones y soft-blocks: dibujados con código en el M2; sprites opcionales en el M3 (C23).
  - `img/map-zoom.jpeg` es solo una referencia para trazar la grilla; no es un asset del juego.
- **Hosting:** servido por el mismo servidor del juego (un solo origen, C1).

### C. Servidor autoritativo
- **Clojure 1.12** sobre **JVM 21 (Eclipse Temurin)** con `-XX:+UseZGC -XX:+ZGenerational -Xms256m -Xmx256m`.
- **Dependencias:** `deps.edn` (Clojure CLI) con versiones `:mvn/version` exactas y sin git deps. El build del uberjar usa `tools.build` (`build.clj`).
- **HTTP / WebSocket:** http-kit + ring + **reitit**.
- **Tiempo real:** **com.taoensso/sente** sobre WebSocket, con el packer **Transit**.
- **Estado y concurrencia:**
  - un `atom` global para el lobby (registro de salas);
  - un `atom` por sala, actualizado solo con `swap!` y funciones puras;
  - un reloj de 20 Hz por sala que en cada tick llama `(swap! room tick-game)` y hace broadcast del snapshot. Las entradas se encolan entre ticks (C8).
- **Ejecución en el MVP** (sin servidor propio):
  - **Local:** `clojure -M:run` (toolchain) o el contenedor de Docker publicado en `127.0.0.1:3000` (C29).
  - **WAN de pruebas:** GitHub Codespaces con el puerto 3000 público, o un Cloudflare Quick Tunnel hacia `127.0.0.1:3000` (C30). En ambos casos el servidor sigue escuchando solo en `127.0.0.1`: el reenvío entra por localhost. Solo están activos durante las sesiones de prueba.
- **Hosting permanente:** post-MVP (§12): Hetzner Cloud VPS, Docker rootless y Caddy con TLS.

## 3. Arquitectura de directorios

```
razti/
├── README.md                 # Inicio rápido: clonar y jugar (C29), jugar desde Codespaces (C30)
├── LICENSE                   # Licencia del código: MIT
├── AGENTS.md                 # Gobernanza GH-600 + bloques "## Proyecto" y "## Gates"
├── .devcontainer/devcontainer.json  # Toolchain fijo para Codespaces y VS Code (C30)
├── CLAUDE.md                 # Comandos de build, test y gates
├── .github/workflows/ci.yml  # CI: gates en cada PR (C24) + clon limpio que sigue el README (C29)
├── deps.edn                  # Dependencias JVM y alias :test, :dev, :cljs, :cljfmt, :build
├── tests.edn                 # Configuración de kaocha
├── build.clj                 # tools.build: uberjar
├── shadow-cljs.edn           # Builds :app (navegador) y :test (node-test)
├── package.json              # Solo shadow-cljs (versión exacta)
├── Dockerfile                # Multistage: uberjar → JRE 21, usuario sin privilegios (camino "solo Docker", C29)
├── dev/assets.clj            # Script de assets (C26)
├── docs/
│   ├── 01-SCOPE.md           # Generado por /itera-scope desde este brief
│   └── adr/                  # Decisiones de arquitectura
├── resources/public/
│   ├── index.html            # Lobby + <canvas id="game-canvas">
│   ├── css/style.css         # Lobby y HUD
│   └── assets/               # Mapa y sprites del autor
├── src/
│   ├── cljc/razti/shared/
│   │   ├── config.cljc       # Tick rate, grilla, timers, cooldowns
│   │   ├── campus.cljc       # Datos: INITIAL-GRID 20×20 y SPAWNS (C28)
│   │   ├── grid.cljc         # Consultas de celda y colisiones
│   │   ├── engine.cljc       # apply-input, place-bomb, tick-game (puras)
│   │   ├── lobby.cljc        # create-room, join-room, start-game, restart (puras)
│   │   └── specs.cljc        # Esquemas Malli
│   ├── clj/razti/server/
│   │   ├── core.clj          # -main; lee RAZTI_HOST, RAZTI_PORT y RAZTI_ALLOWED_ORIGINS; /health
│   │   ├── ws.clj            # Sente, chequeo de Origin, router de eventos
│   │   ├── rooms.clj         # atoms del lobby y de las salas, limpieza de salas vacías
│   │   └── loop.clj          # Reloj de 20 Hz por sala y broadcast
│   └── cljs/razti/client/
│       ├── core.cljs         # Entrada del cliente y vistas (lobby / juego)
│       ├── ws.cljs           # Cliente Sente
│       ├── input.cljs        # WASD / flechas / espacio, con número de secuencia
│       ├── prediction.cljs   # Predicción propia, reconciliación e interpolación
│       └── render.cljs       # Canvas: fondo, soft-blocks, bombas, blasts, jugadores, HUD
└── test/
    ├── cljc/razti/shared/
    │   ├── engine_test.cljc  # Escenarios BDD del motor (JVM + Node)
    │   ├── lobby_test.cljc   # Escenarios BDD del lobby (JVM + Node)
    │   └── replay_test.cljc  # Propiedad: mismas entradas → mismo estado
    ├── clj/razti/server/
    │   └── bots_test.clj     # Integración: 4 clientes bot por WebSocket
    └── e2e/                  # Playwright: 4 contextos de navegador
```

## 4. Mapa: grilla lógica sobre imagen

Se renderiza en dos capas, sin editor de niveles:

1. **Capa visual:** `map-campus.jpeg` ocupa el canvas de 800×800 px, con `imageSmoothingEnabled = false`.
2. **Capa lógica** (`grid.cljc`): una grilla de **20×20 celdas de 40×40 px** (unos 102 px en el original de 2048). `INITIAL-GRID` es un vector inmutable de **filas**:
   - `0` `:empty`: pasillo transitable.
   - `1` `:hard-block`: edificios, pabellones y bordes. Bloquea el paso y detiene las explosiones. No se dibuja encima, porque coincide con la imagen.
   - `2` `:soft-block`: obstáculo destructible. Se dibuja su sprite y pasa a `0` cuando lo alcanza una explosión.

**Convenciones:**
- Las posiciones son `[x y]` (columna, fila). El acceso a la grilla es `(get-in grid [y x])`.
- Las avenidas exteriores y el muro perimetral son `:hard-block`. Dentro del campus, los edificios y los árboles son `:hard-block`; el pasto, los caminos de tierra, las veredas y las canchas son transitables.
- Una celda es transitable si la mayor parte de su área lo es en la imagen.
- **Apariciones:** 4 celdas en `SPAWNS` (C20), en zonas abiertas cerca de cada esquina del campus. Cada una y sus dos celdas adyacentes transitables quedan en `0` (sin soft-blocks).
- Los soft-blocks se colocan solo en celdas transitables, fuera de las zonas de aparición.
- El trazado de `INITIAL-GRID` lo propone Claude a partir de la imagen y lo aprueba el autor. Un test verifica las convenciones anteriores: tamaño de 20×20, apariciones libres y que cada aparición alcance a las demás por celdas transitables o soft-blocks.
- **Las pruebas del motor (§8) construyen sus propias grillas mínimas** y no dependen del mapa real, así que sus coordenadas siguen siendo válidas.

## 5. Alcance (MoSCoW)

| Categoría | Funcionalidad |
|---|---|
| CORE | **Lobby por código:** el usuario escribe un nickname y elige "Crear sala" (se genera un código de 5 caracteres) o "Unirse a sala" con un código. |
| CORE | **Capacidad:** hasta 4 jugadores por sala, en las esquinas. "Iniciar partida" se habilita con 2 o más jugadores y solo para el creador de la sala. |
| CORE | **Movimiento:** 4 direcciones (WASD o flechas), validado contra hard-blocks, soft-blocks y bombas (§5.1). |
| CORE | **Bombas:** se colocan con la barra espaciadora y detonan a los 2500 ms (50 ticks). La propagación es en cruz con radio 2 (`config.cljc`). |
| CORE | **Victoria:** gana el último jugador vivo; si los últimos mueren en el mismo tick hay empate. Un botón reinicia la partida en la misma sala. |
| NO-GO | Editor visual de mapas o herramientas de diseño de grillas. |
| NO-GO | Supabase, PostgreSQL, JWT o persistencia en disco. Todo vive en RAM. |
| NO-GO | Power-ups (velocidad, bombas extra, patear bombas). |
| NO-GO | `agent` de Clojure para el estado de partida. Se exige `atom` + `swap!`. |
| NO-GO | Hosting separado del cliente (Vercel u otro CDN) en este corte (C1). |
| NO-GO | VPS propio, dominio y proxy TLS en este corte: pasan a post-MVP (C30, §12). |

### 5.1 Reglas de juego (completadas en la v1.1, valores clásicos del género)

| # | Regla | Valor |
|---|---|---|
| R1 | Tick rate | 20 Hz |
| R2 | Velocidad | 1 celda cada 4 ticks (200 ms) por jugador (`:move-cooldown-ticks 4`) |
| R3 | Bombas activas por jugador | 1 |
| R4 | Mecha | 50 ticks (2500 ms) |
| R5 | Duración del blast | 10 ticks (500 ms) |
| R6 | Propagación | En cruz hasta el radio. Se detiene en un hard-block sin afectarlo. **Destruye el primer soft-block y se detiene en él.** |
| R7 | Reacción en cadena | Una bomba alcanzada por un blast detona en el **mismo tick** |
| R8 | Blast activo | Elimina a todo jugador que esté o entre en sus celdas mientras dure |
| R9 | Salida de la bomba propia | El jugador que coloca una bomba puede salir de esa celda. Una vez fuera, la bomba lo bloquea como a todos |
| R10 | Orden del tick | 1) aplicar entradas en orden de llegada, 2) descontar mechas, 3) detonar (con cadena), 4) aplicar daño de blasts, 5) descontar blasts, 6) evaluar victoria |
| R11 | Desconexión durante la partida | El jugador cuenta como eliminado en el tick en que se detecta (decidido por el líder el 2026-11-17). Si una versión futura del brief agrega vidas, el jugador sigue en juego hasta agotarlas |

## 6. Glosario y estructura del estado

```clojure
{:room/code         "UNSA1"
 :room/status       :waiting            ;; :waiting | :playing | :finished
 :room/owner        "uid-1"
 :room/tick         0
 :room/next-id      0                   ;; IDs deterministas (C10)
 :room/grid         [[1 1 1 ...] [1 0 2 ...]]   ;; 20 filas × 20 columnas
 :room/grid-version 0                   ;; sube cuando cambia la grilla (C11)
 :room/inputs       []                  ;; cola consumida por tick-game (C8)
 :room/players      {"uid-1" {:player/id       "uid-1"
                              :player/name     "P1"
                              :player/pos      [1 1]      ;; [x y]
                              :player/dir      :down      ;; :up | :down | :left | :right
                              :player/alive?   true
                              :player/cooldown 0          ;; ticks hasta poder moverse
                              :player/last-seq 0}}        ;; último input procesado (C12)
 :room/bombs        [{:bomb/id "b-1" :bomb/owner "uid-1" :bomb/pos [3 4]
                      :bomb/ticks-left 50 :bomb/radius 2
                      :bomb/pass-through #{"uid-1"}}]     ;; R9
 :room/blasts       [{:blast/id "bl-2" :blast/cells [[3 4] [3 5] [4 4]]
                      :blast/ticks-left 10}]
 :room/winner       nil}                ;; uid | :draw | nil
```

**Códigos de sala:** 5 caracteres del alfabeto `ABCDEFGHJKLMNPQRSTUVWXYZ23456789` (sin 0/O ni 1/I). Los genera el servidor; es el único punto con aleatoriedad.

## 7. Seguridad y operación

- **Dirección de escucha:** `RAZTI_HOST`, con `127.0.0.1` por defecto (C3). Con Docker local, el contenedor se publica solo en `127.0.0.1:3000`. En Codespaces y con el túnel, el reenvío entra por localhost, así que tampoco hace falta abrir otras interfaces.
- **WebSocket:** se verifica la cabecera `Origin` contra una lista permitida: `http://127.0.0.1:<puerto>` y `http://localhost:<puerto>`, la URL del codespace (el servidor la deduce de las variables de entorno de Codespaces) y las que agregue `RAZTI_ALLOWED_ORIGINS` (ej. la del túnel). El CSRF de Sente queda activo (un solo origen, C1).
- **Enlace público (C30):** cualquiera con la URL puede entrar. Los límites de esta sección se aplican igual, y el codespace o el túnel se apagan al terminar cada sesión de prueba.
- **Entradas:** todo evento se valida con Malli y se descarta si no cumple. Nickname de 1 a 12 caracteres `[A-Za-z0-9_-]`. Máximo 30 entradas por segundo por cliente; el exceso se descarta.
- **Recursos:** máximo de salas simultáneas en `config.cljc`. Una sala vacía, o que lleva X minutos sin actividad, se elimina.
- **Cadena de suministro:** versiones exactas en `deps.edn` y `package.json`, `npm ci --ignore-scripts` y sin git deps.
- **Contenedor:** usuario sin privilegios y JRE (no JDK) en la imagen final.

## 8. Especificaciones ejecutables (BDD)

Los escenarios 1 a 3 se mantienen de la v1.0. El escenario 2 completa su fixture y el 3 pasa a probarse sobre `lobby.cljc`. Los escenarios 4 a 7 son nuevos y cubren las reglas de §5.1. Todos corren en **JVM y en Node**.

```gherkin
Feature: Reglas puras del motor (razti.shared.engine)

  Scenario: 1. Movimiento válido e inválido
    Given una sala en :playing con "p1" en [1 1] y cooldown 0
    And la celda [1 2] es 0 y la celda [0 1] es 1
    When el motor procesa {:action :move :dir :down} para "p1"
    Then la posición de "p1" es [1 2]
    When el motor procesa {:action :move :dir :left} para "p1" desde [1 1]
    Then la posición de "p1" sigue en [1 1]

  Scenario: 2. Detonación, destrucción de soft-block y eliminación
    Given una bomba en [2 2] con ticks-left 1 y radio 1
    And un soft-block en [2 3], hard-blocks en [1 2] y [2 1]
    And "p2" vivo en [3 2]
    When se ejecuta tick-game
    Then la bomba desaparece de :room/bombs
    And se crea un blast con exactamente las celdas [2 2], [2 3] y [3 2]
    And la celda [2 3] pasa de 2 a 0
    And "p2" tiene :player/alive? false

  Scenario: 4. Reacción en cadena (R7)
    Given una bomba A en [2 2] con ticks-left 1 y radio 2
    And una bomba B en [4 2] con ticks-left 40
    When se ejecuta tick-game
    Then A y B detonan en el mismo tick
    And no queda ninguna bomba en :room/bombs

  Scenario: 5. Salida de la bomba propia (R9) y límite de bombas (R3)
    Given "p1" en [1 1] sin bombas activas
    When "p1" coloca una bomba
    And "p1" intenta colocar otra bomba
    Then hay exactamente una bomba de "p1" en [1 1]
    When "p1" se mueve a [1 2] y luego intenta volver a [1 1]
    Then "p1" sigue en [1 2]

  Scenario: 6. Empate
    Given solo "p1" y "p2" vivos, ambos dentro del radio de una bomba con ticks-left 1
    When se ejecuta tick-game
    Then :room/status es :finished y :room/winner es :draw

Feature: Reglas puras del lobby (razti.shared.lobby)

  Scenario: 3. Sala llena
    Given la sala "AQP26" con 4 jugadores
    When un quinto cliente aplica join-room con {:code "AQP26" :name "P5"}
    Then el resultado es {:error :room-full}
    And :room/players de "AQP26" conserva exactamente 4 jugadores
    # El servidor traduce ese resultado a [:razti/error {:reason :room-full}] para ese cliente

Feature: Determinismo

  Scenario: 7. Replay (propiedad con test.check)
    Given un estado inicial y una secuencia generada de entradas por tick
    When se aplica tick-game dos veces de forma independiente
    Then ambos estados finales son iguales
```

## 9. Hitos y condiciones de parada (compuertas)

No se avanza al siguiente hito sin cumplir la condición del hito actual. Las condiciones son **deterministas**: las verifica un comando o una prueba, no una opinión.

| Hito | Contenido | Condición de parada |
|---|---|---|
| **M1. Motor isomórfico** | `deps.edn`, `shadow-cljs.edn` (build `:test`), `config`, `grid` (con el trazado aprobado de `INITIAL-GRID`), `specs`, `engine`, `lobby`, los tests de §8 y la CI de GitHub Actions | Gates `test`, `test-cljs`, `lint` y `format` (§10) con **0 fallos y 0 errores** en los 7 escenarios y en el test de convenciones del mapa. |
| **M2. Vertical jugable en local** | **Primero, el esqueleto WAN (C30):** `/health` + WebSocket de eco, `.devcontainer` y prueba desde otra red vía Codespaces. Después: servidor (http-kit, Sente, reitit, salas, reloj de 20 Hz), cliente básico (lobby, canvas con el mapa limpio, jugadores con sprites; bombas, explosiones y soft-blocks dibujados con código) `bots_test.clj`, `README.md`, `Dockerfile` y el job de clon limpio de la CI (C29) | El esqueleto responde desde otra red por la URL pública de Codespaces (`/health` y eco por WebSocket). El servidor arranca sin warnings en `127.0.0.1:3000` y `ss -tlnH` lo muestra **solo** en `127.0.0.1`. `bots_test.clj` (4 bots completan una partida) en verde. El job de clon limpio está en verde. Una partida manual con 4 pestañas llega a un ganador. |
| **M3. Netcode y WAN** | Predicción, reconciliación, interpolación, HUD, e2e de Playwright con 4 contextos; sprites de bomba y explosión si hay tiempo | Gate `build` (`shadow-cljs release app`) con **0 warnings**, y gate `uber` en verde. e2e en verde (crear sala, unirse, moverse, destruir bloque, ganador). La imagen de Docker corre como usuario sin privilegios. **Partida WAN:** 4 navegadores en al menos 2 redes distintas, conectados a la URL pública de Codespaces (o del túnel) sobre `wss://`, llegan a un ganador; la evidencia queda en el informe del hito. |

**Duración sugerida** (el plan definitivo lo fija `docs/01-SCOPE.md`): M1 en 3 días, M2 en 5 días, M3 en 6 días.

## 10. Gobernanza IteraStack para este proyecto

- **Tipo:** producto. Los hitos cierran con la **compuerta** de §9; el veredicto Go / Pivot / No-Go lo da el líder.
- **Perfil nuevo `clojure-game`** (lo agrega el plugin 0.17.0, "gates como datos"):
  - **Gates**, declarados en `AGENTS.md` y ejecutados por `gates.sh`: `test` (`clojure -M:test`, kaocha) · `test-cljs-build` (`pnpm exec shadow-cljs compile test`) · `test-cljs` (`node target/test/node-tests.js`) · `lint` (`clj-kondo --lint src test`) · `format` (`clojure -M:cljfmt check`) · `build` (`pnpm exec shadow-cljs release app`) · `uber` (`clojure -T:build uber`) · `e2e` (Playwright, desde el M3).
  - **QA:** sin efectos secundarios en `src/cljc`, sin reflection warnings, Malli en la frontera, cada escenario BDD con su test.
  - **Seguridad:** dependencias exactas, `--ignore-scripts`, Origin y CSRF de Sente, `RAZTI_HOST`, Dockerfile sin root, límite de entradas.
  - **UX (ligero):** legibilidad del HUD, uso completo por teclado, 60 FPS. Sin WCAG AAA para audiencia senior.
- **Etapas omitidas:** E4 (BRAND-BRIEF) y E5 (UI-INSPIRATION / `itera-dna-extract`).
- **Auditoría:** QA y seguridad en cada hito. La auditoría completa, con verificación adversarial, solo en M3 (tope FinOps).
- **Sprints:** uno por hito, de duración variable (3 a 6 días). Es una desviación de la regla "sprint = 1 semana" y se registra como ADR.
- **Identidad:** los commits van con `José Andrés Durand <jandres@unsa.edu.pe>` en la configuración local del repo.

## 11. Pendientes del líder

1. ~~Aprobar esta v1.1~~ (aprobada el 2026-11-17).
2. ~~R11: regla de desconexión durante la partida~~ (decidida el 2026-11-17, §5.1).
3. ~~**Fecha de inicio** del M1~~ (2026-11-17).
4. ~~Versión limpia del mapa y hoja de sprites~~ (entregados el 2026-11-15, C26). Opcional: regenerar la fila 1 del personaje (los cuadros de caminar de frente giran a 3/4) y el cuadro de la fila 3, columna 3 (le falta la mochila).
5. Aprobar el trazado de `INITIAL-GRID` y `SPAWNS` en el M1, con el overlay de la grilla dibujada sobre el mapa (C28).
6. **Licencias** para el repo público: la del código, **MIT** (decidida el 2026-11-17), y la de los assets (PENDIENTE) (el mapa y el personaje generados; pueden llevar otra licencia o "todos los derechos reservados").
7. Crear el repositorio **público** en GitHub (requisito de la CI del M1 y de C29/C30).
8. Confirmar que la cuenta que hospedará las pruebas tiene Codespaces disponible (cuota gratuita mensual de las cuentas personales).
9. ~~Dominio para el VPS~~ (post-MVP, C30).

## 12. Arquitectura objetivo post-MVP (`arquitectura-1.pdf`)

Es la visión de la plataforma después del MVP, confirmada por el líder el 2026-11-15. **No forma parte de este corte:** los NO-GOs de §5 siguen vigentes.

| Componente objetivo | Estado en el MVP | Camino |
|---|---|---|
| Monorepo en GitHub | **Adoptado** | Un solo repo con `src/cljc`, `src/clj` y `src/cljs` |
| GitHub Actions: CI | **Adoptado** (C24) | Gates en cada PR desde el M1 |
| Hetzner Cloud VPS + Docker rootless + dominio | **Post-MVP** (decidido el 2026-11-17, C30) | El mismo `Dockerfile` de C29, detrás de Caddy con TLS. En el MVP, las pruebas WAN van por Codespaces |
| GitHub Actions: deploy (imagen Docker y despliegue por SSH) | Diferido | Junto con Hetzner. Requiere una llave de deploy como secreto del repositorio |
| Vercel Edge CDN para el cliente | **Descartado en el MVP** (C1) | Volver a evaluarlo con un CDN delante del mismo origen o con autenticación por token en lugar de cookie |
| Supabase Auth (JWT) | NO-GO | El JWT viajaría en el handshake de Sente; con un solo origen no hay problemas de cookies entre dominios |
| PostgreSQL: inventario y estadísticas al final de la partida | NO-GO | Escritura asíncrona al terminar la partida, fuera del tick: el motor sigue puro |
| Game loop a 60 ticks/s | 20 ticks/s (C4) | Subir el tick rate solo cambia `config.cljc` (los timers se miden en ticks) |
| Partida aislada (un atom por sala) | **Adoptado** | — |
| Nginx / Traefik | Caddy (C2), post-MVP | Junto con Hetzner |
| clojure.spec / Malli | Solo Malli | — |
