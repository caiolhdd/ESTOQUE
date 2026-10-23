package br.com.estoque.application.service;
import br.com.estoque.application.port.in.GetDashboardUseCase; import br.com.estoque.application.port.out.*; import br.com.estoque.domain.catalog.Product; import br.com.estoque.domain.inventory.*; import java.math.BigDecimal; import java.util.List;
public class GetDashboardService implements GetDashboardUseCase {
  private final ProductRepositoryPort products; private final StockMovementRepositoryPort movements;
  public GetDashboardService(ProductRepositoryPort products,StockMovementRepositoryPort movements){this.products=products;this.movements=movements;}
  @Override @org.springframework.cache.annotation.Cacheable("dashboard") public Snapshot execute(){List<Product> all=products.findAll();List<StockMovement> history=movements.findRecent(20);long low=all.stream().filter(p->p.active()&&p.stockOnHand().compareTo(p.minimumStock())<=0).count();BigDecimal units=all.stream().map(Product::stockOnHand).reduce(BigDecimal.ZERO,BigDecimal::add);return new Snapshot(all,history,products.countActive(),low,movements.countByType(MovementType.ENTRADA),movements.countByType(MovementType.SAIDA),units);}
}
