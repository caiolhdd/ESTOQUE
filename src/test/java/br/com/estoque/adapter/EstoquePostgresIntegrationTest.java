package br.com.estoque.adapter;

import br.com.estoque.application.port.in.CreateProductUseCase;
import br.com.estoque.application.port.in.GetDashboardUseCase;
import br.com.estoque.application.port.in.RegisterStockMovementUseCase;
import br.com.estoque.domain.catalog.DuplicateSkuException;
import br.com.estoque.domain.catalog.InsufficientStockException;
import br.com.estoque.domain.catalog.Product;
import br.com.estoque.domain.inventory.MovementReason;
import br.com.estoque.domain.inventory.MovementType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Aplicação completa contra um PostgreSQL real, com o esquema criado pelas migrations do Flyway. */
@SpringBootTest
@Testcontainers
class EstoquePostgresIntegrationTest {

  @Container
  @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

  @Autowired CreateProductUseCase criarProduto;
  @Autowired RegisterStockMovementUseCase registrarMovimento;
  @Autowired GetDashboardUseCase painel;
  @Autowired JdbcTemplate jdbc;

  @BeforeEach
  void limparBanco() {
    jdbc.execute("TRUNCATE movimento, produto RESTART IDENTITY");
  }

  private Product cadastrarComSaldo(String sku, String saldo) {
    Product produto = criarProduto.execute(new CreateProductUseCase.Command(sku, "Item " + sku, "Geral", "un", BigDecimal.ONE));
    registrarMovimento.execute(comando(produto.id(), MovementType.ENTRADA, MovementReason.COMPRA, saldo));
    return produto;
  }

  private static RegisterStockMovementUseCase.Command comando(Long id, MovementType tipo, MovementReason motivo, String quantidade) {
    return new RegisterStockMovementUseCase.Command(id, tipo, motivo, new BigDecimal(quantidade), "Ana", null, null, null);
  }

  private BigDecimal saldo(Long id) {
    return jdbc.queryForObject("SELECT estoque_atual FROM produto WHERE id = ?", BigDecimal.class, id);
  }

  @Test
  void entradaESaidaAtualizamSaldoEHistorico() {
    Product produto = cadastrarComSaldo("ABC-1", "10");

    registrarMovimento.execute(comando(produto.id(), MovementType.SAIDA, MovementReason.VENDA, "3"));

    assertThat(saldo(produto.id())).isEqualByComparingTo("7");
    var snapshot = painel.execute();
    assertThat(snapshot.entries()).isEqualTo(1);
    assertThat(snapshot.issues()).isEqualTo(1);
  }

  @Test
  void skuRepetidoERecusadoSemDiferenciarMaiusculas() {
    cadastrarComSaldo("ABC-1", "1");

    assertThatThrownBy(() -> criarProduto.execute(new CreateProductUseCase.Command("abc-1", "Outro", null, "un", BigDecimal.ZERO)))
        .isInstanceOf(DuplicateSkuException.class);
  }

  @Test
  void saidaSemSaldoNaoDeixaMovimentoNemSaldoPelaMetade() {
    Product produto = cadastrarComSaldo("ABC-1", "2");

    assertThatThrownBy(() -> registrarMovimento.execute(comando(produto.id(), MovementType.SAIDA, MovementReason.VENDA, "5")))
        .isInstanceOf(InsufficientStockException.class);

    assertThat(saldo(produto.id())).isEqualByComparingTo("2");
    assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM movimento", Long.class)).isEqualTo(1L);
  }

  @Test
  void saidasSimultaneasNuncaDeixamOSaldoNegativo() throws Exception {
    Product produto = cadastrarComSaldo("ABC-1", "5");
    int tentativas = 20;
    ExecutorService pool = Executors.newFixedThreadPool(8);
    CountDownLatch largada = new CountDownLatch(1);
    List<Future<Boolean>> resultados = new ArrayList<>();
    try {
      for (int i = 0; i < tentativas; i++) {
        Callable<Boolean> saida = () -> {
          largada.await();
          try {
            registrarMovimento.execute(comando(produto.id(), MovementType.SAIDA, MovementReason.VENDA, "1"));
            return true;
          } catch (InsufficientStockException semSaldo) {
            return false;
          }
        };
        resultados.add(pool.submit(saida));
      }
      largada.countDown();
      long aceitas = 0;
      for (Future<Boolean> resultado : resultados) {
        if (resultado.get()) aceitas++;
      }

      assertThat(aceitas).isEqualTo(5);
      assertThat(saldo(produto.id())).isEqualByComparingTo("0");
      assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM movimento WHERE tipo = 'SAIDA'", Long.class)).isEqualTo(5L);
    } finally {
      pool.shutdownNow();
    }
  }
}
