// Abre todas as telas (PC e celular): sem erro do servidor, sem erro de JavaScript e sem rolagem lateral.
const { test, expect } = require('@playwright/test');
const { entrar, semRolagemLateral } = require('./ajuda');

const telas = ['/', '/estoque', '/produtos/novo', '/movimentos', '/movimentos/lote?tipo=SAIDA', '/movimentos/lote?tipo=ENTRADA', '/posses', '/atendimentos',
  '/funcionarios', '/clientes', '/fornecedores', '/fabricantes', '/categorias', '/motivos', '/tipos-atendimento', '/recebimentos', '/pendencias', '/usuarios', '/auditoria', '/minha-senha'];

test.beforeEach(async ({ page }) => { await entrar(page); });

for (const url of telas) {
  test(`abre ${url}`, async ({ page }) => {
    const errosJs = [];
    page.on('pageerror', e => errosJs.push(e.message));
    const r = await page.goto(url);
    expect(r.status(), 'status HTTP').toBe(200);
    await expect(page.locator('body')).not.toContainText(/Whitelabel|Exception|Internal Server Error/);
    await expect(page.locator('h1').first()).toBeVisible();
    expect(errosJs, 'erros de JavaScript').toEqual([]);
    await semRolagemLateral(page);
  });
}

test('itens, entregas e técnicos criados pelo fluxo abrem sem erro', async ({ page }) => {
  for (const lista of ['/estoque', '/funcionarios']) {
    await page.goto(lista);
    const links = await page.locator(lista === '/estoque' ? 'a[href^="/estoque/"]' : 'a[href^="/funcionarios/"]').evaluateAll(as => [...new Set(as.map(a => a.getAttribute('href')).filter(h => /\/\d+$/.test(h)))].slice(0, 5));
    for (const href of links) {
      const r = await page.goto(href);
      expect(r.status(), href).toBe(200);
      await expect(page.locator('body')).not.toContainText(/Whitelabel|Exception/);
      await semRolagemLateral(page);
    }
  }
  await page.goto('/posses');
  const comp = await page.locator('a[href$="/comprovante"]').first().getAttribute('href').catch(() => null);
  if (comp) { const r = await page.goto(comp); expect(r.status()).toBe(200); await expect(page.locator('h1')).toContainText('Comprovante'); }
});
