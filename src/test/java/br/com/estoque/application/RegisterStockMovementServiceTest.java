package br.com.estoque.application;

import br.com.estoque.application.port.in.RegisterStockMovementUseCase.Command;
import br.com.estoque.application.port.out.ProductRepositoryPort;
import br.com.estoque.application.port.out.StockMovementRepositoryPort;
import br.com.estoque.application.port.out.TransactionBoundary;
import br.com.estoque.application.service.RegisterStockMovementService;
import br.com.estoque.domain.catalog.InsufficientStockException;
import br.com.estoque.domain.catalog.Product;
import br.com.estoque.domain.catalog.ProductNotFoundException;
import br.com.estoque.domain.inventory.MovementReason;
import br.com.estoque.domain.inventory.MovementType;
import br.com.estoque.domain.inventory.StockMovement;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Caso de uso testado só pelas portas, com adaptadores em memória: nada de Spring ou banco. */
class RegisterStockMovementServiceTest {

  private final ProdutosEmMemoria produtos = new ProdutosEmMemoria();
  private final MovimentosEmMemoria movimentos = new MovimentosEmMemoria();
  private final TransactionBoundary semTransacao = new TransactionBoundary() {
    @Override public <T> T required(Supplier<T> work) { return work.get(); }
  };
  private final RegisterStockMovementService servico =
      new RegisterStockMovementService(produtos, movimentos, semTransacao);

  private Long cadastrar(String saldo, boolean ativo) {
    Product produto = Product.restore(1L, "CAB-10", "Cabo de rede", "Rede", "m", new BigDecimal(saldo), BigDecimal.ZERO, ativo);
    produtos.save(produto);
    return produto.id();
  }

  private static Command comando(Long produtoId, MovementType tipo, MovementReason motivo, String quantidade) {
    return new Command(produtoId, tipo, motivo, new BigDecimal(quantidade), "Ana", null, "NF 123", null);
  }

  @Test
  void entradaSomaAoSaldoERegistraOMovimento() {
    Long id = cadastrar("10", true);

    servico.execute(comando(id, MovementType.ENTRADA, MovementReason.COMPRA, "5"));

    assertThat(produtos.findById(id).orElseThrow().stockOnHand()).isEqualByComparingTo("15");
    assertThat(movimentos.findAll()).hasSize(1);
  }

  @Test
  void saidaUsaOProdutoBloqueadoParaAtualizacao() {
    Long id = cadastrar("10", true);

    servico.execute(comando(id, MovementType.SAIDA, MovementReason.VENDA, "4"));

    assertThat(produtos.bloqueiosPedidos).isEqualTo(1);
    assertThat(produtos.findById(id).orElseThrow().stockOnHand()).isEqualByComparingTo("6");
  }

  @Test
  void saidaSemSaldoNaoAlteraNadaENaoGravaMovimento() {
    Long id = cadastrar("1", true);

    assertThatThrownBy(() -> servico.execute(comando(id, MovementType.SAIDA, MovementReason.VENDA, "2")))
        .isInstanceOf(InsufficientStockException.class);
    assertThat(produtos.findById(id).orElseThrow().stockOnHand()).isEqualByComparingTo("1");
    assertThat(movimentos.findAll()).isEmpty();
  }

  @Test
  void produtoInativoNaoAceitaMovimento() {
    Long id = cadastrar("10", false);

    assertThatThrownBy(() -> servico.execute(comando(id, MovementType.ENTRADA, MovementReason.COMPRA, "1")))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("inativo");
  }

  @Test
  void produtoInexistenteERecusado() {
    assertThatThrownBy(() -> servico.execute(comando(99L, MovementType.ENTRADA, MovementReason.COMPRA, "1")))
        .isInstanceOf(ProductNotFoundException.class);
  }

  private static final class ProdutosEmMemoria implements ProductRepositoryPort {
    private final Map<Long, Product> porId = new HashMap<>();
    int bloqueiosPedidos;

    @Override public Optional<Product> findById(Long id) { return Optional.ofNullable(porId.get(id)); }
    @Override public Optional<Product> findByIdForUpdate(Long id) { bloqueiosPedidos++; return findById(id); }
    @Override public List<Product> findAll() { return List.copyOf(porId.values()); }
    @Override public Product save(Product produto) { porId.put(produto.id(), produto); return produto; }
    @Override public boolean existsBySku(String sku) { return porId.values().stream().anyMatch(p -> p.sku().equalsIgnoreCase(sku)); }
    @Override public long countActive() { return porId.values().stream().filter(Product::active).count(); }
  }

  private static final class MovimentosEmMemoria implements StockMovementRepositoryPort {
    private final List<StockMovement> lista = new ArrayList<>();

    @Override public StockMovement append(StockMovement movimento) { lista.add(movimento); return movimento; }
    @Override public List<StockMovement> findRecent(int limit) { return lista.stream().limit(limit).toList(); }
    @Override public List<StockMovement> findAll() { return List.copyOf(lista); }
    @Override public long countByType(MovementType tipo) { return lista.stream().filter(m -> m.type() == tipo).count(); }
  }
}
