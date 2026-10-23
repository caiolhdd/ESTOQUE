# Arquitetura funcional — Armazém

## Direção do domínio

O sistema passa a tratar **estoque como posição de uma unidade de produto em um endereço de um depósito**, com lote/série e situação. `Produto.estoqueAtual` deixa de ser a fonte de verdade. O saldo passa a ser reconstruível a partir do livro imutável de lançamentos; uma projeção de saldo é mantida para consulta e atualizada na mesma transação.

O fluxo central fica assim:

```text
Comando de negócio → validação/autorização → operação de estoque
                                      ├─ lançamentos imutáveis (auditoria)
                                      ├─ saldos por depósito/endereço/lote
                                      ├─ reservas e trânsito, quando aplicável
                                      └─ avaliação de custo
```

Toda operação tem identidade própria, motivo, autor, horário do servidor, origem e referência externa opcional. Linhas de auditoria nunca são editadas nem apagadas; correção é feita por estorno referenciado e novo lançamento. Os dados do movimento não são recebidos como uma entidade JPA livre do formulário: cada caso de uso recebe um comando validado e executa as alterações dentro de uma transação.

## Contextos e responsabilidades

| Contexto | Responsabilidade | Conceitos principais |
|---|---|---|
| Catálogo | Identidade e características do item | Produto, SKU, código de barras, categoria, unidade, conversões, política de rastreio, fornecedores |
| Armazém | Geografia e propriedade física | Depósito/filial, endereço (zona, corredor, estante, prateleira, posição), capacidade e status |
| Estoque | Quantidade física e disponibilidade | Saldo, reserva, bloqueio, trânsito, lote/série, validade |
| Operações | Aplicar fatos de estoque de maneira consistente | Recebimento, expedição, devolução, perda, ajuste, transferência, estorno |
| Custeio | Valorizar quantidades e movimentações | Método de custeio, camadas FIFO ou custo médio móvel, custo de entrada e saída |
| Inventário | Comparar contagem física com saldo registrado | Plano de contagem, sessão, contagem, divergência, aprovação, ajuste |
| Suprimentos e vendas | Receber documentos e ordens de outros sistemas | Pedido de compra, recebimento, pedido de venda, reserva, expedição, idempotência |
| Acesso | Autorizar operações e preservar autoria | Usuário, papel, permissão, registro de auditoria |
| Consultas | Responder perguntas operacionais e financeiras | Posição, reposição, curva ABC, giro, estoque parado, valorização |

Os contextos podem começar como módulos do mesmo aplicativo Spring Boot. Não há benefício em separar serviços distribuídos antes de existirem equipes, carga ou necessidade de implantação independente; transações locais tornam estoque e transferência mais seguros nesta fase.

## Modelo de domínio proposto

- `Product`: SKU normalizado e único, nome, categoria, unidade base, códigos de barras, política de lote/série/validade, limites mínimo e máximo, ponto de pedido, lead time padrão e estado ativo.
- `SupplierProduct`: relação muitos-para-muitos produto/fornecedor; código do fornecedor, última compra, prazo e custo cotado. O custo cotado não substitui custo contábil do estoque.
- `Warehouse`: depósito ou filial; proprietário/empresa, fuso horário operacional, estado ativo.
- `BinLocation`: endereço físico dentro de um depósito. Um saldo nunca pode estar em endereço de outro depósito.
- `StockPosition`: projeção concorrente por produto + depósito + endereço + lote/série + estado. Quantidade física, reservada e bloqueada são separadas. Atualização usa bloqueio otimista ou pessimista para impedir corrida entre saídas simultâneas.
- `StockReservation`: quantidade reservada por linha de pedido, produto e depósito; ciclo aberta, atendida, cancelada/expirada. Reserva não é saída física.
- `StockMovement`: cabeçalho imutável com ID, tipo, motivo obrigatório, autor, instante, documento/referência externa, observação e chave de idempotência.
- `StockPosting`: linha imutável debitando/creditando posição; quantidade, unidade, depósito/endereço/lote, custo unitário e referência ao lançamento compensado, se estorno.
- `Transfer`: operação e estado própria, com depósito origem/destino, linhas e datas de despacho/recebimento. Despacho reduz disponível na origem e cria saldo em trânsito; recebimento retira do trânsito e põe no endereço de destino. Ambos são etapas da mesma transferência, nunca duas operações sem vínculo.
- `InventoryCount` / `CountLine`: escopo e instante da contagem, saldo esperado congelado, quantidade contada, diferença, motivo e usuário. Ajuste requer aprovação conforme política e gera lançamento vinculado à linha contada.
- `CostLayer` / `InventoryValuation`: camadas FIFO ou custo médio móvel e histórico de valorização. O método é política da empresa e não pode mudar silenciosamente após o primeiro lançamento valorizado.
- `AuditEvent`: ator, ação, entidade, instante, correlação e origem técnica para tentativas/decisões relevantes; separado do livro quantitativo de lançamentos.

