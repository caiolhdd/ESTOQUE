// Fluxos completos no PC, em ordem: cada passo usa o que o anterior criou. Os nomes levam um sufixo por execução.
const { test, expect } = require('@playwright/test');
const { entrar, escolher, sucesso } = require('./ajuda');

const n = Date.now().toString().slice(-6);
const TEC = `Tec E2E ${n}`, EST = `Est E2E ${n}`, CLI = `Cliente E2E ${n}`;
const PECA = `Cabo E2E ${n}`, PECA2 = `Conector E2E ${n}`, SERIE = `Leitor E2E ${n}`;
const series = [1, 2, 3].map(i => `SN${n}${i}`);
let idPeca, idSerie, idTec;

test.describe.configure({ mode: 'serial' });
test.skip(({ browserName }, info) => test.info().project.name !== 'pc', 'fluxos só no PC; o celular confere as telas');
test.beforeEach(async ({ page }) => { await entrar(page); });

test('cadastra técnico, pessoa do estoque e cliente', async ({ page }) => {
  await page.goto('/funcionarios');
  await page.click('[data-open="dlg-func"]');
  await page.fill('#dlg-func [name=nome]', TEC);
  await page.click('#dlg-func button[type=submit]');
  await sucesso(page, 'cadastrado');
  await page.click('[data-open="dlg-func"]');
  await page.fill('#dlg-func [name=nome]', EST);
  await page.uncheck('#dlg-func [name=tecnico]');
  await page.click('#dlg-func button[type=submit]');
  await sucesso(page);
  await expect(page.locator('.card', { hasText: EST })).toContainText('Estoque');
  idTec = (await page.locator(`a:text-is("${TEC}")`).getAttribute('href')).split('/').pop();

  await page.goto('/clientes');
  await page.click('[data-open="dlg-cli"]');
  await page.fill('#dlg-cli [name=nome]', CLI);
  await page.click('#dlg-cli button[type=submit]');
  await sucesso(page);
});

test('cadastros: fabricante, categoria, motivo e fornecedor', async ({ page }) => {
  await page.goto('/fabricantes');
  await page.fill('[name=nome]', `Marca ${n}`); await page.click('button:has-text("Cadastrar fabricante")'); await sucesso(page);
  await expect(page.locator('td', { hasText: `MARCA ${n}` })).toBeVisible();
  await page.fill('[name=nome]', `marca ${n}`); await page.click('button:has-text("Cadastrar fabricante")');
  await expect(page.locator('.flash.error')).toContainText('Já existe');

  await page.goto('/categorias');
  await page.fill('form[action="/categorias"] [name=nome]', `Cat ${n}`); await page.click('button:has-text("Cadastrar categoria")'); await sucesso(page);

  await page.goto('/motivos');
  await page.fill('[data-motivo-form] [name=nome]', `Brinde ${n}`);
  await page.selectOption('[data-motivo-form] [name=tipo]', 'SAIDA');
  await page.selectOption('[data-motivo-form] [name=base]', 'PERDA');
  await page.click('button:has-text("Cadastrar motivo")'); await sucesso(page);

  await page.goto('/fornecedores');
  await page.click('summary:has-text("Novo fornecedor")');
  await page.fill('[name=cnpj]', '11.222.333/0001-81'); await page.fill('form[action="/fornecedores"] [name=nome]', `Fornecedor ${n}`);
  await page.click('button:has-text("Cadastrar fornecedor")');
  // Numa segunda execução o CNPJ já existe: as duas respostas são válidas, desde que haja aviso.
  await expect(page.locator('.flash')).toBeVisible();
});

