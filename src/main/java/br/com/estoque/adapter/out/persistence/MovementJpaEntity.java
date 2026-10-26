package br.com.estoque.adapter.out.persistence;
import br.com.estoque.domain.inventory.ItemCondition; import br.com.estoque.domain.inventory.MovementType; import br.com.estoque.domain.inventory.MovementReason; import jakarta.persistence.*; import java.math.BigDecimal; import java.time.LocalDateTime;
@Entity @Table(name="movimento") public class MovementJpaEntity {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  @ManyToOne(optional=false,fetch=FetchType.EAGER) @JoinColumn(name="produto_id",nullable=false) private ProductJpaEntity product; @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="modelo_id") private ModeloProdutoJpaEntity modelo;
  @Enumerated(EnumType.STRING) @Column(name="tipo") private MovementType type;
  @Enumerated(EnumType.STRING) @Column(name="motivo") private MovementReason reason;
  @Column(name="quantidade") private BigDecimal quantity; @Column(name="responsavel") private String responsible; @Column(name="funcionario") private String employee;
  @Column(name="origem_destino") private String originDestination; @Column(name="documento") private String document;
  @Column(name="observacao") private String note; @Column(name="realizado_em") private LocalDateTime occurredAt; @Enumerated(EnumType.STRING) @Column(name="condicao") private ItemCondition condition; @Column(name="motivo_nome") private String motivoNome;
  protected MovementJpaEntity(){}
  MovementJpaEntity(Long id,ProductJpaEntity product,ModeloProdutoJpaEntity modelo,MovementType type,MovementReason reason,BigDecimal quantity,String responsible,String employee,String originDestination,String document,String note,LocalDateTime occurredAt,ItemCondition condition){this.condition=condition;this.id=id;this.product=product;this.modelo=modelo;this.type=type;this.reason=reason;this.quantity=quantity;this.responsible=responsible;this.employee=employee;this.originDestination=originDestination;this.document=document;this.note=note;this.occurredAt=occurredAt;}
  Long id(){return id;} ProductJpaEntity product(){return product;} ModeloProdutoJpaEntity modelo(){return modelo;} MovementType type(){return type;} MovementReason reason(){return reason;} BigDecimal quantity(){return quantity;} String responsible(){return responsible;} String employee(){return employee;} String originDestination(){return originDestination;} String document(){return document;} String note(){return note;} LocalDateTime occurredAt(){return occurredAt;} ItemCondition condition(){return condition;}
}
