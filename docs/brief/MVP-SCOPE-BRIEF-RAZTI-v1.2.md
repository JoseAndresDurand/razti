# MVP Scope Brief — RAZTI · Multiplayer 2D Tactical Arena

- **Versión:** 1.2
- **Fecha:** 2026-11-30
- **Versión anterior:** 1.1 (aprobada el 2026-11-17), `docs/brief/MVP-SCOPE-BRIEF-RAZTI-v1.1.md`
- **Ubicación:** `docs/brief/` es la copia versionada y la fuente única desde la v1.2 (antes, `1-files/`, fuera del repo)
- **Autor:** José Andrés Durand (jandres@unsa.edu.pe) · redactado con Claude Code
- **Tipo de proyecto (IteraStack):** producto académico · **Perfil:** `clojure-game`
- **Estado:** APROBADO por el líder el 2026-11-30. Fuente de `docs/01-SCOPE.md` (`/itera-scope --replan`).

> **Naturaleza del documento.** Contrato anti-*scope creep* del MVP: dice **qué** se construye y con qué límites. El plan operativo (sprints, fechas, estados) vive en `docs/01-SCOPE.md`. Directiva de gobernanza (GH-600): ningún archivo de código se genera fuera del stack, las reglas y los No-Gos declarados aquí.

> **Estado al redactar:** M1 (motor isomórfico) y M2 (vertical jugable en local) cerrados con veredicto **Go**. El juego ya se juega por Internet con 4 jugadores mediante un enlace (Cloudflare Quick Tunnel). Esta versión reorienta lo que falta hacia la **experiencia de juego**: móvil, fluidez, visión limitada, reliquias, mapa legible, animaciones y sonido.

## 0. Cambios respecto a la v1.1

### 0.1 Decisiones ya tomadas que esta versión incorpora (2026-11-17 a 2026-11-30)

| # | Cambio | Origen |
|---|---|---|
| C31 | Código de sala de ejemplo `"UNSA2"` (el alfabeto excluye 0/O/1/I) | Conflicto #1, 2026-11-17 |
| C32 | Trazado de la grilla: aprobación provisional con una vista previa PNG; ajuste fino con el overlay del juego | Conflicto #2, 2026-11-17 |
| C33 | El script de assets `dev/assets.clj` forma parte del M1; licencias: código **MIT**, assets **CC BY 4.0** | Conflictos #3 y #4, 2026-11-17 |
| C34 | Lobby: si el dueño sale, el dueño pasa al jugador conectado más antiguo; solo el dueño reinicia; nombres repetidos en una sala se rechazan | Conflicto #6, 2026-11-17 |
| C35 | Una bomba por celda | Conflicto #8, 2026-11-17 |
| C36 | R11: el jugador desconectado queda eliminado en el tick en que se detecta | 2026-11-17 |
| C37 | Compuertas sin No-Go automático: si el Go no se cumple en la fecha del hito, Pivot y decide el líder | 2026-11-17 |
| C38 | Servidor: máximo **3 salas** simultáneas; una sala con **5 minutos** sin actividad se elimina | Conflicto #5, 2026-11-18 |
| C39 | Colores de jugador por orden de llegada: azul `#2F6FD6`, rojo `#D64545`, verde `#3FA34D`, amarillo `#E0B92E` | 2026-11-18 |
| C40 | **Camino WAN:** el enlace público sale de un **Cloudflare Quick Tunnel** (desde un Codespace o desde un equipo propio). El reenvío de puertos de Codespaces **no** sirve: reescribe `Origin`/`Host` y envía frames WebSocket sin máscara, que http-kit rechaza | Checkpoint WAN del M2, 2026-11-18 |
| C41 | README centrado en Codespaces (cualquiera lo lanza desde su cuenta y su cuota) y atajo `bash dev/play.sh` (túnel + URL + servidor); caminos local y Docker en `docs/jugar-en-local.md` | 2026-11-30 |
| C42 | Descartados: Tailscale Funnel y Oracle Cloud. Un equipo propio como servidor permanente pasa a post-MVP | 2026-11-30 |

