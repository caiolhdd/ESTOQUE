const { test, expect } = require('@playwright/test');

const login = process.env.E2E_LOGIN;
const password = process.env.E2E_PASSWORD;

test.beforeEach(async ({ page }) => {
  test.skip(!login || !password, 'Defina E2E_LOGIN e E2E_PASSWORD para executar os testes autenticados.');

  await page.goto('/login');
  await page.locator('#login').fill(login);
  await page.locator('#senha').fill(password);
  await page.getByRole('button', { name: 'Entrar' }).click();
  await expect(page).not.toHaveURL(/\/login$/);
});

test('estoque exibe ação para ajustar saldo', async ({ page }) => {
  await page.goto('/estoque');

  await expect(page.getByRole('heading', { name: 'Estoque' })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Ajustar saldo' }).first()).toBeVisible();
});

test('detalhe do item exibe edição, modelos e ajuste de saldo', async ({ page }) => {
  await page.goto('/estoque');
  await page.getByRole('link', { name: 'Ajustar saldo' }).first().click();

  await expect(page.getByRole('button', { name: 'Editar cadastro' })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Gerenciar modelos' })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Ajustar saldo' })).toBeVisible();
});

test('formulário de ajuste separa modelo, data e hora', async ({ page }) => {
  await page.goto('/estoque');
  await page.getByRole('link', { name: 'Ajustar saldo' }).first().click();
  await page.getByRole('button', { name: 'Ajustar saldo' }).click();

  await expect(page.getByRole('heading', { name: 'Ajustar saldo' })).toBeVisible();
  await expect(page.locator('input[name="saldoDesejado"]')).toBeVisible();
  await expect(page.locator('input[name="data"]')).toBeVisible();
  await expect(page.locator('input[name="hora"]')).toBeVisible();
  await expect(page.locator('input[name="data"]')).toHaveValue(/^\d{4}-\d{2}-\d{2}$/);
  await expect(page.locator('input[name="hora"]')).toHaveValue(/^\d{2}:\d{2}$/);
  await expect(page.locator('input[name="responsavel"]')).toBeVisible();
});

test('movimentações exibem contexto completo do movimento', async ({ page }) => {
  await page.goto('/movimentos');

  const tabela = page.locator('#tabela-movimentos');
  for (const coluna of ['Item', 'Modelo', 'Data', 'Hora', 'Operação', 'Motivo', 'Quantidade', 'Origem / destino', 'Técnico', 'Responsável', 'Documento', 'Observação', 'Ações']) {
    await expect(tabela.getByRole('columnheader', { name: coluna })).toBeVisible();
  }
});

test('uploads usam dropzone e permitem remover arquivo antes do envio', async ({ page }) => {
  await page.goto('/atendimentos');
  await page.getByRole('button', { name: 'Registrar saída' }).click();

  const dropzone = page.locator('#dispatch-rows [data-dropzone]').first();
  const input = dropzone.locator('input[type="file"]');
  await expect(dropzone).toBeVisible();
  await input.setInputFiles({ name: 'estado-saida.png', mimeType: 'image/png', buffer: Buffer.from('foto') });
  await expect(dropzone.locator('.dropzone-file')).toHaveCount(1);
  await dropzone.getByRole('button', { name: /Remover estado-saida.png/ }).click();
  await expect(dropzone.locator('.dropzone-file')).toHaveCount(0);

  await page.goto('/recebimentos');
  await page.getByRole('button', { name: 'Importar XML' }).click();
  await expect(page.locator('#dlg-xml [data-dropzone]')).toBeVisible();
  await expect(page.locator('input[type="file"]')).toHaveCount(1);
  await expect(page.locator('input[type="file"]').evaluateAll(inputs => inputs.every(input => input.closest('[data-dropzone]')))).resolves.toBeTruthy();
});

test('modelos exibem dropzone para foto padrão', async ({ page }) => {
  await page.goto('/estoque');
  await page.getByRole('link', { name: 'Ajustar saldo' }).first().click();
  await page.getByRole('link', { name: 'Gerenciar modelos' }).click();

  const formularios = page.locator('.modelo-foto-form');
  if (await formularios.count()) {
    await expect(formularios.first().locator('[data-dropzone]')).toBeVisible();
    await expect(formularios.first().locator('input[type="file"]')).toBeHidden();
    await expect(formularios.first().locator('[data-dropzone-trigger]')).toBeVisible();
  } else {
    await expect(page.getByText('Nenhum modelo cadastrado.')).toBeVisible();
  }
});

test('alterações não salvas usam Alert Dialog da aplicação', async ({ page }) => {
  await page.goto('/estoque');
  await page.getByRole('link', { name: 'Ajustar saldo' }).first().click();
  await page.getByRole('button', { name: 'Editar cadastro' }).click();
  await page.locator('#dlg-editar-item input[name="nome"]').fill('Nome temporário');
  await page.locator('#dlg-editar-item').getByRole('button', { name: 'Cancelar' }).click();

  await page.getByRole('link', { name: 'Gerenciar modelos' }).click();
  await expect(page.getByRole('heading', { name: 'Alterações não salvas' })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Sair sem salvar' })).toBeVisible();
  await page.getByRole('button', { name: 'Continuar editando' }).click();
  await expect(page).toHaveURL(/\/estoque\/\d+$/);

  await page.getByRole('link', { name: 'Gerenciar modelos' }).click();
  await page.getByRole('button', { name: 'Sair sem salvar' }).click();
  await expect(page).toHaveURL(/\/estoque\/\d+\/modelos$/);
});
