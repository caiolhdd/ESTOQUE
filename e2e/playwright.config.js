// Testes de ponta a ponta contra a cópia de teste (porta 8082, schema "teste"), nunca contra os dados reais.
const { defineConfig, devices } = require('@playwright/test');
const cfg = require('./config.json');

module.exports = defineConfig({
  testDir: './tests',
  workers: 1,
  timeout: 60_000,
  reporter: [['list'], ['html', { open: 'never', outputFolder: 'relatorio' }]],
  use: { baseURL: cfg.baseURL, screenshot: 'only-on-failure', trace: 'retain-on-failure', locale: 'pt-BR' },
  projects: [
    { name: 'pc', use: { ...devices['Desktop Chrome'], viewport: { width: 1366, height: 800 } } },
    { name: 'celular', use: { ...devices['Pixel 7'] }, dependencies: ['pc'] },
  ],
});