### 0.2 Cambios nuevos de esta versión (2026-11-30)

| # | Cambio | Motivo |
|---|---|---|
| C43 | **Juego en el móvil:** controles táctiles para dos pulgares (cruceta virtual a la izquierda, botón de bomba a la derecha), solo en pantallas táctiles. Sustituye «uso completo por teclado» por «uso completo por teclado **o** pantalla táctil» | Jugar desde cualquier dispositivo con el enlace |
| C44 | **Visión limitada («niebla»):** la cámara sigue al jugador con zoom y muestra solo un radio a su alrededor. El **servidor filtra** lo que envía a cada jugador (otros jugadores, bombas, explosiones y reliquias fuera del radio no se envían), para que la niebla no se pueda saltar desde el navegador | Suspenso, planificación, conocimiento de rutas, reflejos y engaño |
| C45 | **Modo espectador:** un jugador eliminado ve a través de un jugador vivo (cambiable) hasta el final de la partida | Con niebla, un eliminado no vería nada |
| C46 | **Movimiento fluido:** predicción del movimiento propio, reconciliación e interpolación de los demás (ya era C12 en la v1.1; pasa a prioridad) | El desplazamiento actual se ve celda por celda |
| C47 | **Mapa con corredores definidos:** se **permite modificar la imagen del mapa**. `dev/assets.clj` genera `map-campus.jpeg` a partir de la grilla: caminos dibujados exactamente en las celdas transitables y bloqueos visualmente claros. El original (`img/map-2.jpeg`) se conserva fuera del repo | Hoy no se distingue si un corredor sigue, gira o se atraviesa. Reemplaza «su diseño no se modifica» (v1.1 §2B) |
| C48 | **Reliquias** (deja de ser No-Go el «power-up de bombas extra»): 5 por partida, ocultas bajo soft-blocks; al destruirse el bloque aparecen; quien la toma recibe **7 bombas extra que puede colocar sin esperar a que exploten las anteriores, durante 30 s**; tomar otra con el reloj activo **suma** bombas y tiempo | Variedad de partidas y decisiones tácticas |
| C49 | **Semilla por partida:** al iniciar, el servidor elige una semilla aleatoria (segundo y último punto aleatorio del sistema, junto a los códigos de sala); el motor reparte las reliquias de forma **pura y determinista** a partir de ella, con distribución **no uniforme** | Partidas distintas sin romper el determinismo ni el replay (C13) |
| C50 | **Animaciones:** colocación de bomba, mecha, explosión, destrucción de bloques, desplazamiento, muerte, aparición y recogida de reliquias, sacudida de cámara | Juego dinámico |
| C51 | **Sonido generado por código:** música ambiental en bucle y todos los efectos se **sintetizan en el navegador** (Web Audio), inspirados en los audios del autor (`1-files/sounds/`, solo referencia, no entran al repo); volumen y silencio configurables | Ambiente y respuesta inmediata a cada acción, sin archivos ni licencias de terceros |
| C52 | **UX complementaria:** unirse por enlace (`?sala=CODIGO`), HUD, cuenta regresiva 3-2-1, avisos de conexión, resultados al final de la partida, ayuda de controles la primera vez | Propuestas del 2026-11-30 |
| C53 | **Nuevo hito:** el M3 pasa a «Jugable en móvil y fluido» (incluye la partida WAN) y se añade el **M4 · Experiencia**, que cierra el MVP | El alcance nuevo no cabe en un solo sprint de 6 días |

## 1. Pitch y apetito fijo (Shape Up)

