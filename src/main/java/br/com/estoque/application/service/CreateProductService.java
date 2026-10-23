package br.com.estoque.application.service;
import br.com.estoque.application.port.in.CreateProductUseCase; import br.com.estoque.application.port.out.*; import br.com.estoque.domain.catalog.*; import java.math.BigDecimal;
public final class CreateProductService implements CreateProductUseCase {
  private final ProductRepositoryPort products; private final TransactionBoundary transactions;
  public CreateProductService(ProductRepositoryPort products,TransactionBoundary transactions){this.products=products;this.transactions=transactions;}
  @Override public Product execute(Command command){return transactions.required(()->{
    if(command==null) throw new IllegalArgumentException("Dados do produto são obrigatórios.");
    String sku=required(command.sku(),"SKU"); if(products.existsBySku(sku)) throw new DuplicateSkuException(sku);
    Product product=Product.create(sku,command.name(),command.category(),command.unit(),command.minimumStock(),command.kind(),command.serialized());
    return products.save(product);
  });}
  private static String required(String value,String label){if(value==null||value.isBlank())throw new IllegalArgumentException(label+" é obrigatório.");return value.trim();}
}
