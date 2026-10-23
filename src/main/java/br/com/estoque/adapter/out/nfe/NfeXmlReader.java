package br.com.estoque.adapter.out.nfe;

import br.com.estoque.application.port.out.InvoiceReaderPort;
import br.com.estoque.domain.purchasing.Cnpj;
import br.com.estoque.domain.purchasing.InvoiceData;
import org.springframework.stereotype.Component;
import org.w3c.dom.*;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;
import javax.xml.XMLConstants;
import javax.xml.parsers.*;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Lê nfeProc/NFe/infNFe (layout 4.00, com ou sem o envelope de autorização). O XML vem de fora, então DTD e entidades
 * externas são proibidas (XXE e "billion laughs"). Não confere a assinatura digital: a NF é tratada como declaração do fornecedor.
 */
@Component
class NfeXmlReader implements InvoiceReaderPort {
  @Override public InvoiceData read(byte[] xml){
    Element inf=(Element)parse(xml).getElementsByTagNameNS("*","infNFe").item(0);
    if(inf==null)throw new IllegalArgumentException("O arquivo não contém uma NF-e (infNFe).");
    try{
      String id=inf.getAttribute("Id");
      Element ide=child(inf,"ide"), emit=child(inf,"emit");
      String cnpj=text(emit,"CNPJ");
      if(cnpj==null)throw new IllegalArgumentException("A NF-e não tem CNPJ do emitente (emitente pessoa física não é aceito).");
      List<InvoiceData.Line> lines=new ArrayList<>();
      for(Element det:children(inf,"det")){
        Element prod=child(det,"prod");
        String ean=text(prod,"cEAN");
        lines.add(new InvoiceData.Line(Integer.parseInt(det.getAttribute("nItem")),text(prod,"cProd"),text(prod,"xProd"),
          ean==null||ean.equalsIgnoreCase("SEM GTIN")?null:ean,text(prod,"uCom"),decimal(prod,"qCom"),decimal(prod,"vUnCom")));
      }
      return new InvoiceData(id.startsWith("NFe")?id.substring(3):id,text(ide,"nNF"),text(ide,"serie"),issuedAt(ide),new Cnpj(cnpj),text(emit,"xNome"),lines);
    }catch(NumberFormatException|DateTimeParseException e){
      throw new IllegalArgumentException("Valor inválido no XML da NF-e: "+e.getMessage());
    }
  }

  private static Document parse(byte[] xml){
    try{
      DocumentBuilderFactory f=DocumentBuilderFactory.newInstance();
      f.setNamespaceAware(true);
      f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
      f.setFeature("http://xml.org/sax/features/external-general-entities",false);
      f.setFeature("http://xml.org/sax/features/external-parameter-entities",false);
      f.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd",false);
      f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING,true);
      f.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD,"");
      f.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA,"");
      f.setXIncludeAware(false);
      f.setExpandEntityReferences(false);
      DocumentBuilder b=f.newDocumentBuilder();
      b.setErrorHandler(new DefaultHandler()); // fatal error vira exceção sem imprimir no console
      return b.parse(new ByteArrayInputStream(xml));
    }catch(ParserConfigurationException e){throw new IllegalStateException(e);}
    catch(SAXException|IOException e){throw new IllegalArgumentException("O arquivo não é um XML válido.");}
  }
  private static LocalDateTime issuedAt(Element ide){
    String dh=text(ide,"dhEmi");
    if(dh!=null)return OffsetDateTime.parse(dh).toLocalDateTime();
    String d=text(ide,"dEmi"); // layouts antigos (2.00)
    return d==null?null:LocalDate.parse(d).atStartOfDay();
  }
  private static BigDecimal decimal(Element parent,String name){String t=text(parent,name);if(t==null)throw new NumberFormatException(name+" ausente");return new BigDecimal(t);}
  private static String text(Element parent,String name){Element e=child(parent,name);if(e==null)return null;String t=e.getTextContent().trim();return t.isEmpty()?null:t;}
  private static Element child(Element parent,String name){
    if(parent==null)throw new IllegalArgumentException("XML da NF-e incompleto.");
    for(Node n=parent.getFirstChild();n!=null;n=n.getNextSibling()) if(n instanceof Element e&&name.equals(e.getLocalName()))return e;
    return null;
  }
  private static List<Element> children(Element parent,String name){
    List<Element> out=new ArrayList<>();
    for(Node n=parent.getFirstChild();n!=null;n=n.getNextSibling()) if(n instanceof Element e&&name.equals(e.getLocalName()))out.add(e);
    return out;
  }
}
