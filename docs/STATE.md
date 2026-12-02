# Estado del Proyecto: razti
- **Última actualización:** 2026-12-02
- **Hito activo:** `M3 [GO]: Jugable en móvil y fluido` (01–04/12) · M4 `[EN ESPERA]` hasta `--iniciar S05`
- **Sprint en curso:** ninguno (`S04 ★ [CERRADO]`, rama `sprint/S04-mapa-reliquias`)
- **Fase:** `Fase 3 - M3 con veredicto Go · preparación del S05`
- **Perfil:** clojure-game

## Tareas completadas
- [x] Diagnóstico de entorno y auditoría de puertos/procesos
- [x] `AGENTS.md` (con `## Proyecto` y `## Gates`), `CLAUDE.md`, `docs/STATE.md`, `docs/LEDGER.md` creados
- [x] `deps.edn`, `tests.edn`, `shadow-cljs.edn`, `package.json`, `build.clj` con versiones exactas (más de 7 días, sin rangos ni git deps)
- [x] `.gitignore` y `.env.example` verificados (`.env-prueba` ignorado, `.env.example` no)
- [x] Topología de carpetas (`src/{cljc,clj,cljs}/razti/…`, `test/…`, `resources/public/assets`, `docs/adr`)
- [x] Repositorio git inicializado (`main`, sin commits)
- [x] Dependencias instaladas por el líder (precarga por alias + `pnpm install --ignore-scripts`)
- [x] Gates `lint`, `format`, `test` en verde sin código; `test-cljs-build` compila con 0 warnings
- [x] `.claude/settings.json` del proyecto aplicado por el líder (`apply-settings.sh project`)

### S01 · build (2026-11-18)
- [x] `config`, `grid`, `specs`, `engine`, `lobby` en `src/cljc/razti/shared/` (puros: grep de pureza limpio)
- [x] Escenarios BDD 1–7 + reglas decididas (T1–T7, D6a–c, D8, R6, R8, R11) + test de convenciones del mapa: 24 pruebas, 112 aserciones, en verde en JVM y Node
- [x] `dev/assets.clj` + alias `:assets`: `map-campus.jpeg` (800×800) y `player-sprites.png` (120×120, alfa)
- [x] `INITIAL-GRID` y `SPAWNS` en `campus.cljc`, trazado provisional aprobado por el líder con `target/grid-preview.png` (D2)
- [x] `.github/workflows/ci.yml` con acciones fijadas por SHA (pendiente de su primera ejecución en GitHub)
- [x] Auditoría QA + seguridad (`docs/audits/S01-2026-11-18-{qa,sec}.md`): sin P0/P1; 7 P2 reparados; 8 P3 al backlog
- [x] `itera-ship` (2026-11-18T00:19:21-05:00): gates del M1 en verde (`test`, `test-cljs-build`, `test-cljs`, `lint`, `format`); `build` y `uber` no aplican hasta S02/S03 (TDD §8, decisión del líder); sin P0; sin secretos en el diff
- [x] Commit, push, PR y merge (líder): PR #1 (docs) y PR #2 (código); CI en verde
- [x] Retro (`docs/retro/S01.md`) y propuesta a `knowledge/` aprobada y escrita
- [x] Borrador de la compuerta `docs/milestones/M1-compuerta.md` (veredicto pendiente)
- Archivos creados: `src/cljc/razti/shared/{config,campus,grid,specs,engine,lobby}.cljc`, `test/cljc/razti/shared/{fixtures,engine_test,lobby_test,replay_test,campus_test}.cljc`, `dev/assets.clj`, `resources/public/assets/{map-campus.jpeg,player-sprites.png}`, `.github/workflows/ci.yml`. Modificados: `deps.edn`, `docs/tdd/{M1,00-core}.md`, `docs/STATE.md`, `docs/LEDGER.md`.