### Definições de saldo

- **Físico disponível para reserva/venda** = físico − reservado − bloqueado.
- **Em trânsito** é propriedade do estoque e valorizado, mas não está disponível em nenhum depósito até o recebimento.
- **Reservado** continua fisicamente no endereço; uma expedição converte reserva em saída física sem debitar duas vezes.
- Posição e relatórios aceitam filtro por empresa, depósito/filial, endereço, produto, lote, estado e instante de referência.

### Método de custeio inicial

Assumir **custo médio móvel ponderado** para a primeira empresa, por ser o caminho operacional mais simples para começar e manter consistente. Cada recebimento atualiza custo médio; cada saída leva o custo vigente no instante do lançamento. FIFO permanece uma política alternativa que precisa ser escolhida antes de produção e exige camadas de custo. O método e a moeda são configurados por empresa e ficam imutáveis após o primeiro movimento; alteração futura exige processo de reavaliação aprovado e auditado. Preço de venda é cadastro comercial separado; margem é calculada usando preço e custo na mesma moeda e data.

## Tipos e motivos de operação

`MovementType` descreve o efeito quantitativo: `RECEIPT`, `ISSUE`, `TRANSFER_DISPATCH`, `TRANSFER_RECEIPT`, `RESERVATION`, `RESERVATION_RELEASE`, `ADJUSTMENT`, `RETURN`, `BLOCK`, `UNBLOCK`, `REVERSAL`.

`MovementReason` explica o contexto e é obrigatório: compra/recebimento de fornecedor, venda/expedição, devolução de cliente, devolução a fornecedor, perda/quebra, vencimento, furto, transferência, ajuste de inventário, correção autorizada. Tipo e motivo são combinados por regra; por exemplo, uma saída por venda não pode ser gravada como ajuste manual para contornar autorização.

O livro registra linhas de débito/crédito equilibradas por operação. Transferência interna e reclassificação entre endereços preservam a quantidade total; uma perda ou saída externa reduz o ativo; recebimento aumenta. Estorno referencia o lançamento original, tem motivo e permissão próprios e nunca apaga a história anterior.

## Casos de uso e transações

1. **Cadastrar produto e fornecedores** — validar SKU/barcode únicos, unidade base e rastreabilidade requerida; associar vários fornecedores e parâmetros de reposição.
2. **Receber compra** — receber referência externa idempotente; validar depósito, endereço, quantidades e lote/validade; gravar recebimento, custo, saldo e auditoria juntos. Divergência da nota fica registrada como exceção, não altera quantidade silenciosamente.
3. **Reservar pedido** — verificar saldo disponível e política de alocação; criar reserva por linha e depósito atomicamente. Repetir o mesmo evento de venda não duplica reserva.
4. **Liberar/cancelar reserva** — liberar apenas o remanescente não expedido; manter vínculo com pedido e ator.
5. **Expedir pedido** — consumir reserva e reduzir saldo físico em uma transação; selecionar lotes por FEFO para itens com validade ou FIFO conforme regra definida; gravar custo de saída.
6. **Transferir entre depósitos** — criar operação e linhas; despacho transforma posição na origem em trânsito; recebimento transforma trânsito em posição de destino. Reenvio do mesmo comando é idempotente. Cancelamento antes do despacho libera; depois do despacho só uma devolução de trânsito pode compensar.
7. **Devolver** — exigir referência à venda/compra quando disponível; registrar condição (disponível, quarentena, avariado) e origem do lote/série; não devolver automaticamente a saldo vendável.
8. **Contagem cíclica** — congelar saldo esperado na abertura, registrar contagem por localização/lote sem expor o esperado ao contador se houver contagem cega, calcular diferença, solicitar motivo, aprovar conforme alçada e criar lançamento de ajuste vinculado.
9. **Registrar perda ou ajuste** — motivo específico e justificativa obrigatória; política de aprovação por limite monetário/quantidade; preservar usuário solicitante e aprovador distintos quando exigido.
10. **Consultar posição** — exibir físico, reservado, bloqueado, disponível e trânsito por depósito/endereço/lote; permitir histórico até data e reconstrução do saldo.
11. **Planejar reposição** — comparar disponível + recebimentos confirmados − demanda/reservas com mínimo, máximo e ponto de pedido; mostrar fornecedor sugerido e lead time, sem gerar compra silenciosamente.
12. **Analisar estoque** — curva ABC por valor/consumo, giro por período, dias sem movimento, dias de cobertura, custo e valor por método e data de referência.

