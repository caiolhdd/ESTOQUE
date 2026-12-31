# Armazém: inventory management

[![CI](https://github.com/caiolhdd/ESTOQUE/actions/workflows/ci.yml/badge.svg)](https://github.com/caiolhdd/ESTOQUE/actions/workflows/ci.yml)

Web application for inventory control: product records, stock in and out with a reason and a person responsible, a balance updated in the same transaction, and low-stock alerts. The interface and the code use Portuguese names.

**Java 17 · Spring Boot 3 · PostgreSQL · Flyway · Thymeleaf · JUnit 5 · Testcontainers · GitHub Actions**

## Architecture

Hexagonal architecture (ports and adapters): the domain knows nothing about Spring or JPA, and the use cases depend only on interfaces.

```mermaid
flowchart LR
  web["adapter.in.web<br/>controller and views"] --> in["port.in<br/>use cases"]
  in --> service["application.service"]
  service --> domain["domain<br/>Product, StockMovement"]
  service --> out["port.out<br/>repositories and transaction"]
  persistence["adapter.out.persistence<br/>JPA + PostgreSQL"] --> out
```

| Layer | Responsibility |
|---|---|
| `domain` | Pure business rules: the balance is never negative, the reason matches the movement type, movements are immutable |
| `application.port.in` / `service` | Use cases: register a product, record a movement, build the dashboard |
| `application.port.out` | Persistence and transaction contracts the application requires |
| `adapter.in.web` | Forms, endpoints and presentation models |
| `adapter.out.persistence` | Spring Data JPA, mapping and the transaction implementation |

## Technical decisions

- **Balance and movement in the same transaction**, with the transaction exposed as a port (`TransactionBoundary`) so the use case doesn't depend on Spring.
- **The product row is locked during a withdrawal** (`SELECT … FOR UPDATE`). Without the lock, simultaneous withdrawals read the same balance: in a test with 20 parallel withdrawals and only 5 units in stock, all of them were accepted. With it, only 5 go through and the balance ends at zero. The test is in `EstoquePostgresIntegrationTest`.
- **Schema versioned with Flyway** (`db/migration`). Hibernate only validates the entities against the database and never changes the schema.
- **Rules in the database too**: unique SKU regardless of case, non-negative balance and quantity, and a valid movement type.
- **Immutable movements**: a correction is a new entry, never an edit to the history.

## Run

You need JDK 17+, Maven 3.9+ and Docker.

```bash
mvn spring-boot:run
```

`compose.yaml` starts PostgreSQL automatically. The application runs at http://localhost:8081.

To use another database, set `ESTOQUE_DB_URL`, `ESTOQUE_DB_USER` and `ESTOQUE_DB_PASSWORD`.

API: `GET /api/produtos` (products) and `GET /api/movimentos` (movements).

## Tests

```bash
mvn verify
```

- **Domain:** rules for balance, quantity and the combination of type and reason.
- **Use case:** tested with in-memory adapters, without Spring or a database.
- **Integration:** the whole application against a real PostgreSQL (Testcontainers), including concurrent withdrawals.

GitHub Actions runs everything on every push.

## Next steps

The full design, with multiple warehouses, reservations, transfers, cycle counts, costing and permissions, is in [ARQUITETURA.md](ARQUITETURA.md) (in Portuguese). Today the balance is per product; moving to a balance per warehouse is the next step.
