package br.com.estoque.adapter.out.persistence;
import br.com.estoque.domain.catalog.ItemKind; import jakarta.persistence.*; import java.math.BigDecimal;
@Entity @Table(name="produto") public class ProductJpaEntity {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  @Column(name="codigo",nullable=false,unique=true) private String sku; @Column(name="nome",nullable=false) private String name;
  @Column(name="categoria") private String category; @Column(name="unidade") private String unit;
  @Column(name="estoque_atual",nullable=false) private BigDecimal stockOnHand;
  @Column(name="estoque_minimo",nullable=false) private BigDecimal minimumStock; @Column(name="ativo",nullable=false) private boolean active; @Enumerated(EnumType.STRING) @Column(name="tipo_item") private ItemKind kind;
  @Column(name="controla_serie",nullable=false) private boolean serialized; @Column(name="custo_medio",nullable=false) private BigDecimal averageCost;
  @ManyToOne(fetch=FetchType.EAGER) @JoinColumn(name="fabricante_id") private ManufacturerJpaEntity manufacturer;
  protected ProductJpaEntity(){}
  ProductJpaEntity(Long id,String sku,String name,String category,String unit,BigDecimal stockOnHand,BigDecimal minimumStock,boolean active,ItemKind kind,boolean serialized,BigDecimal averageCost,ManufacturerJpaEntity manufacturer){this.manufacturer=manufacturer;this.kind=kind;this.serialized=serialized;this.averageCost=averageCost;this.id=id;this.sku=sku;this.name=name;this.category=category;this.unit=unit;this.stockOnHand=stockOnHand;this.minimumStock=minimumStock;this.active=active;}
  Long id(){return id;} String sku(){return sku;} String name(){return name;} String category(){return category;} String unit(){return unit;} BigDecimal stockOnHand(){return stockOnHand;} BigDecimal minimumStock(){return minimumStock;} boolean active(){return active;} ItemKind kind(){return kind;} boolean serialized(){return serialized;} BigDecimal averageCost(){return averageCost;} ManufacturerJpaEntity manufacturer(){return manufacturer;}
}
