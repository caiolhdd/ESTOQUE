package br.com.estoque.application;
import br.com.estoque.application.inventory.*; import br.com.estoque.application.port.in.*; import br.com.estoque.application.port.out.*; import br.com.estoque.application.service.*; import org.springframework.context.annotation.*;
/** Composição: as implementações só se conhecem aqui; o resto do código enxerga apenas as interfaces. */
@Configuration public class ApplicationConfiguration {
  @Bean StockLedger stockLedger(ProductRepositoryPort products,ModeloProdutoRepositoryPort modelos,StockMovementRepositoryPort movements){return new ProductStockLedger(products,modelos,movements);}
  @Bean CreateProductUseCase createProductUseCase(ProductRepositoryPort products,ManufacturerRepositoryPort manufacturers,TransactionBoundary transactions){return new CreateProductService(products,manufacturers,transactions);}
  @Bean GerenciarProdutoUseCase gerenciarProdutoUseCase(ProductRepositoryPort products,ManufacturerRepositoryPort manufacturers,TransactionBoundary transactions){return new GerenciarProdutoService(products,manufacturers,transactions);}
  @Bean GerenciarModeloProdutoUseCase gerenciarModeloProdutoUseCase(ModeloProdutoRepositoryPort modelos,ProductRepositoryPort produtos,TransactionBoundary transactions){return new GerenciarModeloProdutoService(modelos,produtos,transactions);}
  @Bean AjustarSaldoUseCase ajustarSaldoUseCase(ProductRepositoryPort produtos,ModeloProdutoRepositoryPort modelos,StockLedger livro,EmployeeRepositoryPort funcionarios,TransactionBoundary transactions){return new AjustarSaldoService(produtos,modelos,livro,funcionarios,transactions);}
  @Bean MovimentarLoteUseCase movimentarLoteUseCase(StockLedger ledger,ProductRepositoryPort products,ModeloProdutoRepositoryPort modelos,UnidadeSerieRepositoryPort unidades,EmployeeRepositoryPort employees,TransactionBoundary transactions){return new MovimentarLoteService(ledger,products,modelos,unidades,employees,transactions);}
  @Bean RegisterStockMovementUseCase registerStockMovementUseCase(StockLedger ledger,EmployeeRepositoryPort employees,TransactionBoundary transactions){return new RegisterStockMovementService(ledger,employees,transactions);}
  @Bean PosseTecnicoUseCase posseTecnicoUseCase(br.com.estoque.application.port.out.PosseTecnicoRepositoryPort posses,EmployeeRepositoryPort employees,ProductRepositoryPort products,StockLedger ledger,TransactionBoundary transactions){return new PosseTecnicoService(posses,employees,products,ledger,transactions);}
  @Bean GetDashboardUseCase getDashboardUseCase(ProductRepositoryPort products,StockMovementRepositoryPort movements){return new GetDashboardService(products,movements);}
  @Bean ManageRegistryUseCase manageRegistryUseCase(EmployeeRepositoryPort employees,ClientRepositoryPort clients,TransactionBoundary transactions){return new ManageRegistryService(employees,clients,transactions);}
  @Bean CatalogQuery catalogQuery(ProductRepositoryPort products,ManufacturerRepositoryPort manufacturers){return new CatalogQueryService(products,manufacturers);}
  @Bean ReceivingUseCase receivingUseCase(InvoiceReaderPort reader,FileStoragePort files,SupplierRepositoryPort suppliers,SupplierItemRepositoryPort links,GoodsReceiptRepositoryPort receipts,SupplierClaimRepositoryPort claims,ProductRepositoryPort products,StockLedger ledger,TransactionBoundary transactions){
    return new ReceivingService(reader,files,suppliers,links,receipts,claims,products,ledger,transactions);
  }
  @Bean SupplierClaimUseCase supplierClaimUseCase(SupplierClaimRepositoryPort claims,SupplierRepositoryPort suppliers,ProductRepositoryPort products,StockLedger ledger,TransactionBoundary transactions){return new SupplierClaimService(claims,suppliers,products,ledger,transactions);}
  @Bean PhotoUseCase photoUseCase(PhotoRepositoryPort photos,FileStoragePort files,ProductRepositoryPort products,GoodsReceiptRepositoryPort receipts,ServiceCallRepositoryPort calls,TransactionBoundary transactions){return new PhotoService(photos,files,products,receipts,calls,transactions);}
  @Bean ServicoFotosAtendimento servicoFotosAtendimento(PhotoUseCase fotos){return new ServicoFotosAtendimento(fotos);}
  /** Uma implementação, duas portas de entrada: quem só despacha técnicos não enxerga o resto. */
  @Bean FieldServiceService fieldService(ServiceCallRepositoryPort calls,EmployeeRepositoryPort employees,ClientRepositoryPort clients,ProductRepositoryPort products,StockLedger ledger,TransactionBoundary transactions,UnidadeSerieRepositoryPort unidades){return new FieldServiceService(calls,employees,clients,products,ledger,transactions,unidades);}
}