test('novo item numa tela só: comum com quantidade e com nº de série', async ({ page }) => {
  await page.goto('/produtos/novo');
  await page.fill('[name=nome]', PECA);
  await escolher(page, '#n-cat', '__novo__'); await page.fill('[name=categoria]', `Cat ${n}`);
  await page.fill('[name=quantidade]', '10');
  await escolher(page, '[name=responsavel]', EST);
  await page.click('button:has-text("Salvar item")');
  await page.waitForURL(/\/estoque\/\d+$/); idPeca = page.url().split('/').pop();
  await sucesso(page);
  await expect(page.locator('.summary')).toContainText('10');
  await expect(page.locator('.page-head')).toContainText('ITEM-');

  await page.goto('/produtos/novo');
  await page.fill('[name=nome]', PECA2); await page.fill('[name=quantidade]', '5'); await escolher(page, '[name=responsavel]', EST);
  await page.click('button:has-text("Salvar item")'); await sucesso(page);

  await page.goto('/produtos/novo');
  await page.selectOption('[name=tipoItem]', 'EQUIPAMENTO');
  await page.fill('[name=nome]', SERIE);
  await page.check('[data-novo-serie]');
  await page.fill('[name=series]', series.join('\n'));
  await expect(page.locator('[name=quantidade]')).toHaveValue('3');
  await escolher(page, '[name=responsavel]', EST);
  await page.click('button:has-text("Salvar item")');
  await page.waitForURL(/\/estoque\/\d+$/); idSerie = page.url().split('/').pop();
  await sucesso(page);
  for (const s of series) await expect(page.locator('#unidades')).toContainText(s);
});

test('cadastro com série repetida não grava nada', async ({ page }) => {
  await page.goto('/produtos/novo');
  await page.fill('[name=nome]', `Repetido ${n}`); await page.check('[data-novo-serie]');
  await page.fill('[name=series]', `X${n}\nX${n}`); await escolher(page, '[name=responsavel]', EST);
  await page.click('button:has-text("Salvar item")');
  await expect(page.locator('.flash.error')).toBeVisible();
  await page.goto('/estoque');
  await expect(page.locator('body')).not.toContainText(`Repetido ${n}`);
});

test('página do item: chegou mais, corrigir saldo, editar cadastro e novo modelo', async ({ page }) => {
  await page.goto(`/estoque/${idPeca}`);
  const box = page.locator('#entrada');
  await escolher(box, '[data-etapa-painel=chegou] [name=motivoId]', 'Compra');
  await box.locator('[data-etapa-painel=chegou] [name=quantidade]').fill('2');
  await escolher(box, '[data-etapa-painel=chegou] [name=responsavel]', EST);
  await box.locator('button:has-text("Registrar entrada")').click();
  await sucesso(page, 'Entrada');
  await expect(page.locator('.summary')).toContainText('12');

  await page.click('[data-ir-etapa=saldo]');
  await expect(box.locator('[data-etapa-painel=saldo]')).toBeVisible();
  await box.locator('[data-etapa-painel=saldo] [name=saldoDesejado]').fill('11');
  await escolher(box, '[data-etapa-painel=saldo] [name=responsavel]', EST);
  await box.locator('button:has-text("Salvar ajuste")').click();
  await sucesso(page);
  await expect(page.locator('.summary')).toContainText('11');

  await page.click('[data-ir-etapa=cadastro]');
  const cad = box.locator('[data-etapa-painel=cadastro]');
  await expect(cad).toBeVisible();
  await cad.locator('[name=nome]').fill(PECA + ' X');
  await cad.locator('button:has-text("Salvar alterações")').click();
  await sucesso(page); await expect(page.locator('h1')).toHaveText(PECA + ' X');

  // Histórico mostra o nome do motivo escolhido.
  await expect(page.locator('body')).toContainText('Compra / chegou do fornecedor');
});

test('item com série: entrada pela página do item com séries', async ({ page }) => {
  await page.goto(`/estoque/${idSerie}`);
  const box = page.locator('#entrada');
  await escolher(box, '[data-etapa-painel=chegou] [name=motivoId]', 'Compra');
  await box.locator('[data-etapa-painel=chegou] [name=series]').fill(`SN${n}4\nSN${n}5`);
  await expect(box.locator('[data-etapa-painel=chegou] [name=quantidade]')).toHaveValue('2');
  await escolher(box, '[data-etapa-painel=chegou] [name=responsavel]', EST);
  await box.locator('button:has-text("Registrar entrada")').click();
  await sucesso(page); await expect(page.locator('#unidades')).toContainText(`SN${n}5`);
});

