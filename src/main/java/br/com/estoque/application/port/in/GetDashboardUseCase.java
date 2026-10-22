package br.com.estoque.application.port.in;
import br.com.estoque.domain.catalog.Product; import br.com.estoque.domain.inventory.StockMovement; import java.math.BigDecimal; import java.util.List;
public interface GetDashboardUseCase { Snapshot execute(); record Snapshot(List<Product> products,List<StockMovement> movements,long activeProducts,long lowStockProducts,long entries,long issues,BigDecimal unitsOnHand){} }
