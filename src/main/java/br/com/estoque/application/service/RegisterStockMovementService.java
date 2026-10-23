package br.com.estoque.application.service;
import br.com.estoque.application.port.in.RegisterStockMovementUseCase; import br.com.estoque.application.port.out.*; import br.com.estoque.domain.catalog.*; import br.com.estoque.domain.inventory.*;
public final class RegisterStockMovementService implements RegisterStockMovementUseCase {
  private final ProductRepositoryPort products; private final StockMovementRepositoryPort movements; private final TransactionBoundary transactions;
  public RegisterStockMovementService(ProductRepositoryPort products,StockMovementRepositoryPort movements,TransactionBoundary transactions){this.products=products;this.movements=movements;this.transactions=transactions;}
  @Override public StockMovement execute(Command command){return transactions.required(()->{
    if(command==null)throw new IllegalArgumentException("Dados do movimento são obrigatórios.");
    Product current=products.findById(command.productId()).orElseThrow(()->new ProductNotFoundException(command.productId()));
    if(!current.active())throw new IllegalArgumentException("Produto inativo não aceita movimentações.");
    if(command.reason()==MovementReason.LEGADO)throw new IllegalArgumentException("Selecione um motivo válido para o movimento.");
    StockMovement movement=StockMovement.register(current.id(),command.type(),command.reason(),command.quantity(),command.responsible(),command.employee(),command.originDestination(),command.document(),command.note());
    Product updated=movement.type()==MovementType.ENTRADA?current.receive(movement.quantity()):current.issue(movement.quantity());
    products.save(updated); return movements.append(movement);
  });}
}