## Advertencias del diagnóstico
- `ss -tlnH` solo muestra los puertos 1080 y 3128 en todas las interfaces: son el proxy del sandbox de Claude Code, no del proyecto. Sin cambios tras el scaffold.
- Sin demonios de desarrollo habilitados (systemctl de sistema y de usuario).
- Firmado de commits: `commit.gpgsign=true`, `gpg.format=ssh`, `user.signingkey` configurado (completo).
- Identidad de git del repo pendiente: el líder la configura en su terminal sin `--global`.
- El gate `test` avisa "No tests were found" (esperado hasta el M1). `test-cljs`, `build` y `uber` quedan para el primer sprint.
- Desde el sandbox no se resuelven dependencias de Maven: cada cambio de `deps.edn` requiere que el líder precargue los alias (ver `CLAUDE.md`).

## Bloqueos activos
- [x] MVP Scope Brief v1.1 APROBADO (2026-11-17): fuente `1-files/MVP-SCOPE-BRIEF-RAZTI-v1.1.md`.
- [x] Licencias decididas (2026-11-17): código MIT (`LICENSE`), assets CC BY 4.0 (`resources/public/assets/LICENSE`).
- [x] Conflictos del brief #1–#4 y #6–#8 decididos (2026-11-17, ver `docs/01-SCOPE.md`); #5 pendiente antes del S02.
- [x] Repo público en GitHub: `JoseAndresDurand/razti` (2026-11-17); `main` y `sprint/S01-motor` publicadas.

## Progreso del build S02
- [x] Paso 1: `config.cljc` (salas, colores) y `specs.cljc` (SEC-03/04) + `specs_test`; gates en verde.
- [x] Paso 2, esqueleto WAN: hechos `src/clj/razti/server/{core,ws}.clj` (solo eco), `resources/public/{index.html,css/style.css}`, `src/cljs/razti/client/{core,ws}.cljs` (barra de estado), `test/clj/razti/server/{ws_client,smoke,core_test}.clj`, alias `:run`/`:dev`/`:smoke`. `clojure -M:test`: 36 pruebas, 210 aserciones, 0 fallos (2026-11-18).
- [x] `.devcontainer/{devcontainer.json,post-create.sh}`; gates `test` (36/210), `test-cljs` (31/176), `test-cljs-build`, `lint`, `format`, `build` (release, 0 warnings) en verde (2026-11-18).
- [x] CHECKPOINT 1 (WAN), 2026-11-18: WebSocket desde datos móviles por Cloudflare Quick Tunnel desde el Codespace, eco ≈ 331 ms. La URL de puertos de Codespaces no sirve (origen reescrito, frames sin máscara); decisión del líder: opción A.
- [x] Paso 4 (2026-11-18): `src/clj/razti/server/{rooms,loop,log}.clj`, router completo en `ws.clj`, barrido en `core.clj`; `test/clj/razti/server/{rooms_test,bots_test}.clj`. Gates: `test` 43/465, `test-cljs` 31/176, `lint`, `format`, `build` (0 warnings) en verde; sin reflection warnings.
- [x] CHECKPOINT 2 (2026-11-18): `ss -tlnH` → `[::ffff:127.0.0.1]:3000` (solo loopback).
- [x] Paso 6 (2026-11-18): `src/cljs/razti/client/{core,ws,input,render}.cljs` completos (vistas, acciones, teclado, canvas, colores T20, overlay C28). `build` release 0 warnings; `lint`, `format`, `test-cljs` en verde.
- [x] CHECKPOINT 3 (2026-11-18): partida manual con 4 sesiones llega a un ganador (compuerta M2). Corregido en el checkpoint: `:razti/sync` al reconectar. Trazado de la grilla «pasable»: ajuste fino al backlog. El líder pide movimiento fluido → S03 (interpolación y predicción, C12).
- [x] Paso 8 (2026-11-18): `deps.edn`/`build.clj` (T22 con `.cpcache`), `Dockerfile`, `.dockerignore`, `README.md`, jobs `clean-clone` y `docker` en `.github/workflows/ci.yml`.
- [x] Paso 9 (2026-11-18): los 7 gates en verde (`test` 44/471, `test-cljs-build`, `test-cljs` 31/178, `lint`, `format`, `build` 0 warnings, `uber`); grep de pureza limpio. Sin verificar aquí: `docker build` (el sandbox no ejecuta Docker) y los jobs nuevos de la CI → primera ejecución en el PR.
- [x] Auditoría QA + seguridad (`docs/audits/S02-2026-11-18-{qa,sec}.md`): sin P0/P1; 10 P2 reparados (1 ronda); QA-08/09 reparados en la gobernanza; 8 P3 al backlog (QA-10–12, SEC-04–08).
- [x] `itera-ship` (2026-11-18T10:48:58-05:00): los 7 gates en verde, sin P0/P1 abiertos, sin secretos en el diff, `## Gates` intacto.
- [x] Commit, push, PR #5 y merge (líder); CI completa en verde, incluidos `clean-clone` y `docker`.
- [x] Retro (`docs/retro/S02.md`) y propuesta a `knowledge/` aprobada y escrita.
- [x] Borrador de la compuerta `docs/milestones/M2-compuerta.md` (veredicto pendiente).

