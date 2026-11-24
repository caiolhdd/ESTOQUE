package br.com.estoque.domain;

import br.com.estoque.domain.inventory.MovementReason;
import br.com.estoque.domain.inventory.MovementType;
import br.com.estoque.domain.inventory.StockMovement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StockMovementTest {

  private static StockMovement registrar(MovementType tipo, MovementReason motivo, String responsavel) {
    return StockMovement.register(1L, tipo, motivo, BigDecimal.ONE, responsavel, null, null, null);
  }

  @Test
  void movimentoValidoGuardaResponsavelEInstante() {
    StockMovement movimento = registrar(MovementType.ENTRADA, MovementReason.COMPRA, "  Ana ");

    assertThat(movimento.responsible()).isEqualTo("Ana");
    assertThat(movimento.occurredAt()).isNotNull();
  }

  @ParameterizedTest
  @CsvSource({
      "SAIDA, COMPRA",
      "SAIDA, DEVOLUCAO",
      "ENTRADA, VENDA",
      "ENTRADA, DEVOLUCAO_FORNECEDOR",
      "ENTRADA, PERDA",
  })
  void motivoPrecisaCombinarComOTipo(MovementType tipo, MovementReason motivo) {
    assertThatThrownBy(() -> registrar(tipo, motivo, "Ana")).isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void transferenciaNaoPodeSerLancadaComoMovimentoAvulso() {
    assertThatThrownBy(() -> registrar(MovementType.SAIDA, MovementReason.TRANSFERENCIA, "Ana"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Transferência");
  }

  @Test
  void responsavelEObrigatorio() {
    assertThatThrownBy(() -> registrar(MovementType.ENTRADA, MovementReason.COMPRA, " "))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("responsável");
  }
}
