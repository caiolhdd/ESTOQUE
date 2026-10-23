package br.com.estoque.application.port.in;
import br.com.estoque.domain.catalog.*; import java.math.BigDecimal;
public interface CreateProductUseCase { Product execute(Command command); record Command(String sku,String name,String category,String unit,BigDecimal minimumStock,ItemKind kind,boolean serialized,String manufacturer){} }
