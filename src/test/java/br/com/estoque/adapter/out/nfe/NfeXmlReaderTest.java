package br.com.estoque.adapter.out.nfe;

import br.com.estoque.domain.purchasing.InvoiceData;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

class NfeXmlReaderTest {
  private static final String KEY="35261011222333000181550010000001231000001234";
  static final String NFE="""
    <?xml version="1.0" encoding="UTF-8"?>
    <nfeProc xmlns="http://www.portalfiscal.inf.br/nfe" versao="4.00"><NFe><infNFe Id="NFe%s" versao="4.00">
      <ide><nNF>123</nNF><serie>1</serie><dhEmi>2026-10-01T09:30:00-03:00</dhEmi></ide>
      <emit><CNPJ>11222333000181</CNPJ><xNome>Distribuidora Elétrica Ltda</xNome></emit>
      <det nItem="1"><prod><cProd>DJ-32</cProd><cEAN>7891234567895</cEAN><xProd>Disjuntor 32A</xProd><uCom>CX</uCom><qCom>2.0000</qCom><vUnCom>150.0000000000</vUnCom></prod></det>
      <det nItem="2"><prod><cProd>CAB-5</cProd><cEAN>SEM GTIN</cEAN><xProd>Cabo PP 3x2,5</xProd><uCom>M</uCom><qCom>100.5</qCom><vUnCom>4.9</vUnCom></prod></det>
    </infNFe></NFe></nfeProc>""".formatted(KEY);

  private final NfeXmlReader reader=new NfeXmlReader();

  @Test void readsHeaderIssuerAndLines(){
    InvoiceData nf=reader.read(NFE.strip().getBytes(StandardCharsets.UTF_8));
    assertEquals(KEY,nf.accessKey());
    assertEquals("123",nf.number());
    assertEquals("1",nf.series());
    assertEquals(LocalDateTime.of(2026,10,1,9,30),nf.issuedAt());
    assertEquals("11222333000181",nf.issuerCnpj().value());
    assertEquals("Distribuidora Elétrica Ltda",nf.issuerName());
    assertEquals(2,nf.lines().size());
    var cable=nf.lines().get(1);
    assertEquals("CAB-5",cable.code());
    assertNull(cable.ean());
    assertEquals(0,new BigDecimal("100.5").compareTo(cable.quantity()));
    assertEquals(0,new BigDecimal("4.9").compareTo(cable.unitCost()));
  }
  @Test void rejectsDoctypeSoExternalEntitiesNeverLoad(){
    String xxe="<?xml version=\"1.0\"?><!DOCTYPE x [<!ENTITY e SYSTEM \"file:///etc/passwd\">]><NFe><infNFe Id=\"NFe1\"><emit><xNome>&e;</xNome></emit></infNFe></NFe>";
    var e=assertThrows(IllegalArgumentException.class,()->reader.read(xxe.getBytes(StandardCharsets.UTF_8)));
    assertEquals("O arquivo não é um XML válido.",e.getMessage());
  }
  @Test void rejectsFilesThatAreNotNfe(){
    assertThrows(IllegalArgumentException.class,()->reader.read("<pedido/>".getBytes(StandardCharsets.UTF_8)));
    assertThrows(IllegalArgumentException.class,()->reader.read("não é xml".getBytes(StandardCharsets.UTF_8)));
    assertThrows(IllegalArgumentException.class,()->reader.read(NFE.strip().replace("<qCom>2.0000</qCom>","<qCom>dois</qCom>").getBytes(StandardCharsets.UTF_8)));
  }
}