- **Proyecto:** RAZTI.
- **Objetivo técnico y académico:** un videojuego multijugador 2D en tiempo real, del género arena de bombas, construido con programación funcional pura, estructuras de datos inmutables y concurrencia síncrona en **Clojure / ClojureScript**. Permite que **4 jugadores** en navegadores de **escritorio o móvil** y **redes distintas (WAN)** creen o se unan a una sala con un código o un enlace y compitan con latencia mitigada, **visión limitada** y **reliquias** que cambian el curso de la partida.
- **Apetito de tiempo:** M1 y M2 entregados (17–18/11). El resto: **4 sprints de 2 días** en 2 hitos: S03 01–02/12, S04 03–04/12 (★ M3), S05 05–06/12, S06 07–08/12 (★ M4).
- **Apetito FinOps / tokens:** tope estricto. Sin herramientas secundarias (editores de mapas, paneles de administración) ni bases de datos.
- **Repo público y reproducible:** cualquiera clona el repo y juega en local, o lo lanza desde su propio Codespace y comparte un enlace (C40, C41).
- **Entorno local (hardening):** todo servidor local (shadow-cljs, http-kit) escucha **solo en `127.0.0.1`**. Sin demonios residentes (`systemctl enable` prohibido en la máquina de desarrollo).

## 2. Stack tecnológico

### A. Lógica isomórfica compartida (`.cljc`)
- Clojure / ClojureScript en `src/cljc/razti/shared/`.
- **metosin/malli:** esquemas de eventos de red, estado de sala y configuración (cerrados y acotados en la frontera).
- **Responsabilidad:** reglas puras (movimiento, bombas, propagación en cruz, reacción en cadena, victoria, **reliquias**, **visibilidad**), matriz de colisiones, reglas del lobby y **generador pseudoaleatorio determinista** a partir de la semilla de la partida.

### B. Cliente web
- ClojureScript compilado con **shadow-cljs**. Sin dependencias npm de runtime.
- **Render:** Canvas 2D a 60 FPS con `requestAnimationFrame`, **cámara que sigue al jugador** con zoom (C44) y animaciones (C50).
- **Entrada:** teclado (WASD / flechas / espacio) y **controles táctiles** (C43).
- **Audio:** Web Audio API: música ambiental y efectos **sintetizados por código**, sin archivos de audio (C51). El audio arranca tras el primer toque o tecla del usuario (requisito de los navegadores).
- **Assets** (originales en `1-files/`, fuera del repo):
  - `resources/public/assets/map-campus.jpeg`: **generado por `dev/assets.clj`** a partir de `img/map-2.jpeg` y de la grilla, con corredores dibujados en las celdas transitables (C47). 800×800.
  - `resources/public/assets/player-sprites.png`: hoja 3×3 de 40×40 con transparencia; el color de cada jugador se cambia por código.
  - Bombas, explosiones, soft-blocks y reliquias: **dibujados con código**.
- **Hosting:** servido por el mismo servidor del juego (un solo origen).

### C. Servidor autoritativo
- **Clojure 1.12** sobre **JVM 21** con `-XX:+UseZGC -XX:+ZGenerational -Xms256m -Xmx256m`.
- **Dependencias:** `deps.edn` con versiones `:mvn/version` exactas, sin git deps. Uberjar con `tools.build`.
- **HTTP / WebSocket:** http-kit + ring + reitit; **Sente** sobre WebSocket con Transit.
- **Estado y concurrencia:** un `atom` para el lobby; un `atom` por sala, actualizado solo con `swap!` y funciones puras; un reloj de 20 Hz por sala que llama `(swap! room tick-game)` y envía a **cada jugador su vista filtrada** (C44).
- **Ejecución:**
  - **Local:** `clojure -M:run` o el contenedor de Docker publicado en `127.0.0.1:3000`.
  - **Por Internet:** Codespaces o equipo propio + Cloudflare Quick Tunnel con `bash dev/play.sh` (C40, C41). El servidor sigue escuchando solo en `127.0.0.1`.
- **Hosting permanente:** post-MVP (§12).

## 3. Arquitectura de directorios (cambios sobre la v1.1)