test('entrega a técnico com 2 itens, comprovante e devolução', async ({ page }) => {
  await page.goto('/posses');
  await page.click('[data-open="dlg-posse"]');
  const dlg = page.locator('#dlg-posse');
  await escolher(dlg, '[name=responsavel]', EST);
  await escolher(dlg, '[name=tecnicoId]', TEC);
  await escolher(dlg, '#posse-rows .item-row:nth-child(1) [name=productIds]', PECA);
  await dlg.locator('#posse-rows .item-row:nth-child(1) [name=quantidades]').fill('2');
  await dlg.locator('button:has-text("Adicionar item")').click();
  await escolher(dlg, '#posse-rows .item-row:nth-child(2) [name=productIds]', PECA2);
  await dlg.locator('button:has-text("Registrar entrega")').click();
  await sucesso(page);
  const card = page.locator('article.line', { hasText: TEC }).first();
  await expect(card).toContainText(`Entregou (estoque): ${EST}`);
  await expect(card).toContainText('Com o técnico');

  const href = await card.locator('a:has-text("Comprovante")').getAttribute('href');
  const comp = await page.context().newPage();
  await comp.goto(href);
  await expect(comp.locator('main')).toContainText(TEC);
  await expect(comp.locator('main')).toContainText(EST);
  await comp.close();

  const devolver = card.locator('tr', { hasText: PECA2 }).locator('form[action$="/devolver"]');
  await devolver.locator('[name=quantidade]').fill('1');
  await escolher(devolver, '[name=responsavel]', EST);
  await devolver.locator('button:has-text("Devolver")').click();
  await sucesso(page);
  await page.locator('article.line', { hasText: TEC }).first().locator('summary:has-text("Histórico")').click();
  await expect(page.locator('article.line', { hasText: TEC }).first()).toContainText('recebeu');
});

test('página do técnico mostra o que está com ele', async ({ page }) => {
  await page.goto(`/funcionarios/${idTec}`);
  await expect(page.locator('h1')).toHaveText(TEC);
  await expect(page.locator('section', { hasText: 'Com ele agora' })).toContainText(PECA);
  await expect(page.locator('section', { hasText: 'Histórico' })).toContainText('Levou');
});

test('saída em lote com destino da lista e motivo cadastrado', async ({ page }) => {
  await page.goto('/movimentos/lote?tipo=SAIDA');
  await escolher(page, '[name=motivoId]', `Brinde ${n}`);
  await escolher(page, '[name=responsavel]', EST);
  await escolher(page, '#l-od', CLI);
  await expect(page.locator('[name=origemDestino]')).toHaveValue(CLI);
  await escolher(page, '[data-lote-linha] [name=produtoId]', PECA2);
  await page.fill('[data-lote-linha] [name=quantidade]', '1');
  await page.click('button:has-text("Registrar saída")');
  await sucesso(page);
  await expect(page.locator('#movs')).toContainText(`Brinde ${n}`);
  // Filtro pelo nome do motivo.
  await page.selectOption('[data-filter-field=motivo]', `Brinde ${n}`);
  await expect(page.locator('#movs tr:visible', { hasText: PECA2 }).first()).toBeVisible();
});

