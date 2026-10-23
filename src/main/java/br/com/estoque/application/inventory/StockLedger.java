package br.com.estoque.application.inventory;

import br.com.estoque.domain.inventory.*;
import java.math.BigDecimal; import java.time.LocalDateTime;

/**
 * Única porta de escrita no saldo: atualiza o item e grava o movimento na transação de quem chama.
 * Casos de uso (manual, atendimento, recebimento) dependem desta abstração, não uns dos outros.
 */
public interface StockLedger {
  /** unitCost só em entradas com custo próprio (compra); nulo mantém o custo médio. */
  record Entry(Long productId,Long modeloId,MovementType type,MovementReason reason,BigDecimal quantity,BigDecimal unitCost,
               String responsible,String employee,String originDestination,String document,String note,ItemCondition condition,LocalDateTime occurredAt){
    public Entry(Long productId,MovementType type,MovementReason reason,BigDecimal quantity,BigDecimal unitCost,String responsible,String employee,String originDestination,String document,String note,ItemCondition condition,LocalDateTime occurredAt){
      this(productId,null,type,reason,quantity,unitCost,responsible,employee,originDestination,document,note,condition,occurredAt);
    }
    public Entry(Long productId,MovementType type,MovementReason reason,BigDecimal quantity,BigDecimal unitCost,String responsible,String employee,String originDestination,String document,String note,ItemCondition condition){
      this(productId,null,type,reason,quantity,unitCost,responsible,employee,originDestination,document,note,condition,null);
    }
    public Entry(Long productId,MovementType type,MovementReason reason,BigDecimal quantity,BigDecimal unitCost,String responsible,String employee,String originDestination,String document,String note){
      this(productId,null,type,reason,quantity,unitCost,responsible,employee,originDestination,document,note,null,null);
    }
  }
  StockMovement post(Entry entry);
}
