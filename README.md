# Armazém — Gestão de estoque

Aplicação web em Java 17, Spring Boot, Thymeleaf e H2. A estrutura Java usa arquitetura hexagonal, orientação a objetos e inversão de dependência (DIP).

## Camadas

- `domain`: regras e objetos de negócio sem dependência de Spring ou JPA.
- `application.port.in`: contratos dos casos de uso disponíveis para os adaptadores de entrada.
- `application.port.out`: contratos de persistência e transação exigidos pelos casos de uso.
- `application.service`: orquestração de casos de uso, dependente de abstrações.
- `adapter.in.web`: formulários, endpoints e modelos de apresentação.
- `adapter.out.persistence`: Spring Data/JPA, mapeadores e implementação da transação.
- `application.ApplicationConfiguration`: composição das implementações por injeção de dependência.

## Regras cobertas nesta etapa

- Cadastro com SKU único, unidade, categoria e nível mínimo.
- Entrada e saída com motivo obrigatório, responsável, data/hora, origem/destino e documento.
- Saída não pode exceder o saldo; o saldo e o movimento são gravados na mesma transação.
- Cadastro de funcionários (técnicos) e clientes; itens classificados como peça, ferramenta ou equipamento.
- Atendimento: funcionário + cliente. Retirada baixa o estoque, devolução repõe, uso no cliente baixa só o que está com o técnico. Ferramenta não pode ser marcada como usada. O atendimento só encerra quando nada fica pendente com o funcionário.
- Recebimento por XML da NF-e: fornecedor cadastrado pelo CNPJ, vínculo aprendido "código do fornecedor → item" com conversão de unidade, conferência com exceções (faltou, garantia, NF errada), entrada só do que chegou e custo médio atualizado. O XML original fica guardado.
- Pendências com fornecedor: abertas na conferência ou ao enviar um item do estoque para garantia; a reposição que chega numa NF posterior é ligada à pendência. Encerramento por crédito ou cancelamento sempre com justificativa.
- Fotos de itens, recebimentos e devoluções (JPEG, PNG ou WebP, até 10 MB, formato conferido pelo conteúdo). Arquivos na pasta `ARQUIVOS_DIR` (padrão `./arquivos`), que deve entrar no backup junto com o banco.
- O domínio é independente de JPA; os adaptadores convertem entre objetos de persistência e objetos de domínio.

## Limites atuais

Esta refatoração estrutura a base para os casos de uso definidos em [ARQUITETURA.md](ARQUITETURA.md), mas ainda não implementa multi-depósito, reservas, transferência, inventário, custeio, autenticação ou integração com compras/vendas. O saldo ainda é global por produto; migrá-lo para posições por depósito requer migração de banco planejada antes de ativar esses fluxos.

## Executar

Requer JDK 17+, Maven 3.9+ e PostgreSQL. Crie o banco uma vez (`CREATE DATABASE estoque;`) e informe a conexão por variáveis de ambiente:

- `DB_URL` (padrão `jdbc:postgresql://localhost:5432/estoque`)
- `DB_USER` (padrão `postgres`)
- `DB_PASSWORD`

Depois `mvn spring-boot:run` e acesse http://localhost:8081. As tabelas são criadas pelo Flyway (`src/main/resources/db/migration`); mudanças futuras de esquema entram como novos arquivos `V2__...sql`, nunca editando os já aplicados.

Páginas: Painel, Atendimentos, Estoque, Movimentações, Funcionários e Clientes. No celular, a navegação fica na barra inferior e as tabelas viram cartões.

API: `GET /api/produtos`, `GET /api/movimentos` e `GET /api/atendimentos`.

## Testes E2E com Playwright

Instale as dependências e o navegador uma vez:

```powershell
npm install
npx playwright install chromium
```

Execute os testes autenticados informando um usuário do sistema:

```powershell
$env:E2E_LOGIN = 'seu-login'
$env:E2E_PASSWORD = 'sua-senha'
npm run test:e2e
```

Para abrir o modo visual/interativo: `npm run test:e2e:ui`. Em caso de falha, o relatório fica em `playwright-report` e pode ser aberto com `npm run test:e2e:report`.
