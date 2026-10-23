package br.com.estoque.domain.purchasing;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

class GoodsReceiptTest {
  private static final Cnpj CNPJ=new Cnpj("11.222.333/0001-81");
  private static InvoiceData nf(){
    return new InvoiceData("3".repeat(44),"123","1",LocalDateTime.of(2026,10,1,9,0),CNPJ,"Distribuidora X",List.of(
      new InvoiceData.Line(1,"DJ-32","Disjuntor 32A","789","CX",new BigDecimal("2"),new BigDecimal("150.00")),
      new InvoiceData.Line(2,"CAM-4","Câmera IP 4MP",null,"UN",new BigDecimal("2"),new BigDecimal("400.00"))));
  }

  @Test void knownCodesAreLinkedAndConvertedToStockUnits(){
    var known=Map.of("DJ-32",SupplierItem.link(7L,"DJ-32",10L,"CX",new BigDecimal("10")));
    GoodsReceipt r=GoodsReceipt.fromInvoice(7L,nf(),"nfe/123.xml",known);
    var line=r.lines().get(0);
    assertEquals(0,new BigDecimal("20").compareTo(line.stockQuantity()));
    assertEquals(0,new BigDecimal("15").compareTo(line.stockUnitCost()));
    assertFalse(r.lines().get(1).mapped());
    assertEquals(0,new BigDecimal("1100").compareTo(r.total()));
    assertEquals("NF 123/1",r.documentLabel());
  }
  @Test void confirmRequiresEveryLineLinked(){
    GoodsReceipt r=GoodsReceipt.fromInvoice(7L,nf(),null,Map.of());
    assertThrows(IllegalArgumentException.class,()->r.confirm("Ana",Set.of()));
  }
  @Test void serializedLinesNeedOneSerialPerUnit(){
    GoodsReceipt r=GoodsReceipt.fromInvoice(7L,nf(),null,Map.of()).map(1,10L,new BigDecimal("10")).map(2,20L,BigDecimal.ONE);
    assertThrows(IllegalArgumentException.class,()->r.confirm("Ana",Set.of(20L)));
    assertThrows(IllegalArgumentException.class,()->r.serials(2,List.of("sn1","SN1")));
    GoodsReceipt ok=r.serials(2,List.of("sn-1"," sn-2 ")).confirm("Ana",Set.of(20L));
    assertEquals(GoodsReceipt.Status.CONFIRMADO,ok.status());
    assertEquals(List.of("SN-1","SN-2"),ok.lines().get(1).serials());
    assertEquals(2,ok.learnedLinks().size());
    assertThrows(IllegalArgumentException.class,()->ok.map(1,11L,BigDecimal.ONE));
  }
  @Test void serialsOnNonSerializedItemAreRejected(){
    GoodsReceipt r=GoodsReceipt.fromInvoice(7L,nf(),null,Map.of()).map(1,10L,BigDecimal.TEN).map(2,20L,BigDecimal.ONE).serials(1,List.of("X"));
    assertThrows(IllegalArgumentException.class,()->r.confirm("Ana",Set.of()));
  }
  @Test void cnpjChecksDigitsIncludingAlphanumeric(){
    assertEquals("11.222.333/0001-81",CNPJ.formatted());
    assertEquals("12ABC34501DE35",new Cnpj("12.ABC.345/01DE-35").value());
    assertThrows(IllegalArgumentException.class,()->new Cnpj("11.222.333/0001-82"));
    assertThrows(IllegalArgumentException.class,()->new Cnpj("11111111111111"));
  }
}
