package br.com.estoque.application.inventory;

import br.com.estoque.domain.inventory.*;
import java.math.BigDecimal;

/**
 * Única porta de escrita no saldo: atualiza o item e grava o movimento na transação de quem chama.
 * Casos de uso (manual, atendimento, recebimento) dependem desta abstração, não uns dos outros.
 */
public interface StockLedger {
  /** unitCost só em entradas com custo próprio (compra); nulo mantém o custo médio. */
  record Entry(Long productId,MovementType type,MovementReason reason,BigDecimal quantity,BigDecimal unitCost,
               String responsible,String employee,String originDestination,String document,String note){}
  StockMovement post(Entry entry);
}
