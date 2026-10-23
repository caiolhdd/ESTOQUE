package br.com.estoque.domain.catalog;

import java.math.BigDecimal;

/** Aggregate root for catalog identity and the prototype's current stock balance. */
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

  private Product(Long id, String sku, String name, String category, String unit,
                  BigDecimal stockOnHand, BigDecimal minimumStock, boolean active, ItemKind kind) {
    this.id=id; this.sku=required(sku,"SKU"); this.name=required(name,"Nome");
    this.category=category; this.unit=required(unit,"Unidade");
    this.stockOnHand=nonNegative(stockOnHand,"Saldo"); this.minimumStock=nonNegative(minimumStock,"Estoque mínimo"); this.active=active; this.kind=kind==null?ItemKind.PECA:kind;
  }
  public static Product create(String sku,String name,String category,String unit,BigDecimal minimumStock,ItemKind kind) {
    return new Product(null,sku.trim(),name.trim(),category,unit,BigDecimal.ZERO,minimumStock,true,kind);
  }
  public static Product restore(Long id,String sku,String name,String category,String unit,BigDecimal stockOnHand,BigDecimal minimumStock,boolean active,ItemKind kind) {
    return new Product(id,sku,name,category,unit,stockOnHand,minimumStock,active,kind);
  }
  public Product receive(BigDecimal quantity) { return withBalance(stockOnHand.add(positive(quantity))); }
  public Product issue(BigDecimal quantity) {
    BigDecimal amount=positive(quantity);
    if(stockOnHand.compareTo(amount)<0) throw new InsufficientStockException(sku,stockOnHand);
    return withBalance(stockOnHand.subtract(amount));
  }
  private Product withBalance(BigDecimal balance) { return restore(id,sku,name,category,unit,balance,minimumStock,active,kind); }
  private static String required(String value,String label) { if(value==null||value.isBlank()) throw new IllegalArgumentException(label+" é obrigatório."); return value.trim(); }
  private static BigDecimal nonNegative(BigDecimal value,String label) { if(value==null||value.signum()<0) throw new IllegalArgumentException(label+" não pode ser negativo."); return value; }
  private static BigDecimal positive(BigDecimal value) { if(value==null||value.signum()<=0) throw new IllegalArgumentException("A quantidade deve ser maior que zero."); return value; }
  public Long id(){return id;} public String sku(){return sku;} public String name(){return name;} public String category(){return category;} public String unit(){return unit;}
  public BigDecimal stockOnHand(){return stockOnHand;} public BigDecimal minimumStock(){return minimumStock;} public boolean active(){return active;} public ItemKind kind(){return kind;}
}
