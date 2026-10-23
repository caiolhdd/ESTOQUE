package br.com.estoque.application.service;

import br.com.estoque.application.inventory.StockLedger;
import br.com.estoque.application.port.out.*;
import br.com.estoque.domain.catalog.*;
import br.com.estoque.domain.inventory.*;
import br.com.estoque.domain.purchasing.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** Fluxo de recebimento com portas em memória: sem banco, sem Spring. */
class ReceivingServiceTest {
  private static final Cnpj CNPJ=new Cnpj("11222333000181");

  static class Mem<T>{final Map<Long,T> rows=new LinkedHashMap<>();long seq;}
  final List<StockLedger.Entry> posted=new ArrayList<>();
  final Mem<Supplier> suppliers=new Mem<>(); final Mem<GoodsReceipt> receipts=new Mem<>(); final Mem<SupplierClaim> claims=new Mem<>();
  final Map<String,SupplierItem> links=new HashMap<>();
  final Map<Long,Product> products=new HashMap<>(Map.of(
    10L,Product.restore(10L,"DJ","Disjuntor",null,"UN",BigDecimal.ZERO,BigDecimal.ZERO,true,ItemKind.PECA,false,BigDecimal.ZERO,null),
    20L,Product.restore(20L,"CAM","Câmera",null,"UN",BigDecimal.ZERO,BigDecimal.ZERO,true,ItemKind.EQUIPAMENTO,false,BigDecimal.ZERO,null)));
  InvoiceData next;

  final ReceivingService service=new ReceivingService(
    xml->next,
    new FileStoragePort(){public String save(String f,String e,byte[] c){return f+"/x."+e;} public byte[] read(String k){return new byte[0];} public void delete(String k){}},
    new SupplierRepositoryPort(){
      public Supplier save(Supplier s){long id=s.id()!=null?s.id():++suppliers.seq;Supplier saved=new Supplier(id,s.cnpj(),s.name(),s.phone(),s.email());suppliers.rows.put(id,saved);return saved;}
      public Optional<Supplier> findById(Long id){return Optional.ofNullable(suppliers.rows.get(id));}
      public Optional<Supplier> findByCnpj(Cnpj c){return suppliers.rows.values().stream().filter(s->s.cnpj().equals(c)).findFirst();}
      public List<Supplier> findAll(){return List.copyOf(suppliers.rows.values());}},
    new SupplierItemRepositoryPort(){
      public Map<String,SupplierItem> findBySupplier(Long id){return Map.copyOf(links);}
      public void saveAll(List<SupplierItem> l){l.forEach(x->links.put(x.supplierCode(),x));}},
    new GoodsReceiptRepositoryPort(){
      public GoodsReceipt save(GoodsReceipt r){long id=r.id()!=null?r.id():++receipts.seq;GoodsReceipt s=GoodsReceipt.restore(id,r.supplierId(),r.accessKey(),r.number(),r.series(),r.issuedAt(),r.xmlStorageKey(),r.status(),r.receivedAt(),r.receivedBy(),r.lines());receipts.rows.put(id,s);return s;}
      public Optional<GoodsReceipt> findById(Long id){return Optional.ofNullable(receipts.rows.get(id));}
      public List<GoodsReceipt> findAll(){return List.copyOf(receipts.rows.values());}
      public boolean existsByAccessKey(String k){return receipts.rows.values().stream().anyMatch(r->r.accessKey().equals(k));}},
    new SupplierClaimRepositoryPort(){
      public SupplierClaim save(SupplierClaim c){long id=c.id()!=null?c.id():++claims.seq;SupplierClaim s=SupplierClaim.restore(id,c.type(),c.supplierId(),c.productId(),c.receiptId(),c.quantity(),c.unitCost(),c.serials(),c.openedAt(),c.openedBy(),c.note(),c.status(),c.resolution(),c.closingNote(),c.arrivals());claims.rows.put(id,s);return s;}
      public Optional<SupplierClaim> findById(Long id){return Optional.ofNullable(claims.rows.get(id));}
      public List<SupplierClaim> findAll(){return List.copyOf(claims.rows.values());}},
    new ProductRepositoryPort(){
      public Optional<Product> findById(Long id){return Optional.ofNullable(products.get(id));}
      public List<Product> findAll(){return List.copyOf(products.values());}
      public Product save(Product p){products.put(p.id(),p);return p;}
      public boolean existsBySku(String sku){return false;}
      public long countActive(){return products.size();}},
    entry->{posted.add(entry);return null;},
    new TransactionBoundary(){public <T> T required(java.util.function.Supplier<T> work){return work.get();}});

