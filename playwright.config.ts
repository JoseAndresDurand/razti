import { defineConfig, devices } from '@playwright/test';

// T36: solo Chromium; servidor de release propio en 127.0.0.1:3100 (no choca con
// el `clojure -M:dev` del líder en el 3000); un worker porque el servidor admite
// 3 salas a la vez. El gate `e2e` corre después de `build` (main.js de release).
const PORT = 3100;
const BASE = `http://127.0.0.1:${PORT}`;

export default defineConfig({
  testDir: 'e2e',
  workers: 1,
  fullyParallel: false,
  forbidOnly: !!process.env.CI,
  retries: 0,
  timeout: 60_000,
  reporter: [['list']],
  use: {
    baseURL: BASE,
    trace: 'retain-on-failure',
  },
  projects: [
    {
      name: 'desktop',
      use: { ...devices['Desktop Chrome'], viewport: { width: 1280, height: 720 } },
      grepInvert: /@mobile/,
    },
    {
      name: 'mobile',
      use: { ...devices['Pixel 7'] },
      grep: /@mobile/,
    },
  ],
  webServer: {
    command: 'clojure -M:run',
    url: `${BASE}/health`,
    env: { RAZTI_PORT: String(PORT), RAZTI_HOST: '127.0.0.1' },
    reuseExistingServer: !process.env.CI,
    timeout: 120_000,
    stdout: 'ignore',
    stderr: 'pipe',
  },
});
