package br.com.estoque.domain.inventory;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Immutable business event. Corrections are represented by compensating events. */
public final class StockMovement {
  private final Long id, productId, modeloId;
  private final MovementType type;
  private final MovementReason reason;
  private final BigDecimal quantity;
  private final String responsible, employee, originDestination, document, note;
  private final LocalDateTime occurredAt;
  private final ItemCondition condition;
  private StockMovement(Long id,Long productId,Long modeloId,MovementType type,MovementReason reason,BigDecimal quantity,String responsible,String employee,String originDestination,String document,String note,LocalDateTime occurredAt,ItemCondition condition){
    if(productId==null) throw new IllegalArgumentException("Selecione um produto.");
    if(type==null||reason==null) throw new IllegalArgumentException("Tipo e motivo são obrigatórios.");
    if(quantity==null||quantity.signum()<=0) throw new IllegalArgumentException("A quantidade deve ser maior que zero.");
    if(responsible==null||responsible.isBlank()) throw new IllegalArgumentException("Informe o responsável.");
    if(reason==MovementReason.TRANSFERENCIA) throw new IllegalArgumentException("Transferência deve ser registrada pelo caso de uso próprio para manter origem, trânsito e destino atômicos.");
    if((reason==MovementReason.COMPRA||reason==MovementReason.DEVOLUCAO||reason==MovementReason.REPOSICAO_FORNECEDOR)&&type!=MovementType.ENTRADA) throw new IllegalArgumentException("Este motivo exige uma entrada.");
    if((reason==MovementReason.VENDA||reason==MovementReason.DEVOLUCAO_FORNECEDOR||reason==MovementReason.PERDA)&&type!=MovementType.SAIDA) throw new IllegalArgumentException("Este motivo exige uma saída.");
    if(reason==MovementReason.RETIRADA_FUNCIONARIO&&type!=MovementType.SAIDA) throw new IllegalArgumentException("Retirada por funcionário exige uma saída.");
    if(reason==MovementReason.DEVOLUCAO_FUNCIONARIO&&type!=MovementType.ENTRADA) throw new IllegalArgumentException("Devolução de funcionário exige uma entrada.");
    if(involvesEmployee(reason)&&(employee==null||employee.isBlank())) throw new IllegalArgumentException("Informe o funcionário que retirou ou devolveu o item.");
    if(condition!=null&&type!=MovementType.ENTRADA) throw new IllegalArgumentException("A condição do item só se aplica a entradas.");
    if(reason==MovementReason.LEGADO) throw new IllegalArgumentException("Selecione um motivo válido para o movimento.");
    this.id=id;this.productId=productId;this.modeloId=modeloId;this.type=type;this.reason=reason;this.quantity=quantity;this.responsible=responsible.trim();this.employee=employee==null||employee.isBlank()?null:employee.trim();this.originDestination=originDestination;this.document=document;this.note=note;this.occurredAt=occurredAt==null?LocalDateTime.now():occurredAt;this.condition=condition;
  }
  public static boolean involvesEmployee(MovementReason r){return r==MovementReason.RETIRADA_FUNCIONARIO||r==MovementReason.DEVOLUCAO_FUNCIONARIO;}
  public static StockMovement register(Long productId,MovementType type,MovementReason reason,BigDecimal quantity,String responsible,String employee,String originDestination,String document,String note,ItemCondition condition){return register(productId,type,reason,quantity,responsible,employee,originDestination,document,note,condition,null);}
  public static StockMovement register(Long productId,MovementType type,MovementReason reason,BigDecimal quantity,String responsible,String employee,String originDestination,String document,String note,ItemCondition condition,LocalDateTime occurredAt){return register(productId,null,type,reason,quantity,responsible,employee,originDestination,document,note,condition,occurredAt);}
  public static StockMovement register(Long productId,Long modeloId,MovementType type,MovementReason reason,BigDecimal quantity,String responsible,String employee,String originDestination,String document,String note,ItemCondition condition,LocalDateTime occurredAt){return new StockMovement(null,productId,modeloId,type,reason,quantity,responsible,employee,originDestination,document,note,occurredAt==null?LocalDateTime.now():occurredAt,condition);}
  public static StockMovement restore(Long id,Long productId,MovementType type,MovementReason reason,BigDecimal quantity,String responsible,String employee,String originDestination,String document,String note,LocalDateTime occurredAt,ItemCondition condition){return restore(id,productId,null,type,reason,quantity,responsible,employee,originDestination,document,note,occurredAt,condition);}
  public static StockMovement restore(Long id,Long productId,Long modeloId,MovementType type,MovementReason reason,BigDecimal quantity,String responsible,String employee,String originDestination,String document,String note,LocalDateTime occurredAt,ItemCondition condition){return new StockMovement(id,productId,modeloId,type,reason,quantity,responsible,employee,originDestination,document,note,occurredAt,condition);}
  public Long id(){return id;} public Long productId(){return productId;} public Long modeloId(){return modeloId;} public MovementType type(){return type;} public MovementReason reason(){return reason;} public BigDecimal quantity(){return quantity;} public String responsible(){return responsible;} public String employee(){return employee;} public String originDestination(){return originDestination;} public String document(){return document;} public String note(){return note;} public LocalDateTime occurredAt(){return occurredAt;} public ItemCondition condition(){return condition;}
}
