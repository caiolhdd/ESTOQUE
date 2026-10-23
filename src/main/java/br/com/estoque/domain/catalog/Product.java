package br.com.estoque.domain.catalog;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Aggregate root for catalog identity, the current stock balance and its moving average cost. */
public final class Product {
  private final Long id;
  private final String sku;
  private final String name;
  private final String category;
  private final String unit;
  private final BigDecimal stockOnHand;
  private final BigDecimal minimumStock;
  private final boolean active;
  private final ItemKind kind;
  private final boolean serialized;
  private final BigDecimal averageCost;
  private final Manufacturer manufacturer;

  private Product(Long id, String sku, String name, String category, String unit,
                  BigDecimal stockOnHand, BigDecimal minimumStock, boolean active, ItemKind kind,
                  boolean serialized, BigDecimal averageCost, Manufacturer manufacturer) {
    this.id=id; this.sku=required(sku,"SKU"); this.name=required(name,"Nome");
    this.category=category; this.unit=required(unit,"Unidade");
    this.stockOnHand=nonNegative(stockOnHand,"Saldo"); this.minimumStock=nonNegative(minimumStock,"Estoque mínimo"); this.active=active; this.kind=kind==null?ItemKind.PECA:kind;
    this.serialized=serialized; this.averageCost=nonNegative(averageCost==null?BigDecimal.ZERO:averageCost,"Custo médio"); this.manufacturer=manufacturer;
  }
  public static Product create(String sku,String name,String category,String unit,BigDecimal minimumStock,ItemKind kind,boolean serialized,Manufacturer manufacturer) {
    return new Product(null,sku.trim(),name.trim(),category,unit,BigDecimal.ZERO,minimumStock,true,kind,serialized,BigDecimal.ZERO,manufacturer);
  }
  public static Product restore(Long id,String sku,String name,String category,String unit,BigDecimal stockOnHand,BigDecimal minimumStock,boolean active,ItemKind kind,boolean serialized,BigDecimal averageCost,Manufacturer manufacturer) {
    return new Product(id,sku,name,category,unit,stockOnHand,minimumStock,active,kind,serialized,averageCost,manufacturer);
  }
  /** Entrada sem custo próprio (devolução, ajuste): volta pelo custo médio atual. */
  public Product receive(BigDecimal quantity) { return with(stockOnHand.add(positive(quantity)),averageCost); }
  /** Entrada com custo (compra): recalcula o custo médio ponderado. */
  public Product receive(BigDecimal quantity,BigDecimal unitCost) {
    BigDecimal qty=positive(quantity), cost=nonNegative(unitCost,"Custo unitário"), balance=stockOnHand.add(qty);
    BigDecimal average=stockOnHand.multiply(averageCost).add(qty.multiply(cost)).divide(balance,6,RoundingMode.HALF_EVEN);
    return with(balance,average);
  }
  public Product issue(BigDecimal quantity) {
    BigDecimal amount=positive(quantity);
    if(stockOnHand.compareTo(amount)<0) throw new InsufficientStockException(sku,stockOnHand);
    return with(stockOnHand.subtract(amount),averageCost);
  }
  /** Ligar exige que as unidades em estoque tenham número de série cadastrado; quem verifica é o caso de uso. */
  public Product withSerialControl(boolean serialized){return restore(id,sku,name,category,unit,stockOnHand,minimumStock,active,kind,serialized,averageCost,manufacturer);}
  /** Atualiza somente o cadastro. Saldo, custo médio e histórico de movimentos permanecem intactos. */
  public Product editarCadastro(String novoSku,String novoNome,String novaCategoria,String novaUnidade,
                                BigDecimal novoMinimo,ItemKind novoTipo,boolean novoControlaSerie,
                                Manufacturer novoFabricante){
    return new Product(id,novoSku,novoNome,novaCategoria,novaUnidade,stockOnHand,novoMinimo,active,
      novoTipo,novoControlaSerie,averageCost,novoFabricante);
  }
  public Product desativar(){return restore(id,sku,name,category,unit,stockOnHand,minimumStock,false,kind,serialized,averageCost,manufacturer);}
  public Product reativar(){return restore(id,sku,name,category,unit,stockOnHand,minimumStock,true,kind,serialized,averageCost,manufacturer);}
  public BigDecimal stockValue(){return stockOnHand.multiply(averageCost);}
  private Product with(BigDecimal balance,BigDecimal average) { return restore(id,sku,name,category,unit,balance,minimumStock,active,kind,serialized,average,manufacturer); }
  private static String required(String value,String label) { if(value==null||value.isBlank()) throw new IllegalArgumentException(label+" é obrigatório."); return value.trim(); }
  private static BigDecimal nonNegative(BigDecimal value,String label) { if(value==null||value.signum()<0) throw new IllegalArgumentException(label+" não pode ser negativo."); return value; }
  private static BigDecimal positive(BigDecimal value) { if(value==null||value.signum()<=0) throw new IllegalArgumentException("A quantidade deve ser maior que zero."); return value; }
  public Long id(){return id;} public String sku(){return sku;} public String name(){return name;} public String category(){return category;} public String unit(){return unit;}
  public BigDecimal stockOnHand(){return stockOnHand;} public BigDecimal minimumStock(){return minimumStock;} public boolean active(){return active;} public ItemKind kind(){return kind;}
  public boolean serialized(){return serialized;} public BigDecimal averageCost(){return averageCost;} public Manufacturer manufacturer(){return manufacturer;}
}
