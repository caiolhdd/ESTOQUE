package br.com.estoque.application.port.in;

import br.com.estoque.domain.inventory.StockMovement;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/** Ajusta o saldo por diferença, sempre criando um movimento rastreável. */
public interface AjustarSaldoUseCase {
  StockMovement ajustar(Command command);
  record Command(Long produtoId,Long modeloId,BigDecimal saldoDesejado,LocalDate data,LocalTime hora,String responsavel,String observacao) {}
}