```
razti/
├── README.md                       # Lanzar desde Codespaces y jugar (C41)
├── docs/jugar-en-local.md          # Local, Docker, red local, desarrollo (C29)
├── dev/
│   ├── assets.clj                  # Mapa con corredores (C47), sprites, vista previa
│   └── play.sh                     # Túnel + servidor en un comando (C41)
├── src/cljc/razti/shared/
│   ├── config.cljc                 # + reliquias, visión, semilla
│   ├── rng.cljc                    # NUEVO: PRNG determinista (semilla → secuencia)
│   ├── relics.cljc                 # NUEVO: reparto, revelado, recogida y efecto de reliquias
│   ├── vision.cljc                 # NUEVO: vista filtrada de un jugador (pura)
│   ├── engine.cljc · lobby.cljc · grid.cljc · campus.cljc · specs.cljc
├── src/clj/razti/server/           # core, ws, rooms, loop (envío por jugador), sessions, log
└── src/cljs/razti/client/
    ├── core.cljs · ws.cljs · input.cljs
    ├── touch.cljs                  # NUEVO: controles táctiles (C43)
    ├── prediction.cljs             # Predicción, reconciliación, interpolación (C46)
    ├── camera.cljs                 # NUEVO: cámara con zoom y niebla (C44, C45)
    ├── render.cljs · fx.cljs       # NUEVO fx: animaciones y partículas (C50)
    └── audio.cljs                  # NUEVO: música ambiental y efectos sintetizados por código (C51)
```

## 4. Mapa: grilla lógica y corredores visibles

1. **Capa lógica** (`campus.cljc`): grilla de **20×20 celdas de 40 px**; `0` vacío, `1` hard-block, `2` soft-block. Área jugable: columnas 2–17, filas 3–17; el resto, avenida y muro (`1`).
2. **Capa visual generada (C47):** `dev/assets.clj` compone `map-campus.jpeg` a partir de la imagen original **y de la grilla**: dibuja un camino de baldosas en cada celda transitable (con bordes que dejan claro hacia dónde continúa) y oscurece o refuerza visualmente las celdas bloqueadas. Regla: **cada corredor visible coincide exactamente con celdas transitables de la grilla**, y una celda transitable nunca queda tapada por un edificio dibujado.
3. **Revisión del trazado:** el líder aprueba la grilla y el mapa generado con la vista previa (`clojure -M:assets preview`) y en el juego con el overlay (tecla G en desarrollo).
4. **Convenciones** (probadas): 20×20; apariciones libres con al menos 2 vecinos vacíos; cada aparición alcanza a las demás; **al menos 5 soft-blocks elegibles para reliquias** (§5.2).
5. Las pruebas del motor construyen sus propias grillas mínimas.

## 5. Alcance (MoSCoW)

| Categoría | Funcionalidad |
|---|---|
| CORE (hecho) | Lobby por código, hasta 4 jugadores, inicio por el dueño con 2 o más, movimiento, bombas, victoria y empate, reinicio (M1–M2) |
| CORE | **Movimiento fluido** con predicción e interpolación (C46) |
| CORE | **Controles táctiles** para dos pulgares en pantallas táctiles (C43) |
| CORE | **Visión limitada con filtrado en el servidor** y **modo espectador** (C44, C45) |
| CORE | **Mapa con corredores generados desde la grilla** (C47) |
| CORE | **Reliquias** con semilla y distribución no uniforme (C48, C49) |
| CORE | **Partida WAN:** 4 navegadores (al menos uno móvil) en al menos 2 redes, por el túnel, hasta un ganador |
| SHOULD | **Animaciones** (C50) y **sonido** (C51) |
| SHOULD | **HUD** (jugadores vivos con color, bombas disponibles, barra de la reliquia, calidad de conexión), **unirse por enlace**, **cuenta regresiva**, **avisos de conexión** (C52) |
| COULD | **Resultados al final** de la partida y **ayuda de controles** la primera vez (C52); sprites dibujados para bomba y explosión |
| NO-GO | Editor visual de mapas o herramientas de diseño de grillas |
| NO-GO | Supabase, PostgreSQL, JWT o persistencia en disco. Todo vive en RAM |
| NO-GO | **Otros power-ups** (velocidad, patear bombas, más radio). Solo la reliquia de bombas de §5.2 |
| NO-GO | `agent` de Clojure para el estado de partida (se exige `atom` + `swap!`) |
| NO-GO | Hosting separado del cliente (Vercel u otro CDN) |
| NO-GO | VPS propio, dominio, proxy TLS, servidor permanente en un equipo propio, Tailscale u Oracle Cloud en este corte (§12) |
| NO-GO | Vidas, cuentas de usuario, ranking o chat |

