package br.com.estoque.domain.purchasing;

import br.com.estoque.domain.tracking.SerialUnit;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class SupplierClaimTest {
  private static final BigDecimal ONE=BigDecimal.ONE, TWO=new BigDecimal("2");

  private static GoodsReceipt confirmedWithIssues(){
    InvoiceData nf=new InvoiceData("3".repeat(44),"50","1",LocalDateTime.of(2026,10,1,9,0),new Cnpj("11222333000181"),"Distribuidora",List.of(
      new InvoiceData.Line(1,"CAM-4","Câmera IP",null,"UN",new BigDecimal("4"),new BigDecimal("400")),
      new InvoiceData.Line(2,"CABO","Cabo de rede",null,"CX",new BigDecimal("3"),new BigDecimal("100"))));
    GoodsReceipt draft=GoodsReceipt.fromInvoice(7L,nf,null,Map.of()).map(1,20L,ONE).map(2,30L,new BigDecimal("10"))
      .registerIssue(1,new GoodsReceipt.Issue(SupplierClaim.Type.GARANTIA,ONE,List.of("sn-bad"),"não liga"))
      .registerIssue(2,new GoodsReceipt.Issue(SupplierClaim.Type.FALTA,ONE,List.of(),null))
      .serials(1,List.of("sn-1","sn-2","sn-3"));
    GoodsReceipt confirmed=draft.confirm("Ana",Set.of(20L));
    return GoodsReceipt.restore(99L,confirmed.supplierId(),confirmed.accessKey(),confirmed.number(),confirmed.series(),confirmed.issuedAt(),null,confirmed.status(),confirmed.receivedAt(),confirmed.receivedBy(),confirmed.lines());
  }

  @Test void onlyWhatArrivedEntersAndEachIssueBecomesAClaim(){
    GoodsReceipt r=confirmedWithIssues();
    assertEquals(0,new BigDecimal("3").compareTo(r.lines().get(0).stockQuantity()));
    assertEquals(0,new BigDecimal("20").compareTo(r.lines().get(1).stockQuantity()));
    List<SupplierClaim> claims=r.claimsToOpen();
    assertEquals(2,claims.size());
    SupplierClaim warranty=claims.get(0), missing=claims.get(1);
    assertEquals(List.of("SN-BAD"),warranty.serials());
    assertEquals(0,new BigDecimal("400").compareTo(warranty.unitCost()));
    assertEquals(0,new BigDecimal("10").compareTo(missing.quantity()));
    assertEquals(0,new BigDecimal("10").compareTo(missing.unitCost()));
    assertEquals(99L,missing.receiptId());
  }
  @Test void issuesCannotExceedTheInvoiceAndSerialsMustMatch(){
    InvoiceData nf=new InvoiceData("3".repeat(44),"51",null,null,new Cnpj("11222333000181"),"D",List.of(new InvoiceData.Line(1,"C","Câmera",null,"UN",TWO,BigDecimal.TEN)));
    GoodsReceipt d=GoodsReceipt.fromInvoice(7L,nf,null,Map.of()).map(1,20L,ONE);
    assertThrows(IllegalArgumentException.class,()->d.registerIssue(1,new GoodsReceipt.Issue(SupplierClaim.Type.FALTA,new BigDecimal("3"),null,null)));
    assertThrows(IllegalArgumentException.class,()->new GoodsReceipt.Issue(SupplierClaim.Type.FALTA,ONE,List.of("X"),null));
    GoodsReceipt withWarranty=d.registerIssue(1,new GoodsReceipt.Issue(SupplierClaim.Type.GARANTIA,ONE,List.of(),null)).serials(1,List.of("A"));
    assertThrows(IllegalArgumentException.class,()->withWarranty.confirm("Ana",Set.of(20L)));
    assertThrows(IllegalStateException.class,d::claimsToOpen);
  }
  @Test void laterArrivalIsLinkedAsTheReturnOfTheClaim(){
    SupplierClaim claim=SupplierClaim.open(SupplierClaim.Type.FALTA,7L,30L,99L,new BigDecimal("10"),BigDecimal.TEN,null,"Ana",null);
    SupplierClaim partial=claim.receive(120L,new BigDecimal("4"),null,"Bruno");
    assertEquals(SupplierClaim.Status.ABERTA,partial.status());
    assertEquals(0,new BigDecimal("6").compareTo(partial.pending()));
    assertThrows(IllegalArgumentException.class,()->partial.receive(121L,new BigDecimal("7"),null,"Bruno"));
    SupplierClaim done=partial.receive(121L,new BigDecimal("6"),null,"Bruno");
    assertEquals(SupplierClaim.Resolution.REPOSTO,done.resolution());
    assertEquals(120L,done.arrivals().get(0).receiptId());
    assertThrows(IllegalArgumentException.class,()->done.cancel("x"));
    assertEquals(SupplierClaim.Resolution.CREDITO,claim.settleWithCredit("Fornecedor abateu na próxima NF").resolution());
  }
  @Test void serialUnitGoesToWarrantyAndCanBeCorrected(){
    SerialUnit u=SerialUnit.received(20L,"sn-1",99L);
    assertThrows(IllegalArgumentException.class,()->u.sendToWarranty(null));
    SerialUnit away=u.sendToWarranty(5L);
    assertEquals(SerialUnit.Status.EM_GARANTIA,away.status());
    assertThrows(IllegalArgumentException.class,()->away.checkOut(1L));
    assertEquals(SerialUnit.Status.EM_ESTOQUE,away.backFromWarranty().status());
    assertEquals("SN-11",u.correctSerial(" sn-11 ").serialNumber());
    assertEquals(SerialUnit.Status.EM_GARANTIA,SerialUnit.receivedDefective(20L,"x",99L,5L).status());
  }
}