  private static InvoiceData nf(String number,BigDecimal camQty){
    return new InvoiceData(number.repeat(44).substring(0,44),number,"1",LocalDateTime.of(2026,10,1,9,0),CNPJ,"Distribuidora",List.of(
      new InvoiceData.Line(1,"DJ-32","Disjuntor 32A",null,"CX",new BigDecimal("2"),new BigDecimal("150")),
      new InvoiceData.Line(2,"CAM-4","Câmera IP",null,"UN",camQty,new BigDecimal("400"))));
  }

  @Test void firstInvoiceTeachesLinksAndOpensClaimsForWhatDidNotArrive(){
    next=nf("1",new BigDecimal("4"));
    GoodsReceipt r=service.importInvoice(new byte[]{1});
    assertEquals(1,suppliers.rows.size());
    assertFalse(r.lines().get(0).mapped());

    service.map(r.id(),1,10L,new BigDecimal("10"));
    service.map(r.id(),2,20L,BigDecimal.ONE);
    service.registerIssue(r.id(),2,new GoodsReceipt.Issue(SupplierClaim.Type.GARANTIA,BigDecimal.ONE,List.of(),"não liga"));
    service.confirm(r.id(),"Ana");

    assertEquals(2,posted.size());
    assertEquals(0,new BigDecimal("20").compareTo(posted.get(0).quantity()));
    assertEquals(0,new BigDecimal("15").compareTo(posted.get(0).unitCost()));
    assertEquals(0,new BigDecimal("3").compareTo(posted.get(1).quantity()));
    assertEquals("NF 1/1",posted.get(1).document());
    assertEquals(MovementReason.COMPRA,posted.get(1).reason());
    SupplierClaim claim=claims.rows.values().iterator().next();
    assertEquals(SupplierClaim.Type.GARANTIA,claim.type());
    assertEquals("Ana",claim.openedBy());
    assertEquals(2,links.size());
  }

  @Test void replacementInLaterInvoiceClosesTheClaimAtTheOriginalCost(){
    firstInvoiceTeachesLinksAndOpensClaimsForWhatDidNotArrive();
    posted.clear();
    Long claimId=claims.rows.keySet().iterator().next();

    next=nf("2",BigDecimal.ONE);
    GoodsReceipt r=service.importInvoice(new byte[]{1});
    assertTrue(r.lines().stream().allMatch(GoodsReceipt.Line::mapped),"códigos já conhecidos são vinculados sozinhos");
    assertThrows(IllegalArgumentException.class,()->service.fulfills(r.id(),1,claimId),"pendência é de outro item");
    service.fulfills(r.id(),2,claimId);
    service.confirm(r.id(),"Bruno");

    StockLedger.Entry replacement=posted.get(1);
    assertEquals(MovementReason.REPOSICAO_FORNECEDOR,replacement.reason());
    assertEquals(0,new BigDecimal("400").compareTo(replacement.unitCost()));
    SupplierClaim closed=claims.rows.get(claimId);
    assertEquals(SupplierClaim.Resolution.REPOSTO,closed.resolution());
    assertEquals(r.id(),closed.arrivals().get(0).receiptId());
    assertEquals("Bruno",closed.arrivals().get(0).by());
  }

  @Test void sameInvoiceCannotBeImportedTwice(){
    next=nf("3",BigDecimal.ONE);
    service.importInvoice(new byte[]{1});
    assertThrows(IllegalArgumentException.class,()->service.importInvoice(new byte[]{1}));
    assertThrows(IllegalArgumentException.class,()->service.importInvoice(new byte[0]));
  }
}