### 5.1 Reglas de juego (v1.1, vigentes)

| # | Regla | Valor |
|---|---|---|
| R1 | Tick rate | 20 Hz |
| R2 | Velocidad | 1 celda cada 4 ticks (200 ms) |
| R3 | Bombas activas por jugador | 1 (más las bombas extra de reliquia, R16) |
| R4 | Mecha | 50 ticks (2500 ms) |
| R5 | Duración del blast | 10 ticks (500 ms) |
| R6 | Propagación | En cruz hasta el radio (2). Se detiene en un hard-block sin afectarlo. Destruye el primer soft-block y se detiene en él |
| R7 | Reacción en cadena | Una bomba alcanzada por un blast detona en el mismo tick |
| R8 | Blast activo | Elimina a todo jugador que esté o entre en sus celdas mientras dure |
| R9 | Salida de la bomba propia | El jugador puede salir de la celda de su bomba; una vez fuera, la bomba lo bloquea |
| R10 | Orden del tick | 1) entradas en orden de llegada, 2) mechas, 3) detonación (con cadena), 4) daño, 5) duración de blasts, **6) reliquias (recogida y reloj)**, 7) victoria |
| R11 | Desconexión | El jugador queda eliminado en el tick en que se detecta (C36) |

### 5.2 Reglas nuevas: reliquias (C48, C49)

| # | Regla | Valor |
|---|---|---|
| R12 | Reliquias por partida | **5**, ocultas bajo soft-blocks al iniciar |
| R13 | Reparto | Determinista a partir de `:room/seed`; **no uniforme**: cada soft-block tiene un peso según su zona (más peso en zonas disputadas, lejos de las apariciones; menos o ninguno junto a ellas). Los pesos exactos los fija el TDD. Dos partidas con semillas distintas reparten distinto; la misma semilla reparte igual |
| R14 | Revelado | Cuando un blast destruye un soft-block que oculta una reliquia, la reliquia aparece en esa celda |
| R15 | Recogida | Un jugador vivo que está o entra en la celda de una reliquia revelada la toma; la reliquia desaparece. Una reliquia revelada **no** se destruye con explosiones posteriores |
| R16 | Efecto | El jugador recibe **7 bombas extra** durante **600 ticks (30 s)**. Si ya tiene su bomba normal activa, cada bomba que coloque gasta una bomba extra: puede colocar varias seguidas sin esperar a que exploten (p. ej., ir dejándolas por un pasadizo para encerrar a otros) |
| R17 | Acumulación | Si el jugador toma otra reliquia con el efecto activo, se **suman** las bombas extra (+7 a las que le queden) y el tiempo (+600 ticks al que le quede) |
| R18 | Fin del efecto | Al llegar el reloj a 0, las bombas extra que no se usaron se pierden; las ya colocadas siguen su mecha. El cliente avisa con un sonido de reloj en los **últimos 5 s** |

### 5.3 Reglas nuevas: visión (C44, C45)

| # | Regla | Valor |
|---|---|---|
| R19 | Radio de visión | **Aclarado por el líder el 2026-11-30: rectángulo de 11×7** (5 celdas a cada lado en horizontal, 3 en vertical), igual para todos; la cámara lo encaja en la pantalla sin deformar y muestra el sobrante con niebla (terreno sin entidades). Redacción original: **4 celdas** (cuadrado de 9×9 centrado en el jugador), igual para todos los dispositivos. **Es exactamente lo que muestra la pantalla**: la cámara encuadra ese cuadrado y lo escala al tamaño de la pantalla (en el móvil ocupa la pantalla). Valor en `config.cljc`, ajustable tras las pruebas de juego |
| R20 | Filtrado en el servidor | Cada jugador recibe solo los jugadores, bombas, blasts y reliquias reveladas dentro de su radio. La **grilla completa sí se envía**: conocer las rutas es parte de la estrategia |
| R21 | Espectador | Un jugador eliminado recibe la vista de un jugador vivo (puede cambiar de jugador) hasta el final de la partida |
| R22 | Fin de partida | Al terminar, todos ven el mapa completo con el resultado |