## Integrações de compras e vendas

Compras e vendas são sistemas de origem, não formulários paralelos para o operador duplicar baixa/entrada. O estoque expõe comandos/API para eventos de recebimento, reserva, cancelamento, expedição e devolução. Cada evento externo precisa de `sourceSystem + externalId` único, validação de versão/estado e idempotência. Respostas são confirmadas só depois da transação; para integrações assíncronas usar outbox e retentativa observável. Até existir sistema de compras/vendas conectado, a tela oferece operações manuais autorizadas identificadas como manuais; a integração não deve ser apresentada como automática.

## Permissões e segregação

Permissões por ação: `PRODUCT_MANAGE`, `RECEIPT_REGISTER`, `ISSUE_REGISTER`, `RESERVATION_MANAGE`, `TRANSFER_DISPATCH`, `TRANSFER_RECEIVE`, `COUNT_REGISTER`, `ADJUSTMENT_REQUEST`, `ADJUSTMENT_APPROVE`, `COST_VIEW`, `REPORT_VIEW`, `USER_ADMIN`. Ajuste acima de limite e aprovação da própria solicitação são negados pela política. O usuário não é um texto livre: vem da sessão autenticada e aparece automaticamente no log. As rotas web e API passam pela mesma autorização de aplicação.

## Relatórios e respostas

| Pergunta | Fonte e regra |
|---|---|
| Quanto há em cada filial/endereço? | Projeção `StockPosition`, reconciliável com os lançamentos |
| Quanto está disponível, reservado ou em trânsito? | físico − reservas − bloqueios; trânsito em posições do tipo trânsito |
| Qual lote/série e validade? | posição rastreada por lote/série, com FEFO e alertas de vencimento |
| Qual custo e valor total? | camadas de custo ou média móvel por empresa/moeda/data; custo aplicado a cada saída |
| O que comprar e quando? | ponto de pedido, mínimo/máximo, demanda, reservas e lead time de fornecedores |
| O que está parado? | dias desde última movimentação relevante; parâmetros de período visíveis no relatório |
| Houve divergência/perda? | linhas de inventário, motivo, aprovação e lançamentos de ajuste/estorno |
| ABC/giro/margem | consultas sobre consumo e custo no período selecionado; fórmula e janela declaradas no relatório |

## Plano de entrega sugerido

## Organização orientada a objetos e DIP

O código Java segue uma arquitetura hexagonal em módulos por responsabilidade. A direção permitida das dependências é para dentro:

```text
adapter.in.web ───────→ application.port.in ───────→ domain
adapter.out.persistence ─→ application.port.out ←── application.service
adapter.configuration ──→ application.service (composition root)
```

| Pacote atual | Papel | Pode depender de |
|---|---|---|
| `domain.catalog`, `domain.inventory` | Entidades/agregados e regras independentes de framework | Java padrão e outros conceitos de domínio |
| `application.port.in` | Contratos dos casos de uso e comandos de entrada | Domínio |
| `application.port.out` | Contratos que a aplicação precisa para persistir e controlar transação | Domínio e tipos padrão Java |
| `application.service` | Orquestra casos de uso sem saber sobre HTTP, banco ou Spring | Portas e domínio |
| `adapter.in.web` | Traduz HTTP/formulários para comandos e domínio para modelos de tela/API | Portas de entrada e DTOs web |
| `adapter.out.persistence` | Implementa repositórios, mapeamento JPA e transação Spring | Portas de saída, domínio, Spring/JPA |
| `application.ApplicationConfiguration` | Monta implementações concretas por injeção de dependência | Serviços, portas e Spring |

### Como o DIP aparece no código