test('movimentação avulsa com outro local digitado', async ({ page }) => {
  await page.goto('/movimentos');
  await page.click('[data-open="dlg-mov"]');
  const dlg = page.locator('#dlg-mov');
  await dlg.locator('[name=type]').selectOption('SAIDA');
  await escolher(dlg, '[name=motivoId]', 'Perda / avaria');
  await escolher(dlg, '[name=productId]', PECA2);
  await dlg.locator('[name=quantity]').fill('1');
  await escolher(dlg, '#m-od', '__novo__');
  await dlg.locator('[name=originDestination]').fill(`Depósito ${n}`);
  await escolher(dlg, '[name=responsible]', EST);
  await dlg.locator('button[type=submit]').click();
  await sucesso(page);
});

test('atendimento: abrir com item, retirada e devolução', async ({ page }) => {
  await page.goto('/atendimentos');
  await page.click('[data-open="dlg-novo"]');
  const dlg = page.locator('#dlg-novo');
  await escolher(dlg, '[name=funcionarioId]', TEC);
  await escolher(dlg, '[name=clienteId]', CLI);
  await escolher(dlg, '[name=tipo]', 'Visita técnica');
  await escolher(dlg, '[name=responsavel]', EST);
  await escolher(dlg, '#dispatch-rows .item-row [name=itemId]', PECA2);
  await dlg.locator('button:has-text("Registrar saída")').click();
  await page.waitForURL(/\/atendimentos\/\d+$/);
  await sucesso(page);
  const id = page.url().split('/').pop();

  await page.goto(`/atendimentos/${id}/retirada`);
  await escolher(page, '[name=productId]', PECA);
  await escolher(page, '[name=responsavel]', EST);
  await page.click('button:has-text("Registrar retirada")');
  await sucesso(page, 'Retirada');

  const linha = page.locator('tr', { hasText: PECA }).first();
  await linha.locator('[name=ocorridoEm]').fill(new Date().toISOString().slice(0, 16));
  await escolher(linha, '[name=responsavel]', EST);
  await linha.locator('button:has-text("Devolver")').click();
  await sucesso(page, 'Devolução');
});

test('outros nomes: busca do Estoque e lista de itens acham pelo apelido', async ({ page }) => {
  await page.goto(`/estoque/${idPeca}`);
  await page.click('[data-ir-etapa=cadastro]');
  const cad = page.locator('[data-etapa-painel=cadastro]');
  await cad.locator('[name=apelidos]').fill(`fiozinho${n}, cabinho${n}, FIOZINHO${n}`);
  await cad.locator('button:has-text("Salvar alterações")').click();
  await sucesso(page);
  await expect(page.locator('.page-head')).toContainText(`Também chamado de: fiozinho${n}, cabinho${n}`);

  await page.goto('/estoque');
  await page.fill('[data-filter="#items"]', `cabinho${n}`);
  await expect(page.locator('#items tr:visible')).toHaveCount(1);
  await expect(page.locator('#items tr:visible')).toContainText(PECA);

  await page.goto('/movimentos/lote?tipo=SAIDA');
  await page.locator('[data-lote-linha] .combo-trigger').click();
  await page.locator('.combo-pop:visible .combo-search').fill(`fiozinho${n}`);
  const opcoes = page.locator('.combo-pop:visible .combo-opt:visible');
  await expect(opcoes).toHaveCount(1);
  await expect(opcoes).toContainText(`também: fiozinho${n}`);
});

test('exporta planilhas do Estoque e das Movimentações', async ({ page }) => {
  for (const [tela, nome, coluna] of [['/estoque', 'estoque-', 'Valor em estoque'], ['/movimentos', 'movimentacoes-', 'Tipo de saída']]) {
    await page.goto(tela);
    const [arquivo] = await Promise.all([page.waitForEvent('download'), page.click('a:has-text("Exportar planilha")')]);
    expect(arquivo.suggestedFilename()).toBe(nome + new Date().toLocaleDateString('sv-SE') + '.csv');
    const texto = require('fs').readFileSync(await arquivo.path(), 'utf8');
    expect(texto.charCodeAt(0), 'BOM para o Excel reconhecer acentos').toBe(0xFEFF);
    expect(texto).toContain(coluna);
    expect(texto).toContain(PECA2);
  }
});