## Progreso del build S03
- [x] Pasos 1–3: `config` (visión 11×7, `move-ms`), `engine/can-enter?` y `spectate-next`, `vision.cljc` (snapshot filtrado R19–R22), `specs` (`:razti/spectate`), `loop/broadcast-snapshots!`, `:razti/spectate` en `ws.clj`; escenarios 13 y 14, R22, T24, prueba R20 por jugador.
- [x] Pasos 4–8: `camera.cljs`, `render.cljs`, `predict.cljc` + `prediction.cljs`, `input.cljs` (dirección mantenida cada 200 ms), `touch.cljs` (cruceta, bomba, pantalla completa), unirse por enlace y «Compartir enlace», `index.html`, `style.css`, README.
- [x] Checkpoint 1+2 (líder): ajustes aplicados (controles en vivo, niebla suave, transición de fin de partida).
- [x] Checkpoint 3 (líder, 2026-11-30): partida por el túnel con el celular; eco 403 ms (móvil) y 389 ms (escritorio); experiencia aprobada. Añadida la pantalla completa (cambio de alcance registrado).
- [x] Gates en el sandbox: `test` (64 pruebas, 555 aserciones), `test-cljs` (44/227), `lint` y `format` en verde.
- [x] Gates `test-cljs-build` (0 warnings), `build` (release, 0 warnings) y `uber` (`target/razti.jar`) en verde, corridos por el líder fuera del sandbox (2026-11-30 22:34).

- [x] Auditoría S03 (`docs/audits/S03-2026-11-30-{qa,sec,ux}.md`): 0 P0/P1, 0 de seguridad; 5 P2 de UX reparados (UX-05 con el ajuste del líder: fondo 0,55 + halo); 7 P3 al backlog. Revisión en vivo con Playwright MCP no disponible en la sesión.
- [x] Ship (2026-11-30T23:56:51-05:00): los 7 gates en verde; sin secretos (gitleaks no instalado: revisión mínima con grep, 0 coincidencias). **Listo para PR.**

- [x] PR #10 integrado en `main` (`41a79f4`). Retro en `docs/retro/S03.md`; propuesta a `knowledge/` aprobada y escrita (2026-12-01).

