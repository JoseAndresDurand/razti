# MVP Scope Brief — RAZTI · Multiplayer 2D Tactical Arena

- **Versión:** 1.3
- **Fecha:** 2026-12-02
- **Versión anterior:** 1.2 (aprobada el 2026-11-30), `docs/brief/MVP-SCOPE-BRIEF-RAZTI-v1.2.md`
- **Ubicación:** `docs/brief/` es la copia versionada y la fuente única
- **Autor:** José Andrés Durand (jandres@unsa.edu.pe) · redactado con Claude Code
- **Tipo de proyecto (IteraStack):** producto académico · **Perfil:** `clojure-game`
- **Estado:** APROBADO por el líder el 2026-12-02. Fuente de `docs/01-SCOPE.md` (`/itera-scope --replan`).

> **Naturaleza del documento.** Contrato anti-*scope creep* del MVP: dice **qué** se construye y con qué límites. El plan operativo (sprints, fechas, estados) vive en `docs/01-SCOPE.md`. Directiva de gobernanza (GH-600): ningún archivo de código se genera fuera del stack, las reglas y los No-Gos declarados aquí.

> **Alcance de esta versión.** La v1.3 es un **delta** sobre la v1.2: solo cambia lo relativo a las **vidas** (C54). Las secciones 1, 2, 3, 4, 7, 10 y 11 de la v1.2 siguen vigentes sin cambios. Las secciones 5, 6, 8, 9 y 12 se reproducen aquí solo en lo que cambia; lo demás de ellas sigue vigente como está en la v1.2.

> **Estado al redactar:** M1, M2 y M3 cerrados con veredicto **Go** (M3 el 2026-12-02). El juego se probó por el túnel con 3 celulares en 3 redes de datos distintas. Esta versión agrega **3 vidas por jugador** antes de cerrar el MVP en el M4.

## 0. Cambios respecto a la v1.2

### 0.1 Decisiones ya tomadas que esta versión incorpora (2026-11-30 a 2026-12-02)

| # | Cambio | Origen |
|---|---|---|
| — | R19: el área visible es un rectángulo de **11×7** celdas, igual para todos (ya aclarado en la v1.2) | Líder, 2026-11-30 |
| — | Gate `e2e` (Playwright, escritorio y móvil) en `AGENTS.md` y en la CI | Líder, 2026-12-02 |

### 0.2 Cambios nuevos de esta versión (2026-12-02)

| # | Cambio | Motivo |
|---|---|---|
| C54 | **3 vidas por jugador** (deja de ser No-Go): al perder una vida, el jugador desaparece **2 s** y **reaparece en una celda libre y segura elegida al azar con la semilla de la partida**, sin invulnerabilidad. Pierde el efecto de la reliquia. Al desconectarse pierde todas sus vidas (cambia R11, C36). Gana el último jugador con vidas | Partidas más largas y con revancha: una sola explosión ya no deja a un jugador fuera para el resto de la partida |

## 5. Alcance (MoSCoW) — cambios

| Categoría | Funcionalidad |
|---|---|
| CORE | **Vidas:** 3 por jugador con reaparición (C54, §5.4) |
| NO-GO | Cuentas de usuario, ranking o chat (**las vidas salen de esta fila**) |
| NO-GO | **Invulnerabilidad** al reaparecer (por ahora; ninguna reliquia la otorga) |

### 5.1 Reglas de juego — cambios

| # | Regla | Valor |
|---|---|---|
| R8 | Blast activo | Le quita **1 vida** a todo jugador que esté o entre en sus celdas mientras dure (antes: lo eliminaba). Un jugador pierde como máximo 1 vida por tick |
| R10 | Orden del tick | 1) entradas en orden de llegada, 2) mechas, 3) detonación (con cadena), 4) daño (**vidas**), 5) duración de blasts, 6) reliquias (recogida y reloj), **7) reaparición**, 8) victoria |
| R11 | Desconexión | El jugador pierde **todas** sus vidas y queda eliminado en el tick en que se detecta (cambia C36) |
| R15 | Recogida | Sin cambios, aclarado: solo un jugador **en el mapa** (vivo y no en espera de reaparecer) toma reliquias |

### 5.4 Reglas nuevas: vidas (C54)

| # | Regla | Valor |
|---|---|---|
| R23 | Vidas | Cada jugador empieza la partida con **3** (valor en `config.cljc`). El reinicio de la sala las restablece |
| R24 | Perder una vida | Con vidas restantes, el jugador sale del mapa y espera **40 ticks (2 s)**; mientras espera no se mueve, no coloca bombas, no recibe daño ni toma reliquias, y recibe la vista de un jugador vivo como en R21. Con **0 vidas** queda eliminado y aplica R21 hasta el final de la partida |
| R25 | Reaparición | Al terminar la espera, aparece en una **celda libre y segura**: vacía (`0`), sin bomba, sin jugador, sin reliquia revelada, y **fuera del alcance** de toda bomba activa (propagación de R6 con su radio) y de todo blast activo. La celda la elige el motor con el PRNG de la partida (C49), así que el replay sigue siendo determinista. Si en ese tick no hay ninguna celda segura, la espera se alarga 1 tick y se vuelve a intentar. **Sin invulnerabilidad** |
| R26 | Reliquia al morir | Al perder una vida, `relic-bombs` y `relic-ticks` vuelven a 0. Las bombas que ya colocó siguen su mecha |
| R27 | Victoria y empate | Gana el último jugador que conserva vidas (en el mapa o en espera). Si todos los que tenían vidas pierden la última en el mismo tick, es empate |

