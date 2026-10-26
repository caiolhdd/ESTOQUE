package br.com.estoque.adapter.out.persistence;
import br.com.estoque.domain.inventory.MovementReason; import br.com.estoque.domain.inventory.MovementType; import jakarta.persistence.*;
/** Motivo cadastrado pelo usuário; "base" é o motivo do sistema que define o comportamento da movimentação. */
@Entity @Table(name="motivo_movimento") public class MotivoMovimentoJpaEntity {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id; @Column(nullable=false) String nome;
  @Enumerated(EnumType.STRING) @Column(nullable=false) MovementType tipo; @Enumerated(EnumType.STRING) @Column(nullable=false) MovementReason base; @Column(nullable=false) boolean ativo=true;
  protected MotivoMovimentoJpaEntity(){}
  public MotivoMovimentoJpaEntity(String nome,MovementType tipo,MovementReason base){this.nome=nome.trim();this.tipo=tipo;this.base=base;}
  public Long getId(){return id;} public String getNome(){return nome;} public MovementType getTipo(){return tipo;} public MovementReason getBase(){return base;} public boolean isAtivo(){return ativo;}
  public void alterar(String nome,MovementReason base){this.nome=nome.trim();this.base=base;} public void alternarAtivo(){ativo=!ativo;}
}
