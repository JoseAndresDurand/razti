# RAZTI

Arena multijugador 2D en tiempo real para 2 a 4 jugadores, ambientada en el campus de Ingenierías. Cada jugador coloca bombas para abrirse paso y eliminar a los demás; gana el último en pie.

Proyecto académico de programación funcional: las reglas del juego son funciones puras en Clojure/ClojureScript que comparten el servidor y el navegador.

Esta guía explica cómo **lanzar el juego desde un GitHub Codespace y jugar por Internet** con otras personas, sin instalar nada en tu computadora. Para ejecutarlo en tu propio equipo o con Docker, mira [docs/jugar-en-local.md](docs/jugar-en-local.md).

---

## Qué necesitas

| Necesitas | Para qué |
| :--- | :--- |
| Una cuenta de GitHub | Crear el Codespace. Cada cuenta personal tiene una cuota mensual gratuita de Codespaces |
| Un navegador | Usar el Codespace y jugar |
| Nada más | El Codespace instala todo lo necesario al crearse |

**Herramientas que el Codespace instala solo** (versiones fijas):

| Herramienta | Versión | Uso |
| :--- | :--- | :--- |
| JDK (Eclipse Temurin) | 21 | Servidor del juego |
| Clojure CLI | 1.12.6.1673 | Dependencias y arranque del servidor |
| Node.js | 22 | Compilación del cliente |
| pnpm | 12.21.0 | Dependencias del cliente |
| cloudflared | 2026.10.7 | Túnel público (lo descarga `dev/play.sh` la primera vez) |

**Stack del juego:** Clojure 1.12 (servidor con http-kit, reitit y Sente sobre WebSocket), ClojureScript con shadow-cljs (cliente en Canvas 2D) y Malli (validación).

---

## ¿Se te acabó la cuota de Codespaces? Cualquiera puede lanzarlo

El repositorio es público. Cualquier persona con cuenta de GitHub puede crear **su propio** Codespace de este repositorio, y el uso se descuenta de **su** cuota, no de la de quien lo creó. Si a un compañero del equipo se le acaba la cuota, otro lo lanza desde su cuenta con los mismos pasos.

Dos formas:

- **Directo desde este repositorio** (recomendado para jugar): sigue los pasos de abajo.
- **Desde una copia propia (fork):** en GitHub, pulsa **Fork** para copiar el repositorio a tu cuenta y sigue los mismos pasos desde tu copia. Úsalo si quieres hacer cambios.

---

## Paso a paso

### 1. Crea el Codespace

1. En la página del repositorio en GitHub, pulsa el botón verde **Code**.
2. Abre la pestaña **Codespaces**.
3. Pulsa **Create codespace on main**.

Se abre un editor en el navegador. La primera vez tarda **unos 3 a 6 minutos**: instala Java, Clojure, Node y las dependencias. Mientras tanto verás en la terminal `Running postCreateCommand...`.

Está listo cuando la terminal muestra:

```
Toolchain de RAZTI listo.
```

> Si no ves la terminal: menú ☰ → **Terminal → New Terminal**.

### 2. Lanza el juego

En la terminal del Codespace, escribe:

```bash
bash dev/play.sh
```

El script hace todo solo:

1. Compila el cliente del juego (unos segundos).
2. Descarga `cloudflared` la primera vez.
3. Abre un **Cloudflare Quick Tunnel**: una URL pública y gratuita, sin cuenta ni configuración.
4. Arranca el servidor permitiendo esa URL.

Al terminar muestra un recuadro como este:

```
  ┌──────────────────────────────────────────────────────────────────────┐
     RAZTI está en línea. Comparte esta URL con los demás jugadores:

     https://palabras-al-azar.trycloudflare.com
  └──────────────────────────────────────────────────────────────────────┘
```

Deja esa terminal abierta mientras juegan.

### 3. Abre el juego y compártelo

1. Abre la URL `https://….trycloudflare.com` en tu navegador.
2. Envíasela a los demás jugadores: pueden estar en cualquier red (otra casa, datos móviles…).
3. En la barra de abajo de la página debe decir **«Conexión: WebSocket · eco N ms»**.

> **Importante:** usa siempre la URL de **trycloudflare.com**. Si Codespaces te ofrece abrir el puerto 3000 (pestaña **Ports** o un aviso emergente), ignóralo: esa URL de `app.github.dev` **no funciona** para el juego.

### 4. Juega

1. Escribe tu nombre: de 1 a 12 letras, números, `_` o `-`, **sin tildes ni espacios**.
2. Uno pulsa **Crear sala** y luego **Compartir enlace**: los demás abren ese enlace (ya trae el código de la sala), escriben su nombre y pulsan **Unirse**. También pueden escribir a mano el **código de 5 caracteres** (máximo 4 jugadores).
3. Quien creó la sala pulsa **Iniciar partida** (con 2 o más jugadores).

