package br.com.estoque.application.service;

import br.com.estoque.application.inventory.StockLedger;
import br.com.estoque.application.port.in.ReceivingUseCase;
import br.com.estoque.application.port.out.*;
import br.com.estoque.domain.catalog.*;
import br.com.estoque.domain.inventory.*;
import br.com.estoque.domain.purchasing.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Importa a NF-e (fornecedor pelo CNPJ, XML guardado, linhas já vinculadas quando o código é conhecido) e, ao confirmar,
 * dá entrada só no que chegou, abre pendências das exceções e baixa as pendências que esta NF repõe.
 */
public final class ReceivingService implements ReceivingUseCase {
  static final int MAX_XML_BYTES=5*1024*1024;

  private final InvoiceReaderPort reader; private final FileStoragePort files; private final SupplierRepositoryPort suppliers; private final SupplierItemRepositoryPort links;
  private final GoodsReceiptRepositoryPort receipts; private final SupplierClaimRepositoryPort claims; private final ProductRepositoryPort products; private final StockLedger ledger; private final TransactionBoundary transactions;

  public ReceivingService(InvoiceReaderPort reader,FileStoragePort files,SupplierRepositoryPort suppliers,SupplierItemRepositoryPort links,GoodsReceiptRepositoryPort receipts,
                          SupplierClaimRepositoryPort claims,ProductRepositoryPort products,StockLedger ledger,TransactionBoundary transactions){
    this.reader=reader;this.files=files;this.suppliers=suppliers;this.links=links;this.receipts=receipts;this.claims=claims;this.products=products;this.ledger=ledger;this.transactions=transactions;
  }

  @Override public GoodsReceipt importInvoice(byte[] xml){
    if(xml==null||xml.length==0)throw new IllegalArgumentException("Selecione o arquivo XML da NF-e.");
    if(xml.length>MAX_XML_BYTES)throw new IllegalArgumentException("O XML passa de 5 MB; confira se é o arquivo da NF-e.");
    InvoiceData nf=reader.read(xml);
    return transactions.required(()->{
      if(receipts.existsByAccessKey(nf.accessKey()))throw new IllegalArgumentException("Esta NF-e já foi importada.");
      Supplier supplier=suppliers.findByCnpj(nf.issuerCnpj()).orElseGet(()->suppliers.save(Supplier.create(nf.issuerCnpj(),nf.issuerName(),null,null)));
      // shortcut: se o banco falhar depois daqui, o XML fica órfão na pasta; inofensivo, limpar por rotina se incomodar.
      String key=files.save("nfe","xml",xml);
      return receipts.save(GoodsReceipt.fromInvoice(supplier.id(),nf,key,links.findBySupplier(supplier.id())));
    });
  }
  @Override public GoodsReceipt map(Long id,int line,Long productId,BigDecimal factor){return transactions.required(()->{product(productId);return receipts.save(receipt(id).map(line,productId,factor));});}
  @Override public GoodsReceipt registerIssue(Long id,int line,GoodsReceipt.Issue issue){return transactions.required(()->receipts.save(receipt(id).registerIssue(line,issue)));}
  @Override public GoodsReceipt clearIssues(Long id,int line){return transactions.required(()->receipts.save(receipt(id).clearIssues(line)));}
  @Override public GoodsReceipt fulfills(Long id,int line,Long claimId){return transactions.required(()->{
    GoodsReceipt r=receipt(id);
    if(claimId!=null)checkReplacement(r,lineOf(r,line),claim(claimId));
    return receipts.save(r.fulfills(line,claimId));
  });}

  @Override public GoodsReceipt confirm(Long id,String receivedBy){return transactions.required(()->{
    GoodsReceipt draft=receipt(id);
    Set<Long> serialized=draft.lines().stream().map(GoodsReceipt.Line::productId).filter(Objects::nonNull).distinct().filter(p->product(p).serialized()).collect(Collectors.toSet());
    if(!serialized.isEmpty())throw new IllegalArgumentException("Recebimento de itens com número de série ainda não está disponível.");
    GoodsReceipt r=receipts.save(draft.confirm(receivedBy,serialized));
    String supplierName=suppliers.findById(r.supplierId()).map(Supplier::name).orElse(null);
    for(GoodsReceipt.Line l:r.lines()){
      BigDecimal qty=l.stockQuantity();
      if(qty.signum()<=0)continue;
      if(l.claimId()==null){
        ledger.post(new StockLedger.Entry(l.productId(),MovementType.ENTRADA,MovementReason.COMPRA,qty,l.stockUnitCost(),r.receivedBy(),null,supplierName,r.documentLabel(),null));
      }else{
        SupplierClaim c=claim(l.claimId()); checkReplacement(r,l,c);
        // A reposição entra pelo custo já pago na pendência, não pelo valor da NF de remessa.
        ledger.post(new StockLedger.Entry(l.productId(),MovementType.ENTRADA,MovementReason.REPOSICAO_FORNECEDOR,qty,c.unitCost(),r.receivedBy(),null,supplierName,r.documentLabel(),"Reposição da pendência #"+c.id()));
        claims.save(c.receive(r.id(),qty,l.serials(),r.receivedBy()));
      }
    }
    r.claimsToOpen().forEach(claims::save);
    links.saveAll(r.learnedLinks());
    return r;
  });}

  @Override public Optional<GoodsReceipt> find(Long id){return receipts.findById(id);}
  @Override public List<GoodsReceipt> all(){return receipts.findAll();}
  @Override public List<Supplier> suppliers(){return suppliers.findAll();}
  @Override public byte[] invoiceXml(Long id){
    String key=receipt(id).xmlStorageKey();
    if(key==null)throw new IllegalArgumentException("Este recebimento não tem XML guardado.");
    return files.read(key);
  }

  private static void checkReplacement(GoodsReceipt r,GoodsReceipt.Line l,SupplierClaim c){
    if(c.status()!=SupplierClaim.Status.ABERTA)throw new IllegalArgumentException("A pendência #"+c.id()+" já foi encerrada.");
    if(!c.supplierId().equals(r.supplierId()))throw new IllegalArgumentException("A pendência #"+c.id()+" é de outro fornecedor.");
    if(!l.mapped())throw new IllegalArgumentException("Vincule a linha "+l.number()+" a um item antes de marcá-la como reposição.");
    if(!c.productId().equals(l.productId()))throw new IllegalArgumentException("A pendência #"+c.id()+" é de outro item.");
  }
  private static GoodsReceipt.Line lineOf(GoodsReceipt r,int n){return r.lines().stream().filter(l->l.number()==n).findFirst().orElseThrow(()->new IllegalArgumentException("Linha "+n+" não existe nesta NF."));}
  private GoodsReceipt receipt(Long id){return receipts.findById(id).orElseThrow(()->new IllegalArgumentException("Recebimento "+id+" não encontrado."));}
  private SupplierClaim claim(Long id){return claims.findById(id).orElseThrow(()->new IllegalArgumentException("Pendência "+id+" não encontrada."));}
  private Product product(Long id){if(id==null)throw new IllegalArgumentException("Selecione o item do estoque.");return products.findById(id).orElseThrow(()->new ProductNotFoundException(id));}
}
