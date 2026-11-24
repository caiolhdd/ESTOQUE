# Armazém: gestão de estoque

[![CI](https://github.com/caiolhdd/ESTOQUE/actions/workflows/ci.yml/badge.svg)](https://github.com/caiolhdd/ESTOQUE/actions/workflows/ci.yml)

Aplicação web de controle de estoque: cadastro de produtos, entradas e saídas com motivo e responsável, saldo atualizado na mesma transação e alerta de estoque mínimo.

**Java 17 · Spring Boot 3 · PostgreSQL · Flyway · Thymeleaf · JUnit 5 · Testcontainers · GitHub Actions**

## Arquitetura

Arquitetura hexagonal (portas e adaptadores): o domínio não conhece Spring nem JPA, e os casos de uso dependem só de interfaces.

```mermaid
flowchart LR
  web["adapter.in.web<br/>controller e telas"] --> in["port.in<br/>casos de uso"]
  in --> service["application.service"]
  service --> domain["domain<br/>Product, StockMovement"]
  service --> out["port.out<br/>repositórios e transação"]
  persistence["adapter.out.persistence<br/>JPA + PostgreSQL"] --> out
```

| Camada | Responsabilidade |
|---|---|
| `domain` | Regras de negócio puras: saldo nunca negativo, motivo compatível com o tipo, movimento imutável |
| `application.port.in` / `service` | Casos de uso: cadastrar produto, registrar movimento, montar o painel |
| `application.port.out` | Contratos de persistência e de transação que a aplicação exige |
| `adapter.in.web` | Formulários, endpoints e modelos de apresentação |
| `adapter.out.persistence` | Spring Data JPA, mapeamento e implementação da transação |

## Decisões técnicas

- **Saldo e movimento na mesma transação**, com a transação exposta como porta (`TransactionBoundary`) para o caso de uso não depender do Spring.
- **Bloqueio da linha do produto na saída** (`SELECT … FOR UPDATE`). Sem ele, saídas simultâneas liam o mesmo saldo: num teste com 20 saídas paralelas sobre 5 unidades, todas eram aceitas. Com o bloqueio, só 5 passam e o saldo termina em zero. O teste está em `EstoquePostgresIntegrationTest`.
- **Esquema versionado pelo Flyway** (`db/migration`). O Hibernate só valida as entidades contra o banco, nunca altera o esquema sozinho.
- **Regras também no banco**: SKU único sem diferenciar maiúsculas, saldo e quantidade não negativos e tipo de movimento válido.
- **Movimentos imutáveis**: correção é feita por um novo lançamento, nunca editando o histórico.

## Executar

Pré-requisitos: JDK 17+, Maven 3.9+ e Docker.

```bash
mvn spring-boot:run
```

O `compose.yaml` sobe o PostgreSQL automaticamente. A aplicação fica em http://localhost:8081.

Para usar outro banco, informe `ESTOQUE_DB_URL`, `ESTOQUE_DB_USER` e `ESTOQUE_DB_PASSWORD`.

API: `GET /api/produtos` e `GET /api/movimentos`.

## Testes

```bash
mvn verify
```

- **Domínio:** regras de saldo, quantidade e combinação de tipo com motivo.
- **Caso de uso:** testado com adaptadores em memória, sem Spring nem banco.
- **Integração:** a aplicação completa contra um PostgreSQL real (Testcontainers), incluindo a concorrência de saídas.

O GitHub Actions roda tudo a cada push.

## Próximos passos

O desenho completo, com multidepósito, reservas, transferências, inventário cíclico, custeio e permissões, está em [ARQUITETURA.md](ARQUITETURA.md). Hoje o saldo é global por produto; a migração para posições por depósito é a próxima etapa.
