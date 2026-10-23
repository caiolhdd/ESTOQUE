package br.com.estoque.application.inventory;

import br.com.estoque.application.port.out.*;
import br.com.estoque.domain.catalog.*;
import br.com.estoque.domain.inventory.*;

/** Livro de estoque sobre o saldo do item; não abre transação própria. */
public final class ProductStockLedger implements StockLedger {
  private final ProductRepositoryPort products; private final ModeloProdutoRepositoryPort modelos; private final StockMovementRepositoryPort movements;
  public ProductStockLedger(ProductRepositoryPort products,ModeloProdutoRepositoryPort modelos,StockMovementRepositoryPort movements){this.products=products;this.modelos=modelos;this.movements=movements;}

  @Override public StockMovement post(Entry e){
    Product current=products.findById(e.productId()).orElseThrow(()->new ProductNotFoundException(e.productId()));
    if(!current.active())throw new IllegalArgumentException("Produto inativo não aceita movimentações.");
    if(e.modeloId()!=null){ModeloProduto modelo=modelos.findById(e.modeloId()).orElseThrow(()->new IllegalArgumentException("Modelo não encontrado."));if(!modelo.produtoId().equals(current.id()))throw new IllegalArgumentException("O modelo não pertence ao produto selecionado.");if(!modelo.ativo())throw new IllegalArgumentException("Modelo inativo não aceita movimentações.");modelo=modelo.ajustarSaldo(e.type()==MovementType.SAIDA?modelo.estoqueAtual().subtract(e.quantity()):modelo.estoqueAtual().add(e.quantity()));modelos.save(modelo);}
    StockMovement movement=StockMovement.register(current.id(),e.modeloId(),e.type(),e.reason(),e.quantity(),e.responsible(),e.employee(),e.originDestination(),e.document(),e.note(),e.condition(),e.occurredAt());
    Product updated=movement.type()==MovementType.SAIDA?current.issue(movement.quantity())
      :e.unitCost()==null?current.receive(movement.quantity()):current.receive(movement.quantity(),e.unitCost());
    products.save(updated); return movements.append(movement);
  }
}
