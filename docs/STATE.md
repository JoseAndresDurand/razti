# Estado del Proyecto: razti
- **Última actualización:** 2026-11-18
- **Hito activo:** `M3 [ACTIVO]: Jugable en móvil y fluido` (01–04/12)
- **Sprint en curso:** ninguno · último cerrado `S03 [CERRADO]` (PR #10, `41a79f4`); siguiente `S04 ★` (03–04/12)
- **Fase:** `Fase 3 - S03 cerrado · pendiente iniciar S04`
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

## Siguiente paso inmediato
- `/iterastack:itera-scope --iniciar S04` (★ M3: mapa desde la grilla, reliquias, HUD, e2e, partida WAN). Acciones de la retro para el S04: matriz de contraste §3.2 del juego, P3 de backlog del HUD, e2e móvil a 375 px con movimiento reducido y 3 jugadores.
- Pendientes del líder: correo personal en `docs/brief/` (repo público); instalar gitleaks; commit del playbook (`knowledge/`).