## 6. Estructura del estado (cambios sobre la v1.1)

```clojure
{:room/seed     1234567890            ;; C49: elegido por el servidor al iniciar
 :room/rng      <estado del PRNG>     ;; avanza solo dentro de funciones puras
 :room/relics   [{:relic/id "r-7" :relic/pos [9 10] :relic/revealed? false}]
 :room/players  {"uid-1" {...
                          :player/relic-bombs 0    ;; bombas extra disponibles (R16, R17)
                          :player/relic-ticks 0    ;; reloj del efecto (R16–R18)
                          :player/spectating  nil  ;; uid observado al estar eliminado (R21)
                          }}}
```

## 7. Seguridad y operación (cambios sobre la v1.1)

- **Anti-trampa de la niebla (R20):** el servidor nunca envía a un jugador información fuera de su visión. Una prueba verifica que el snapshot de un jugador no contiene entidades fuera de su radio.
- **Semilla:** solo el servidor la genera (`SecureRandom`); el cliente nunca la recibe durante la partida (evita predecir reliquias).
- **Unirse por enlace:** el código de la URL se valida igual que en el formulario (Malli); no se ejecuta ni se inserta como HTML.
- **Audio:** sin dependencias externas; los archivos de audio se sirven desde el mismo origen.
- Se mantienen: `127.0.0.1` por defecto, Origin y CSRF de Sente, cookie `HttpOnly` + `SameSite=Strict`, CSP estricta, Malli en la frontera, límites de entradas, sesiones con caducidad y tope, contenedor sin root.

## 8. Especificaciones ejecutables (BDD, nuevas)

Los escenarios 1 a 7 (motor) y S02-1 a S02-5 (servidor) siguen vigentes.

```gherkin
Feature: Reliquias (razti.shared.relics)

  Scenario: 8. Revelado y recogida
    Given un soft-block en [3 2] que oculta una reliquia y "p1" fuera del alcance del blast
    When un blast destruye [3 2]
    Then aparece una reliquia revelada en [3 2]
    When "p1" se mueve a [3 2]
    Then la reliquia desaparece y "p1" tiene relic-bombs 7 y relic-ticks 600

  Scenario: 9. Bombas seguidas con reliquia
    Given "p1" con 1 bomba activa, relic-bombs 7 y relic-ticks 600
    When "p1" se mueve a otra celda y coloca una bomba, y repite en otra celda
    Then "p1" tiene 3 bombas activas y relic-bombs 5

  Scenario: 10. Acumulación
    Given "p1" con relic-bombs 3 y relic-ticks 200
    When "p1" toma otra reliquia
    Then "p1" tiene relic-bombs 10 y relic-ticks 800

  Scenario: 11. Fin del efecto
    Given "p1" con relic-bombs 4, relic-ticks 1 y 3 bombas activas
    When se ejecuta tick-game
    Then "p1" tiene relic-bombs 0, relic-ticks 0, y las 3 bombas siguen activas
    And "p1" no puede colocar otra bomba hasta que explote alguna

  Scenario: 12. Reparto determinista y no uniforme
    Given el mapa del campus y una semilla S
    When se reparten las reliquias dos veces con S
    Then las 5 posiciones son iguales
    And con 1000 semillas distintas, ninguna reliquia cae junto a una aparición
    And la frecuencia por zona sigue los pesos del TDD (no es uniforme)

Feature: Visión (razti.shared.vision)

  Scenario: 13. Filtrado
    Given "p1" en [3 3], "p2" en [12 12] y radio 4
    When se calcula la vista de "p1"
    Then contiene a "p1" y no contiene a "p2"
    And contiene la grilla completa

  Scenario: 14. Espectador
    Given "p1" eliminado observando a "p2"
    When se calcula la vista de "p1"
    Then es la vista de "p2"

Feature: Experiencia (e2e, Playwright)

  Scenario: 15. Partida en móvil
    Given un contexto de navegador móvil (pantalla táctil) y 3 de escritorio
    When el móvil se une por enlace y se mueve y coloca bombas con los controles táctiles
    Then la partida llega a un ganador
```

