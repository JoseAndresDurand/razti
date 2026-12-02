import { test, expect, devices, type Browser, type BrowserContextOptions, type Page } from '@playwright/test';

// TDD M3/S04 §8, T36, T37. Ganador determinista sin ganchos en el servidor: los
// que deben perder colocan una bomba y se quedan quietos (las apariciones están a
// más de 2 celdas entre sí), y el ganador coloca la suya después, así que la
// partida termina antes de que explote.

const BASE = 'http://127.0.0.1:3100';
const DESKTOP: BrowserContextOptions = { baseURL: BASE, viewport: { width: 1280, height: 720 } };
const MOBILE: BrowserContextOptions = { ...devices['Pixel 7'], baseURL: BASE };
const CODE_RE = /^Sala ([ABCDEFGHJKLMNPQRSTUVWXYZ2-9]{5})$/;

async function open(browser: Browser, opts: BrowserContextOptions = DESKTOP): Promise<Page> {
  const ctx = await browser.newContext(opts);
  return ctx.newPage();
}

async function roomCode(page: Page): Promise<string> {
  const heading = page.getByRole('heading', { name: CODE_RE });
  await expect(heading).toBeVisible();
  const m = (await heading.textContent())?.trim().match(CODE_RE);
  expect(m).not.toBeNull();
  return m![1];
}

async function createRoom(page: Page, name: string): Promise<string> {
  await page.goto('/');
  await page.getByLabel('Tu nombre', { exact: true }).fill(name);
  await page.getByRole('button', { name: 'Crear sala', exact: true }).click();
  return roomCode(page);
}

/** C52, T30: se une con el enlace /?sala=CODIGO (el código llega relleno). */
async function joinByLink(page: Page, name: string, code: string): Promise<void> {
  await page.goto(`/?sala=${code}`);
  await expect(page.getByLabel('Código de sala', { exact: true })).toHaveValue(code);
  await page.getByLabel('Tu nombre', { exact: true }).fill(name);
  await page.getByRole('button', { name: 'Unirse', exact: true }).click();
  await expect(page.getByRole('heading', { name: `Sala ${code}`, exact: true })).toBeVisible();
}

async function start(owner: Page, all: Page[]): Promise<void> {
  await owner.getByRole('button', { name: 'Iniciar partida', exact: true }).click();
  // T35: el HUD aparece solo con la partida en juego.
  for (const p of all) await expect(p.locator('#hud')).toBeVisible();
}

/** Coloca una bomba con Espacio y comprueba en el HUD que se gastó. */
async function bombAndStay(page: Page): Promise<void> {
  await expect(page.getByText('💣 1', { exact: true })).toBeVisible();
  await page.keyboard.press('Space');
  await expect(page.getByText('💣 0', { exact: true })).toBeVisible();
}

async function expectWinner(pages: Page[], name: string): Promise<void> {
  for (const p of pages) await expect(p.getByText(`Ganó ${name}`, { exact: true })).toBeVisible({ timeout: 10_000 });
}

/** Libera la sala: el servidor admite 3 a la vez y la quita cuando sale el último. */
async function leaveAll(pages: Page[]): Promise<void> {
  for (const p of pages) {
    await p.getByRole('button', { name: 'Salir', exact: true }).click();
    await expect(p.getByRole('button', { name: 'Crear sala', exact: true })).toBeVisible();
    await p.context().close();
  }
}

