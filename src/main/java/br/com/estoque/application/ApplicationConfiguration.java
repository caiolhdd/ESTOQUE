package br.com.estoque.application;
import br.com.estoque.application.port.in.*; import br.com.estoque.application.port.out.*; import br.com.estoque.application.service.*; import org.springframework.context.annotation.*;
@Configuration public class ApplicationConfiguration {
  @Bean CreateProductUseCase createProductUseCase(ProductRepositoryPort products,TransactionBoundary transactions){return new CreateProductService(products,transactions);}
  @Bean RegisterStockMovementUseCase registerStockMovementUseCase(ProductRepositoryPort products,StockMovementRepositoryPort movements,TransactionBoundary transactions){return new RegisterStockMovementService(products,movements,transactions);}
  @Bean GetDashboardUseCase getDashboardUseCase(ProductRepositoryPort products,StockMovementRepositoryPort movements){return new GetDashboardService(products,movements);}
  @Bean ManageRegistryUseCase manageRegistryUseCase(EmployeeRepositoryPort employees,ClientRepositoryPort clients,TransactionBoundary transactions){return new ManageRegistryService(employees,clients,transactions);}
  @Bean FieldServiceUseCase fieldServiceUseCase(ServiceCallRepositoryPort calls,EmployeeRepositoryPort employees,ClientRepositoryPort clients,ProductRepositoryPort products,RegisterStockMovementUseCase movements,TransactionBoundary transactions){return new FieldServiceService(calls,employees,clients,products,movements,transactions);}
}
