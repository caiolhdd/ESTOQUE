const { expect } = require('@playwright/test');
const cfg = require('../config.json');

async function entrar(page) {
  await page.goto('/login');
  await page.fill('[name=login]', cfg.login);
  await page.fill('[name=senha]', cfg.senha);
  await Promise.all([page.waitForURL(u => !u.pathname.startsWith('/login')), page.click('button[type=submit]')]);
}

/** Escolhe num <select> (inclusive os escondidos atrás da lista pesquisável) por texto ou valor. */
async function escolher(scope, seletor, texto) {
  const ok = await scope.locator(seletor).first().evaluate((s, t) => {
    const o = [...s.options].find(o => o.value === t || o.text.trim() === t || o.text.includes(t));
    if (!o) return false;
    if (s.multiple) o.selected = true; else s.value = o.value;
    s.dispatchEvent(new Event('change', { bubbles: true }));
    return true;
  }, texto);
  expect(ok, `opção "${texto}" em ${seletor}`).toBeTruthy();
}

/** Depois de salvar: precisa aparecer aviso de sucesso e nenhum erro. */
async function sucesso(page, trecho) {
  await expect(page.locator('.flash.error')).toHaveCount(0);
  const ok = page.locator('.flash.ok');
  await expect(ok).toBeVisible();
  if (trecho) await expect(ok).toContainText(trecho);
}

/** A página não pode rolar para os lados (problema típico no celular). */
async function semRolagemLateral(page) {
  const sobra = await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth);
  expect(sobra, 'largura extra da página (px)').toBeLessThanOrEqual(1);
}

module.exports = { entrar, escolher, sucesso, semRolagemLateral };