- `RegisterStockMovementService` não importa Spring, Hibernate nem classes do controlador. Recebe `ProductRepositoryPort`, `StockMovementRepositoryPort` e `TransactionBoundary` pelo construtor.
- `ProductPersistenceAdapter` implementa a porta de repositório e traduz entre `ProductJpaEntity` e o agregado `Product`; JPA não é a entidade de negócio.
- `SpringTransactionBoundary` implementa a abstração de transação usando `TransactionTemplate`. A regra de atomicidade é solicitada pelo caso de uso, sem anotação Spring na camada interna.
- `EstoqueController` converte os campos HTTP para comandos e chama `CreateProductUseCase`, `RegisterStockMovementUseCase` e `GetDashboardUseCase`; não acessa repositório.
- `Product` protege seu próprio saldo: `receive` e `issue` retornam novo estado e a regra de não ficar negativo está no agregado. `StockMovement` é imutável após criado.
- `ApplicationConfiguration` é o ponto de composição: implementações podem ser substituídas sem alterar os casos de uso.

### Próxima evolução preservando as dependências

Adicionar depósitos não deve criar `warehouseId` como campo improvisado no controlador. Introduzir agregados `Warehouse`, `BinLocation`, `StockPosition` e operações dedicadas; acrescentar portas para posições e locks concorrentes; e criar casos de uso `TransferStock`, `ReserveStock`, `ReceivePurchase` e `CountInventory`. Transferência, inventário e custeio devem ter seus próprios comandos, políticas e adaptadores, mantendo as mesmas fronteiras. A camada de persistência atual ainda guarda saldo no cadastro de produto por compatibilidade com o protótipo; essa coluna só deixa de ser fonte de verdade na migração para posições por depósito.

1. **Fundação correta**: migrações de banco, empresa/depósitos/endereço, catálogo, livro imutável, posição e operação atômica; importar saldo atual como saldo inicial com trilha explícita.
2. **Operação diária**: recebimento, saída, transferência em trânsito, reserva/liberação, lote/série/validade e devolução/quarentena.
3. **Controle**: inventário cíclico, ajuste com aprovação, papéis/permissões e reconciliação automática posição × livro.
4. **Financeiro e reposição**: custo médio móvel, valor histórico, fornecedor/lead time, ponto de pedido e alertas mínimo/máximo.
5. **Integrações e análise**: contratos idempotentes de compras/vendas, outbox, ABC, giro, estoque parado, cobertura e margem.

O protótipo atual não cobre esses requisitos ainda. Antes de acrescentar telas ao painel existente, a primeira etapa deve substituir o saldo no produto por posição por depósito e movimento imutável, com migração preservando os dados locais. Autenticação, regras fiscais/contábeis específicas e integração real dependem de configuração da empresa e dos sistemas conectados.

## Recebimento por NF-e, custo, série e fotos (modelo implementado no domínio)

Decisões: XML da NF-e como entrada, fornecedor cadastrado por CNPJ (aceita o CNPJ alfanumérico), conversão de unidade do fornecedor, custo médio móvel, número de série por unidade para itens marcados e fotos em pasta do servidor (banco guarda só os metadados).

```mermaid
classDiagram
  class Supplier { Cnpj cnpj; name }
  class SupplierItem { supplierCode; productId; supplierUnit; factor; toStockQuantity(); toStockUnitCost() }
  class InvoiceData { accessKey; number; series; issuerCnpj; lines }
  class GoodsReceipt { status RASCUNHO|CONFIRMADO; fromInvoice(); map(); serials(); confirm(); learnedLinks() }
  class Line { supplierCode; supplierQuantity; supplierUnitCost; productId; factor; serials }
  class Product { stockOnHand; averageCost; serialized; receive(qty, cost); stockValue() }
  class SerialUnit { serialNumber; status EM_ESTOQUE|COM_TECNICO|NO_CLIENTE|BAIXADO; checkOut(); giveBack(); install() }
  class Photo { owner ITEM|RECEBIMENTO|DEVOLUCAO; storageKey; ImageType; sizeBytes; sha256; primary }
  Supplier "1" --> "*" SupplierItem
  InvoiceData ..> GoodsReceipt : fromInvoice
  GoodsReceipt "1" *-- "*" Line
  Line --> Product
  SupplierItem --> Product
  GoodsReceipt ..> SerialUnit : confirmar cria unidades
  SerialUnit --> Product
  Photo ..> Product
  Photo ..> GoodsReceipt
```

Fluxo do recebimento:

1. O XML é validado e lido (`InvoiceData`); o emitente vira/encontra o `Supplier` pelo CNPJ. O XML original fica guardado (`xmlStorageKey`).
2. `GoodsReceipt.fromInvoice` cria o rascunho e vincula as linhas cujo código do fornecedor já é conhecido (`SupplierItem`).
3. Linhas novas são vinculadas a um item com fator de conversão (`map`); itens com série recebem os números (`serials`).
4. `confirm` valida tudo e, numa transação: entrada no estoque por linha com custo (`Product.receive(qty, custo)` recalcula o custo médio), um `StockMovement` COMPRA com documento "NF n/série", uma `SerialUnit` por número de série e grava os vínculos aprendidos.
5. A mesma NF não entra duas vezes: chave de acesso única.

### Exceções na conferência e pendências com o fornecedor

Cada linha da NF pode ter exceções (`GoodsReceipt.Issue`): **FALTA** (não chegou), **GARANTIA** (chegou com defeito e voltou; informa os números de série das unidades devolvidas) e **ERRO_NF** (a contagem da NF estava errada). Só o recebido entra no estoque: `recebido = quantidade da NF − exceções`. Ao confirmar, cada exceção vira uma `SupplierClaim` (pendência) com quantidade e custo já na unidade do estoque e quem registrou.

Quando a reposição chega numa NF posterior, a linha é marcada com `fulfills(linha, pendência)` e a pendência recebe a chegada (`SupplierClaim.receive`), que guarda o recebimento, a quantidade, as novas séries e quem recebeu. A pendência fecha sozinha quando tudo chega, ou é encerrada com crédito/abatimento ou cancelada, sempre com justificativa. Assim fica registrado o que saiu para garantia, quem enviou e o que voltou no lugar.

`SerialUnit` ganhou o estado `EM_GARANTIA` (`sendToWarranty`, `backFromWarranty`, `receivedDefective`) e a correção do número (`correctSerial`). Itens de qualquer tipo, inclusive peças, podem ser controlados por série (`Product.withSerialControl`).

## Dependências e interfaces

```mermaid
flowchart LR
  subgraph adapter.in [Adaptadores de entrada]
    WEB[Controllers / Thymeleaf]
  end
  subgraph application [Aplicação]
    IN[[Portas de entrada<br/>DispatchTechnicianUseCase, FieldServiceUseCase,<br/>RegisterStockMovementUseCase, ...]]
    SVC[Serviços]
    LEDGER[[StockLedger]]
    OUT[[Portas de saída<br/>*RepositoryPort, TransactionBoundary]]
  end
  subgraph domain [Domínio]
    D[Product, ServiceCall, GoodsReceipt,<br/>SupplierClaim, SerialUnit, Photo]
  end
  subgraph adapter.out [Adaptadores de saída]
    JPA[JPA / PostgreSQL]
  end
  WEB --> IN
  SVC -. implementa .-> IN
  SVC --> LEDGER
  SVC --> OUT
  SVC --> D
  LEDGER --> OUT
  JPA -. implementa .-> OUT
  JPA --> D
```

Regras (verificadas por `ArchitectureTest`):

- **Domínio** não importa Spring, JPA, aplicação nem adaptadores. Regras de negócio ficam nos agregados e são testáveis sem banco.
- **Aplicação** depende só de interfaces: portas de saída para persistência e transação, e `StockLedger` para mexer no saldo. Somente `ApplicationConfiguration` (raiz de composição) conhece as implementações e o Spring.
- **Casos de uso não chamam casos de uso.** O que vários fluxos compartilham vira uma abstração da aplicação. Por exemplo, manual, atendimento e recebimento escrevem no estoque pelo `StockLedger`, a única porta de escrita no saldo.
- **Portas de entrada pequenas (segregação de interfaces).** Quem só despacha técnicos depende de `DispatchTechnicianUseCase`, não do serviço inteiro. Uma implementação pode atender várias portas.
- **Adaptadores** traduzem entre o mundo externo e o domínio: entidades JPA nunca saem do pacote de persistência, e o controller monta modelos de tela próprios.

Portas do recebimento, todas com implementação: `InvoiceReaderPort` (leitura do XML com DTD e entidades externas proibidas), `FileStoragePort` (pasta do servidor, chaves geradas pelo sistema e bloqueio de caminhos fora da pasta), `SupplierRepositoryPort`, `SupplierItemRepositoryPort`, `GoodsReceiptRepositoryPort`, `SupplierClaimRepositoryPort` e `PhotoRepositoryPort`. Ainda sem implementação: `SerialUnitRepositoryPort`, que entra junto com o fluxo de número de série.