| Computadora | Celular | Acción |
| :--- | :--- | :--- |
| W A S D o flechas (mantén pulsado para seguir avanzando) | Cruceta de la izquierda (puedes deslizar el dedo entre flechas) | Moverse |
| Espacio | Botón 💣 de la derecha | Colocar una bomba |

Gana el último jugador en pie. Quien creó la sala puede pulsar **Reiniciar** para otra partida.

Solo ves lo que hay a tu alrededor (11 × 7 casillas); el resto del mapa queda bajo la niebla. Si te eliminan, sigues viendo la partida a través de otro jugador y puedes pulsar **Cambiar jugador**. En el celular, juega en horizontal.

### 5. Termina

1. En la terminal del juego, pulsa **Ctrl+C**: se detienen el servidor y el túnel, y la URL deja de funcionar.
2. Detén el Codespace para no gastar cuota: en GitHub, **Code → Codespaces → ⋯ → Stop codespace**.

---

## Cuánto dura una sesión

- El Codespace corre en la nube de GitHub: puedes cerrar el navegador o apagar tu computadora mientras otros juegan.
- Pero **se detiene solo por inactividad**: por defecto, a los **30 minutos** sin que nadie use el editor o la terminal. Puedes subirlo hasta **240 minutos** en [github.com/settings/codespaces](https://github.com/settings/codespaces) → **Default idle timeout** (aplica a los Codespaces que crees después).
- Al volver a abrir un Codespace detenido, vuelve a ejecutar `bash dev/play.sh`: la URL será **otra** y hay que compartirla de nuevo. Puedes añadir `--no-build` si el cliente ya estaba compilado.

---

## Si algo falla

| Síntoma | Causa y solución |
| :--- | :--- |
| La barra dice **«Desconectado»** o aparece **«No se pudo completar la acción.»** | Abriste la URL de `app.github.dev` en vez de la de `trycloudflare.com`. Usa la del recuadro de `dev/play.sh`. |
| La URL del túnel no carga | Espera unos segundos y recarga: el túnel tarda en estar disponible la primera vez. |
| **«El nombre debe tener de 1 a 12 letras…»** | El nombre lleva tildes, ñ, espacios o está vacío. |
| **«Ya estás en una sala.»** | Ya estás en una sala desde otra pestaña del mismo navegador; recarga la página para volver a ella. Para jugar varios desde un mismo equipo, usa navegadores distintos o una ventana de incógnito. |
| **«El puerto 3000 ya está en uso»** al lanzar `dev/play.sh` | Ya hay un juego corriendo en otra terminal. Detenlo con Ctrl+C y vuelve a lanzar. |
| La terminal se queda en `Running postCreateCommand...` más de 10 minutos | Abre una terminal nueva (**+**) y ejecuta `bash .devcontainer/post-create.sh`. |
| El juego dejó de responder a todos a la vez | El Codespace se detuvo por inactividad o por cuota. Ábrelo de nuevo y lanza `bash dev/play.sh` (la URL cambia). |

---

## Sin el script (paso a paso manual)

Si prefieres hacerlo a mano, en dos terminales del Codespace:

```bash
# Terminal 1: compila el cliente y abre el túnel
pnpm exec shadow-cljs release app
mkdir -p ~/.local/bin
curl -fsSL -o ~/.local/bin/cloudflared https://github.com/cloudflare/cloudflared/releases/download/2026.10.7/cloudflared-linux-amd64
chmod +x ~/.local/bin/cloudflared
~/.local/bin/cloudflared tunnel --url http://127.0.0.1:3000
```

Copia la URL `https://….trycloudflare.com` que aparece y, en la terminal 2, arranca el servidor con **esa URL exacta** (sin `/` al final):

```bash
RAZTI_ALLOWED_ORIGINS=https://<palabras>.trycloudflare.com clojure -M:run
```

---

## Seguridad

- Mientras el túnel está abierto, **cualquiera con la URL puede entrar**. Ciérralo al terminar (Ctrl+C) y comparte la URL solo con quienes juegan.
- El servidor escucha solo dentro del Codespace (`127.0.0.1`); el túnel es la única entrada.
- Límites del servidor: 3 salas a la vez, 4 jugadores por sala, 30 acciones por segundo por jugador; una sala se cierra tras 5 minutos sin actividad.

## Más información

- [Jugar en tu equipo o con Docker, y desarrollo](docs/jugar-en-local.md)

## Licencias

- Código: [MIT](LICENSE).
- Imágenes de `resources/public/assets/` (mapa y personaje): [CC BY 4.0](resources/public/assets/LICENSE).
