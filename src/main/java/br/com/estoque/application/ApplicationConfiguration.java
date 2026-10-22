package br.com.estoque.application;
import br.com.estoque.application.port.in.*; import br.com.estoque.application.port.out.*; import br.com.estoque.application.service.*; import org.springframework.context.annotation.*;
@Configuration public class ApplicationConfiguration {
  @Bean CreateProductUseCase createProductUseCase(ProductRepositoryPort products,TransactionBoundary transactions){return new CreateProductService(products,transactions);}
  @Bean RegisterStockMovementUseCase registerStockMovementUseCase(ProductRepositoryPort products,StockMovementRepositoryPort movements,TransactionBoundary transactions){return new RegisterStockMovementService(products,movements,transactions);}
  @Bean GetDashboardUseCase getDashboardUseCase(ProductRepositoryPort products,StockMovementRepositoryPort movements){return new GetDashboardService(products,movements);}
}
