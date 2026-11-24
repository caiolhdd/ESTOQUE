package br.com.estoque.domain;

import br.com.estoque.domain.catalog.InsufficientStockException;
import br.com.estoque.domain.catalog.Product;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductTest {

  private static Product parafuso() {
    return Product.create("  PAR-001 ", " Parafuso ", "Fixação", "un", new BigDecimal("10"));
  }

  @Test
  void novoProdutoComecaSemSaldoEComOsTextosNormalizados() {
    Product produto = parafuso();

    assertThat(produto.sku()).isEqualTo("PAR-001");
    assertThat(produto.name()).isEqualTo("Parafuso");
    assertThat(produto.stockOnHand()).isEqualByComparingTo("0");
    assertThat(produto.active()).isTrue();
  }

  @Test
  void entradaESaidaDevolvemNovoProdutoSemAlterarOOriginal() {
    Product original = parafuso();

    Product depoisDaEntrada = original.receive(new BigDecimal("5"));
    Product depoisDaSaida = depoisDaEntrada.issue(new BigDecimal("2"));

    assertThat(original.stockOnHand()).isEqualByComparingTo("0");
    assertThat(depoisDaEntrada.stockOnHand()).isEqualByComparingTo("5");
    assertThat(depoisDaSaida.stockOnHand()).isEqualByComparingTo("3");
  }

  @Test
  void saidaMaiorQueOSaldoERecusada() {
    Product produto = parafuso().receive(new BigDecimal("1"));

    assertThatThrownBy(() -> produto.issue(new BigDecimal("2")))
        .isInstanceOf(InsufficientStockException.class)
        .hasMessageContaining("PAR-001");
  }

  @Test
  void quantidadeDeveSerPositiva() {
    Product produto = parafuso();

    assertThatThrownBy(() -> produto.receive(BigDecimal.ZERO)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> produto.receive(null)).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void camposObrigatoriosAusentesGeramErroDeNegocioENaoNullPointer() {
    assertThatThrownBy(() -> Product.create("SKU-1", null, null, "un", BigDecimal.ZERO))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Nome");
    assertThatThrownBy(() -> Product.create(null, "Item", null, "un", BigDecimal.ZERO))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("SKU");
  }
}
