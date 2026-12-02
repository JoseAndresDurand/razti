# Compuerta de validación — Hito M3: Jugable en móvil y fluido

- **Producto:** RAZTI · **Proyecto:** razti · **Alias:** C02
- **Etapa del brief:** M3 · Jugable en móvil y fluido (01/12–04/12; ejecutado del 30/11 al 02/12) · **Sprint de cierre:** S04 ★
- **Fecha de la compuerta:** 2026-12-02 · **Versión evaluada:** `m3` (commit `5aa0f09`, rama `sprint/S04-mapa-reliquias`; el hash final de `main` se completa tras el merge) · **Entorno:** local, Cloudflare Quick Tunnel y CI de GitHub
- **Documento de referencia:** `docs/01-SCOPE.md` (Hito M3, "Compuertas de validación") y MVP Scope Brief v1.2 §8 y §9

> Borrador generado por `/itera-retro`. **El veredicto lo dicta el líder**: este documento junta la evidencia, no decide.
> Después del veredicto: `/itera-scope --veredicto M3 go|pivot|no-go`.

## Hipótesis del hito
- Con movimiento fluido, visión limitada y controles táctiles, 4 jugadores (al menos uno en móvil) en redes distintas disfrutan una partida completa en la que las reliquias cambian el curso del juego.

## Métricas frente a umbrales
| # | Métrica | Valor medido | Periodo / tamaño de muestra | Umbral Go | Umbral No-Go | Fuente de la evidencia | Lectura |
|---|---|---|---|---|---|---|---|
| 1 | Escenarios BDD 8–15 (reliquias, visión, móvil) | 0 fallos y 0 errores: JVM 74 pruebas / 599 aserciones, Node 54 / 268, e2e 4/4 | 2026-12-02 | 0 fallos y 0 errores en `test`, `test-cljs` y `e2e` | Sin No-Go automático → Pivot (decide el líder) | Gates `test`, `test-cljs` y `e2e` (ship del S04) | supera Go |
| 2 | Visión filtrada en el servidor (R20) | En verde: un snapshot no contiene jugadores, bombas, celdas de blast ni reliquias fuera del rectángulo de 11×7, ni reliquias ocultas, ni la semilla | 2026-12-02 | Prueba de filtrado en verde | ídem | `vision_test` (gate `test`) | supera Go |
| 3 | Gates del perfil | `lint` 0/0, `format`, `build` sin warnings, `uber` | 2026-12-02 | Verde | ídem | Ship del S04 | supera Go |
| 4 | Partida WAN | **3 celulares** a la vez, cada uno con su propia red de datos, por el túnel; «la experiencia fue buena». S03: 2 dispositivos (móvil 403 ms, escritorio 389 ms). Eco y ganador del S04: no registrados | 2026-12-02 · 3 dispositivos, 3 redes | 4 navegadores, ≥ 1 móvil, ≥ 2 redes, llegan a un ganador | ídem | Checkpoint 3 (líder) | entre umbrales: móvil y redes por encima del criterio (3 y 3); **3 navegadores en lugar de 4**; ganador sin dato |

## Entregables del hito
| Entregable (del SCOPE) | Estado | Evidencia |
|---|---|---|
| S03: predicción e interpolación, cámara con visión filtrada, espectador, controles táctiles, unirse por enlace | entregado | PR #10; retro S03; e2e `@S04 espectador` y `@S04 escenario 15` |
| Mapa generado desde la grilla y trazado revisado (C47) | entregado | `dev/assets.clj`; checkpoint 1 aprobado sin ajustes |
| `shared/rng.cljc` y `shared/relics.cljc`, semilla por partida (C48, C49) | entregado | `rng_test`, `relics_test` (escenarios 8–12), `replay_test/replay-con-semilla` |
| HUD (C52) | entregado | `hud.cljs`; checkpoint 2; e2e (bombas, eliminado en el HUD) |
| e2e Playwright escritorio y móvil, gate `e2e` | entregado | `e2e/s04.spec.ts` 4/4; `AGENTS.md` y `ci.yml` |
| Informe de la partida WAN | parcial | Métrica 4 (3 navegadores) |

## Criterios BDD del hito
| Escenario | Prueba automática | Resultado |
|---|---|---|
| 8 — Revelado y recogida | `relics_test/escenario-8` | verde |
| 9 — Bombas seguidas con reliquia | `relics_test/escenario-9` | verde |
| 10 — Acumulación | `relics_test/escenario-10` | verde |
| 11 — Fin del efecto | `relics_test/escenario-11` | verde |
| 12 — Reparto determinista y no uniforme | `relics_test/escenario-12` | verde |
| 13 — Filtrado | `vision_test` | verde |
| 14 — Espectador | `engine_test/spectate-next`, `rooms_test/spectate-por-el-router`, e2e `@S04 espectador` | verde (defecto del S03 corregido) |
| 15 — Partida en móvil | e2e `@S04 escenario 15` (3 escritorios + Pixel 7 que entra por el enlace y gana) | verde |
| Escenarios 1–7 y S02-1 a S02-5 | `test/cljc`, `test/clj` | verde |

## Riesgos y aprendizajes que pesan en la decisión
- **Partida WAN con 3 navegadores en lugar de 4.** Las redes distintas y el móvil superan el criterio. El cuarto jugador no se probó por WAN, pero el escenario 15 automatizado juega con 4 (3 escritorios + 1 móvil).
- **Defecto escapado del S03** (P2): el primer «Cambiar jugador» no cambiaba. Lo detectó la e2e y ya está corregido.
- **Backlog P3** (5 de este sprint): tamaño de letra de la raíz en px, `aria-label` en un `li`, colores sin token, escrituras al DOM del HUD y `touch.cljs` en el árbol del TDD. Más los P3 de seguridad de sprints anteriores, que van al S06.
- **Cambio de alcance pedido:** 3 vidas por jugador (No-Go del brief v1.2). Necesita el brief v1.3 y afecta el plan del M4.
- Sin escaneo de Claude Security del hito todavía.

## Opciones
- **Go:** activar el M4 (S05: sonido y, si se aprueba el brief v1.3, 3 vidas; animaciones y UX complementaria según el replan; S06 ★ auditoría y cierre del MVP).
- **Pivot:** repetir la partida WAN con 4 navegadores antes de activar el M4, o rehacer el M4 alrededor de las vidas y el sonido con el brief v1.3.
- **No-Go:** congelar el producto en la versión jugable en móvil (M3).

## Veredicto del líder
| Veredicto | Motivo | Fecha | Líder |
|---|---|---|---|
| GO | Métricas 1–3 superan el umbral Go; la partida WAN se jugó con 3 celulares en 3 redes distintas («la experiencia fue buena») en lugar de 4 navegadores, y el líder la acepta porque el escenario 15 automatizado cubre 4 jugadores con móvil; entregables 5/6 (informe WAN parcial) y BDD 8–15 en verde | 2026-12-02 | José Andrés Durand |