test.describe('@S04 partida', () => {
  test('@S04 escenario 15: el móvil se une por enlace y gana', async ({ browser }) => {
    const ana = await open(browser);
    await ana.context().grantPermissions(['clipboard-read', 'clipboard-write'], { origin: BASE });
    const code = await createRoom(ana, 'Ana');

    // El creador comparte: sin navigator.share en escritorio, el enlace va al portapapeles.
    await ana.getByRole('button', { name: 'Compartir enlace', exact: true }).click();
    await expect(ana.getByText('Enlace copiado', { exact: true })).toBeVisible();
    const link = await ana.evaluate(() => navigator.clipboard.readText());
    expect(link).toBe(`${BASE}/?sala=${code}`);
    // UX-10: el aviso se limpia a los 3 s.
    await expect(ana.getByText('Enlace copiado', { exact: true })).toBeHidden({ timeout: 5_000 });

    const beto = await open(browser);
    const caro = await open(browser);
    const movil = await open(browser, MOBILE);
    await joinByLink(beto, 'Beto', code);
    await joinByLink(caro, 'Caro', code);
    await joinByLink(movil, 'Movil', code);
    const all = [ana, beto, caro, movil];
    await start(ana, all);

    for (const p of [ana, beto, caro]) await bombAndStay(p);

    // Controles táctiles: un toque en ▲ y luego 💣.
    await expect(movil.locator('#dpad')).toBeVisible();
    await movil.locator('[data-dir="up"]').tap();
    await movil.locator('#bomb-button').tap();

    await expectWinner(all, 'Movil');
    await leaveAll(all);
  });

  test('@S04 espectador: el eliminado observa y cambia de jugador', async ({ browser }) => {
    const ana = await open(browser);
    const code = await createRoom(ana, 'Ana');
    const beto = await open(browser);
    const caro = await open(browser);
    await joinByLink(beto, 'Beto', code);
    await joinByLink(caro, 'Caro', code);
    const all = [ana, beto, caro];
    await start(ana, all);

    await bombAndStay(ana);
    // T25: observa al primer vivo por orden de llegada; «Cambiar jugador» pasa al siguiente.
    await expect(ana.getByText('Eliminado · observando a Beto', { exact: true })).toBeVisible({ timeout: 6_000 });
    await ana.getByRole('button', { name: 'Cambiar jugador', exact: true }).click();
    await expect(ana.getByText('Eliminado · observando a Caro', { exact: true })).toBeVisible();
    // T35: en el HUD de los demás, Ana aparece eliminada.
    await expect(beto.getByLabel('Ana, eliminado', { exact: true })).toBeVisible();

    await bombAndStay(beto);
    await expectWinner(all, 'Caro');
    await leaveAll(all);
  });

  test('@S04 movimiento reducido: el resultado aparece sin alejamiento', async ({ browser }) => {
    const reduced: BrowserContextOptions = { ...DESKTOP, reducedMotion: 'reduce' };
    const ana = await open(browser, reduced);
    const code = await createRoom(ana, 'Ana');
    const beto = await open(browser, reduced);
    await joinByLink(beto, 'Beto', code);
    const all = [ana, beto];
    await start(ana, all);

    // Mide en la página, desde el fin (el HUD se oculta) hasta que aparece el resultado.
    const elapsed = beto.evaluate(
      () =>
        new Promise<number>((resolve) => {
          let end = 0;
          const tick = () => {
            const now = performance.now();
            if (!end && document.getElementById('hud')?.hidden) end = now;
            if (end && !document.getElementById('result')?.hidden) return resolve(now - end);
            requestAnimationFrame(tick);
          };
          requestAnimationFrame(tick);
        }),
    );
    await bombAndStay(ana);
    expect(await elapsed).toBeLessThan(2_200);
    await expectWinner(all, 'Beto');
    await leaveAll(all);
  });
});

test.describe('@S04 @mobile', () => {
  test.use({ viewport: { width: 375, height: 667 } });

  test('@S04 @mobile móvil vertical: sin desplazamiento horizontal, con controles y espectador', async ({ page, browser }) => {
    const code = await createRoom(page, 'Movil');
    const beto = await open(browser);
    const caro = await open(browser);
    await joinByLink(beto, 'Beto', code);
    await joinByLink(caro, 'Caro', code);
    await start(page, [page, beto, caro]);

    await expect(page.getByText('Gira tu celular para ver mejor', { exact: true })).toBeVisible();
    const overflow = await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth);
    expect(overflow).toBeLessThanOrEqual(0);
    await expect(page.locator('#dpad')).toBeVisible();
    await expect(page.locator('#bomb-button')).toBeVisible();
    // UX-07: los controles táctiles quedan fuera del árbol accesible y del tabulador.
    await expect(page.locator('#touch-controls')).toHaveAttribute('aria-hidden', 'true');
    await expect(page.locator('#bomb-button')).toHaveAttribute('tabindex', '-1');

    // UX-02: con 3 jugadores, el móvil eliminado ve la barra de espectador entera,
    // dentro de la pantalla y sin solaparse con el HUD.
    await page.locator('#bomb-button').tap();
    await expect(page.getByText('💣 0', { exact: true })).toBeVisible();
    const bar = page.getByText('Eliminado · observando a Beto', { exact: true });
    await expect(bar).toBeVisible({ timeout: 6_000 });
    const change = page.getByRole('button', { name: 'Cambiar jugador', exact: true });
    await expect(change).toBeInViewport({ ratio: 1 });
    const hud = await page.locator('#hud').boundingBox();
    const spec = await page.locator('#spectator').boundingBox();
    expect(hud && spec).toBeTruthy();
    const overlaps =
      hud!.x < spec!.x + spec!.width && spec!.x < hud!.x + hud!.width &&
      hud!.y < spec!.y + spec!.height && spec!.y < hud!.y + hud!.height;
    expect(overlaps).toBe(false);
    expect(spec!.x + spec!.width).toBeLessThanOrEqual(375);

    await bombAndStay(beto);
    await expectWinner([page, beto, caro], 'Caro');
    await leaveAll([beto, caro]);
    await page.getByRole('button', { name: 'Salir', exact: true }).click();
  });
});
