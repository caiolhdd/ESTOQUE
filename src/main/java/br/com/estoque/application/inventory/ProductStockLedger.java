package br.com.estoque.application.inventory;

import br.com.estoque.application.port.out.*;
import br.com.estoque.domain.catalog.*;
import br.com.estoque.domain.inventory.*;

/** Livro de estoque sobre o saldo do item; não abre transação própria. */
public final class ProductStockLedger implements StockLedger {
  private final ProductRepositoryPort products; private final StockMovementRepositoryPort movements;
  public ProductStockLedger(ProductRepositoryPort products,StockMovementRepositoryPort movements){this.products=products;this.movements=movements;}

  @Override public StockMovement post(Entry e){
    Product current=products.findById(e.productId()).orElseThrow(()->new ProductNotFoundException(e.productId()));
    if(!current.active())throw new IllegalArgumentException("Produto inativo não aceita movimentações.");
    StockMovement movement=StockMovement.register(current.id(),e.type(),e.reason(),e.quantity(),e.responsible(),e.employee(),e.originDestination(),e.document(),e.note(),e.condition());
    Product updated=movement.type()==MovementType.SAIDA?current.issue(movement.quantity())
      :e.unitCost()==null?current.receive(movement.quantity()):current.receive(movement.quantity(),e.unitCost());
    products.save(updated); return movements.append(movement);
  }
}