## 9. Hitos y condiciones de parada (compuertas)

| Hito | Contenido | Condición de parada |
|---|---|---|
| **M1. Motor isomórfico** | (Entregado, Go el 2026-11-18) | — |
| **M2. Vertical jugable en local** | (Entregado, Go el 2026-11-18) | — |
| **M3. Jugable en móvil y fluido** | **S03:** predicción, reconciliación e interpolación; cámara con zoom y visión filtrada en el servidor; espectador; controles táctiles; unirse por enlace. **S04 ★:** mapa con corredores generados desde la grilla y trazado revisado; reliquias con semilla; HUD; e2e de Playwright (escritorio y móvil) | Escenarios 8–15 en verde (JVM, Node y e2e); gates en verde; prueba de filtrado (R20) en verde. **Partida WAN:** 4 navegadores (al menos 1 móvil) en al menos 2 redes, por el túnel, llegan a un ganador; evidencia en el informe del hito |
| **M4. Experiencia** | **S05:** animaciones, sonido (música y efectos sintetizados), cuenta regresiva, avisos de conexión, resultados, ayuda de controles. **S06 ★:** auditoría completa (QA, seguridad, UX con verificación adversarial), escaneo de Claude Security, backlog P3 de seguridad, cierre del MVP | Gates y e2e en verde; sin P0/P1 abiertos; **60 FPS en escritorio y 30 o más en un móvil de gama media**; partida WAN de cierre con sonido y animaciones |

## 10. Gobernanza IteraStack para este proyecto

- **Tipo:** producto. Los hitos cierran con su **compuerta**; el veredicto Go / Pivot / No-Go lo da el líder (sin No-Go automático, C37).
- **Perfil `clojure-game`:** gates `test`, `test-cljs-build`, `test-cljs`, `lint`, `format`, `build`, `uber` y **`e2e`** (Playwright, desde el S04).
- **UX:** legibilidad del HUD y de los controles táctiles, uso completo por **teclado o pantalla táctil**, 60 FPS en escritorio. Sin WCAG AAA para audiencia senior.
- **Auditoría:** QA y seguridad en cada sprint; la auditoría completa con UX y verificación adversarial en el S06 (cierre del MVP).
- **Sprints:** uno o dos por hito, de duración variable (ADR-0001).

## 11. Pendientes del líder

1. ~~Aprobar esta v1.2~~ (aprobada el 2026-11-30).
2. Resueltos el 2026-11-30: reliquia (R16–R18: 7 bombas extra para colocar sin esperar durante 30 s, acumulables), radio de visión (R19: 4 celdas, igual a lo que muestra la pantalla, ajustable), sprints de 2 días (§1), FPS (§9), audio sintetizado por código sin archivos de terceros (C51).
3. Ajustar el radio de visión tras las primeras partidas de prueba (S03).

## 12. Post-MVP

| Componente | Estado |
|---|---|
| Servidor permanente en un equipo propio (siempre encendido) | Post-MVP (C42) |
| VPS con dominio y TLS (antes: Hetzner + Caddy) | Post-MVP |
| Tailscale Funnel, Oracle Cloud | Descartados por el líder (C42) |
| Vidas, cuentas, ranking, chat | No-Go / post-MVP |
| Supabase Auth, PostgreSQL | No-Go |
| 60 ticks/s | Post-MVP (solo cambia `config.cljc`) |
