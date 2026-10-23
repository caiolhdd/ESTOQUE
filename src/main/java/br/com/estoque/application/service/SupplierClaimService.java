package br.com.estoque.application.service;

import br.com.estoque.application.inventory.StockLedger;
import br.com.estoque.application.port.in.SupplierClaimUseCase;
import br.com.estoque.application.port.out.*;
import br.com.estoque.domain.catalog.*;
import br.com.estoque.domain.inventory.*;
import br.com.estoque.domain.purchasing.*;
import java.math.BigDecimal;
import java.util.List;

public final class SupplierClaimService implements SupplierClaimUseCase {
  private final SupplierClaimRepositoryPort claims; private final SupplierRepositoryPort suppliers; private final ProductRepositoryPort products; private final StockLedger ledger; private final TransactionBoundary transactions;
  public SupplierClaimService(SupplierClaimRepositoryPort claims,SupplierRepositoryPort suppliers,ProductRepositoryPort products,StockLedger ledger,TransactionBoundary transactions){
    this.claims=claims;this.suppliers=suppliers;this.products=products;this.ledger=ledger;this.transactions=transactions;
  }
  @Override public SupplierClaim sendToWarranty(Long supplierId,Long productId,BigDecimal quantity,String sentBy,String note){return transactions.required(()->{
    if(supplierId==null)throw new IllegalArgumentException("Selecione o fornecedor.");
    Supplier supplier=suppliers.findById(supplierId).orElseThrow(()->new IllegalArgumentException("Fornecedor "+supplierId+" não encontrado."));
    if(productId==null)throw new IllegalArgumentException("Selecione o item.");
    Product p=products.findById(productId).orElseThrow(()->new ProductNotFoundException(productId));
    if(p.serialized())throw new IllegalArgumentException("Garantia de itens com número de série ainda não está disponível.");
    SupplierClaim claim=claims.save(SupplierClaim.open(SupplierClaim.Type.GARANTIA,supplierId,productId,null,quantity,p.averageCost(),List.of(),sentBy,note));
    ledger.post(new StockLedger.Entry(productId,MovementType.SAIDA,MovementReason.DEVOLUCAO_FORNECEDOR,quantity,null,sentBy,null,supplier.name(),"Garantia #"+claim.id(),note));
    return claim;
  });}
  @Override public SupplierClaim settleWithCredit(Long id,String note){return transactions.required(()->claims.save(claim(id).settleWithCredit(note)));}
  @Override public SupplierClaim cancel(Long id,String note){return transactions.required(()->claims.save(claim(id).cancel(note)));}
  @Override public List<SupplierClaim> all(){return claims.findAll();}
  private SupplierClaim claim(Long id){return claims.findById(id).orElseThrow(()->new IllegalArgumentException("Pendência "+id+" não encontrada."));}
}