## 6. Estructura del estado — cambios

```clojure
{:room/players {"uid-1" {...
                         :player/lives          3   ;; R23: vidas restantes
                         :player/respawn-ticks  0   ;; R24: >0 mientras espera reaparecer
                         }}}
```

- Las vidas de todos los jugadores son públicas (el HUD las muestra). La celda de reaparición se calcula solo en el servidor y se envía filtrada por la visión (R20), como cualquier otra posición.
- No hay eventos de red nuevos del cliente: las vidas no se pueden pedir ni modificar desde el navegador.

## 8. Especificaciones ejecutables (BDD) — nuevos

Los escenarios 1 a 15 y S02-1 a S02-5 siguen vigentes. Donde un escenario anterior supone que un blast elimina, el TDD lo adapta con jugadores de **1 vida** (el valor de R23 es configurable en las pruebas). La e2e del S04 se adapta igual.

```gherkin
Feature: Vidas (razti.shared.engine)

  Scenario: 16. Pierde una vida y reaparece
    Given "p1" con 3 vidas dentro de un blast activo
    When se ejecuta tick-game
    Then "p1" tiene 2 vidas, no está en el mapa y respawn-ticks 40
    When pasan 40 ticks
    Then "p1" está en una celda libre y segura y puede moverse

  Scenario: 17. Última vida
    Given "p1" con 1 vida, "p2" con 2 vidas y "p3" con 1 vida
    When un blast alcanza a "p1" y a "p2" en el mismo tick
    Then "p1" queda eliminado y observa a un jugador vivo
    And "p2" tiene 1 vida y espera reaparecer
    And la partida sigue

  Scenario: 18. Reaparición segura y determinista
    Given una semilla S, una bomba activa en [5 5] y "p1" esperando reaparecer
    When "p1" reaparece dos veces desde el mismo estado
    Then las dos veces aparece en la misma celda
    And esa celda está vacía, sin jugador, y fuera del alcance de la bomba en [5 5]

  Scenario: 19. Desconexión con vidas
    Given "p1" con 3 vidas
    When el servidor detecta la desconexión de "p1"
    Then "p1" tiene 0 vidas y queda eliminado en ese tick

  Scenario: 20. Reliquia al morir
    Given "p1" con 2 vidas, relic-bombs 5, relic-ticks 300 y 2 bombas activas
    When un blast le quita una vida
    Then "p1" tiene relic-bombs 0 y relic-ticks 0
    And las 2 bombas siguen activas

  Scenario: 21. Victoria con vidas
    Given "p1" con 1 vida y "p2" con 2 vidas, únicos con vidas
    When un blast alcanza a ambos en el mismo tick
    Then "p2" gana la partida
```

## 9. Hitos y condiciones de parada — cambios

| Hito | Contenido | Condición de parada |
|---|---|---|
| **M3. Jugable en móvil y fluido** | (Entregado, Go el 2026-12-02) | — |
| **M4. Experiencia** | **S05:** **3 vidas con reaparición (C54)**, sonido (música y efectos sintetizados), animaciones, cuenta regresiva, avisos de conexión, resultados, ayuda de controles. **S06 ★:** auditoría completa (QA, seguridad, UX con verificación adversarial), escaneo de Claude Security, backlog P3 de seguridad, cierre del MVP | Gates y e2e en verde, **incluidos los escenarios 16–21**; sin P0/P1 abiertos; 60 FPS en escritorio y 30 o más en un móvil de gama media; partida WAN de cierre con sonido, animaciones **y vidas** |

> El reparto del S05 entre vidas, sonido y animaciones lo decide `/itera-scope --replan`: si no cabe en 2 días, se propone mover parte de las animaciones o de la UX complementaria (SHOULD/COULD) sin tocar el S06.

## 11. Pendientes del líder — nuevos

1. ~~Aprobar esta v1.3~~ (aprobada el 2026-12-02).
2. ~~Confirmar R25 (sin celda segura, la espera se alarga 1 tick) y el tope de 1 vida por tick de R8~~ (confirmados el 2026-12-02).
3. Decidir en el `--replan` si el S05 se divide (las vidas primero, luego el sonido) o si algo de C50/C52 pasa al S06.

## 12. Post-MVP — cambios

| Componente | Estado |
|---|---|
| Cuentas, ranking, chat | No-Go / post-MVP |
| Invulnerabilidad al reaparecer o como efecto de una reliquia | Post-MVP (decisión del líder, 2026-12-02) |