## Progreso del build S04
- [x] TDD S04 aprobado (T31–T37, 2026-12-01).
- [x] Paso 1: `config` (reliquias), `rng.cljc` (Park–Miller), `relics.cljc`, `engine` (bombas de reliquia, revelado, paso 6), `lobby` (semilla), `specs` (Relic, Room, Player); escenarios 8–12, `replay-con-semilla`.
- [x] Paso 2: `rooms.clj` (semilla con SecureRandom), `vision.cljc` (`:relics` reveladas y visibles, HUD propio, `:alive-ids`) + pruebas; bots en verde.
- [x] Paso 3: `campus/path-sides`, `dev/assets.clj` (mapa C47 con baldosas, juntas y bordes), `map-campus.jpeg` y `target/grid-preview.png` regenerados; `campus_test` (≥ 5 soft-blocks elegibles).
- [x] Verificación: JVM 74/598, Node 53/261, lint, formato y pureza en verde (2026-12-01).
- [x] CHECKPOINT 1 (2026-12-01): el líder aprueba el mapa generado, la grilla y las apariciones sin ajustes.
- [x] Paso 5 (2026-12-01): reliquias en `render` (rombo con brillo); `hud.cljs` (jugadores con eliminados atenuados, 💣, barra de reliquia con parpadeo y variante de movimiento reducido, punto de conexión); eco cada 5 s (`ws/echo!`); P3 UX-07, UX-08, UX-09, UX-10 y QA-02; pares del HUD en `00-core.md` §3.2 (fondo del HUD 0,75). Lint, formato, `release app` sin warnings, JVM 74/598 y Node 54/267 en verde.
- [x] CHECKPOINT 2 (2026-12-01): el líder probó el avance por el túnel y lo aprueba («está muy bien el juego»).
- **Decisión del líder (2026-12-01), pendiente de formalizar:** prioridad siguiente = música y sonidos (ya están en el S05, C51) y **3 vidas por jugador**. Las vidas son un No-Go del brief v1.2 §5, así que requieren el brief v1.3 y `/itera-scope --cambio`, y conviene que vayan en el S05 junto con el sonido. Reglas que dio el líder: 3 vidas; al recibir un golpe se reaparece en un lugar aleatorio (con el PRNG de la semilla, que es puro); sin invulnerabilidad por ahora. Quedan para el TDD del S05: qué celdas son válidas para reaparecer, R11 con vidas (el desconectado sigue en juego hasta perder las 3) y los escenarios 2 y 6 del brief.
- [x] Paso 7 (2026-12-02): el líder instala `@playwright/test` 1.64.1 y Chromium; `playwright.config.ts` y `e2e/s04.spec.ts` (escenario 15, espectador, movimiento reducido y móvil vertical): 4/4 en verde. La e2e encontró 2 defectos que ya están corregidos: el primer «Cambiar jugador» no cambiaba (S03) y la espera del resultado con movimiento reducido. JVM 74/599, Node 54/268.
- [x] Gate `e2e` en `AGENTS.md`, después de `build` (el líder lo confirmó el 2026-12-02: «la idea es que se automatice»). También corre en la CI (`ci.yml`, job `gates`) tras instalar Chromium.
- [x] CHECKPOINT 3 ★ (2026-12-02), evidencia del líder: partida por el túnel con **3 celulares a la vez, cada uno con su propia red de datos**; «la experiencia fue buena». Frente al criterio de §9 (4 navegadores, ≥ 1 móvil, ≥ 2 redes): las redes y el móvil se cumplen (3 de cada uno); jugaron **3 navegadores en lugar de 4**. Eco y ganador no registrados (n/d). La compuerta del M3 la decide el líder en el veredicto.
- [x] Paso 9 (2026-12-02): los 8 gates en verde (test 74/599, test-cljs-build y test-cljs 54/268, lint, format, build sin warnings, e2e 4/4, uber), pureza (solo coincide `rng/rand-int*`, que es el PRNG puro) y gitleaks sin secretos.
- [x] Cierre automático: auditoría S04 (0 P0/P1, 0 de seguridad; UX-02 bajó de P1 a P2 en la verificación); fix de UX-01 (fondo del HUD 0,82) y UX-02 (espectador en móvil) en 1 ronda; 6 P3 en backlog (QA-01, QA-02, UX-03 a UX-06). Sin revisión en vivo con Playwright MCP (no disponible en la sesión): la cubren las e2e con capturas de geometría.

## Siguiente paso inmediato
- Retro S04 escrita (`docs/retro/S04.md`) y propuesta a `knowledge/` aprobada y escrita (2026-12-02). Compuerta en `docs/milestones/M3-compuerta.md`.
- Veredicto M3: **Go** (2026-12-02; `docs/milestones/M3-compuerta.md`). Siguiente: el líder etiqueta `git tag m3` sobre `main@7aba99e`; cambio «3 vidas por jugador» registrado en el SCOPE (2026-12-02; R23–R26 y R11). Brief v1.3 aprobado el 2026-12-02 (`docs/brief/MVP-SCOPE-BRIEF-RAZTI-v1.3.md`). Replan del M4 aprobado (2026-12-02): S05 vidas y sonido (03–04/12), S06 animaciones y UX (05–06/12), S07 ★ auditoría y cierre (07–08/12). Siguiente: `/iterastack:itera-scope --iniciar S05` y `/iterastack:itera-tdd-unify --sprint S05`.
- Pendientes del líder: instalar gitleaks; instalar `@playwright/test` y Chromium en el paso 7.
