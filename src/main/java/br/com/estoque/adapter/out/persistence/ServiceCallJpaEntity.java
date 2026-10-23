package br.com.estoque.adapter.out.persistence;
import jakarta.persistence.*; import java.math.BigDecimal; import java.time.LocalDateTime; import java.time.LocalDate; import java.util.ArrayList; import java.util.List;
@Entity @Table(name="atendimento") public class ServiceCallJpaEntity {
  @Embeddable public static class Item {
    @Column(name="produto_id",nullable=false) Long productId; @Column(name="funcionario_responsavel_id") Long assignedEmployeeId; @Column(name="retirado",nullable=false) BigDecimal withdrawn;
    @Column(name="devolvido",nullable=false) BigDecimal returned; @Column(name="usado",nullable=false) BigDecimal used;
    protected Item(){}
    Item(Long productId,Long assignedEmployeeId,BigDecimal withdrawn,BigDecimal returned,BigDecimal used){this.productId=productId;this.assignedEmployeeId=assignedEmployeeId;this.withdrawn=withdrawn;this.returned=returned;this.used=used;}
  }
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  @ManyToOne(optional=false,fetch=FetchType.EAGER) @JoinColumn(name="funcionario_id",nullable=false) private EmployeeJpaEntity employee;
  @ManyToOne(optional=false,fetch=FetchType.EAGER) @JoinColumn(name="cliente_id",nullable=false) private ClientJpaEntity client;
  @Column(name="data_atendimento",nullable=false) private LocalDate dataAtendimento; @Column(name="tipo",nullable=false) private String tipo; @Column(name="descricao") private String description; @Column(name="aberto_em",nullable=false) private LocalDateTime openedAt; @Column(name="encerrado_em") private LocalDateTime closedAt;
  // Equipe em consulta separada (FetchMode.SELECT): juntar com os itens no mesmo JOIN duplicaria os itens.
  @ElementCollection(fetch=FetchType.EAGER) @org.hibernate.annotations.Fetch(org.hibernate.annotations.FetchMode.SELECT) @CollectionTable(name="atendimento_tecnico",joinColumns=@JoinColumn(name="atendimento_id")) @OrderColumn(name="ordem") @Column(name="funcionario_id",nullable=false) private List<Long> team=new ArrayList<>();
  @ElementCollection(fetch=FetchType.EAGER) @CollectionTable(name="atendimento_item",joinColumns=@JoinColumn(name="atendimento_id")) private List<Item> items=new ArrayList<>();
  protected ServiceCallJpaEntity(){}
  ServiceCallJpaEntity(Long id,EmployeeJpaEntity employee,ClientJpaEntity client,LocalDate dataAtendimento,String tipo,String description,LocalDateTime openedAt,LocalDateTime closedAt,List<Item> items,List<Long> team){this.team=new ArrayList<>(team);this.id=id;this.employee=employee;this.client=client;this.dataAtendimento=dataAtendimento;this.tipo=tipo;this.description=description;this.openedAt=openedAt;this.closedAt=closedAt;this.items=new ArrayList<>(items);}
  Long id(){return id;} EmployeeJpaEntity employee(){return employee;} List<Long> team(){return team;} ClientJpaEntity client(){return client;} LocalDate dataAtendimento(){return dataAtendimento;} String tipo(){return tipo;} String description(){return description;} LocalDateTime openedAt(){return openedAt;} LocalDateTime closedAt(){return closedAt;} List<Item> items(){return items;}
}
