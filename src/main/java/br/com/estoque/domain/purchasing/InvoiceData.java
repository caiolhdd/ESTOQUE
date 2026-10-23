package br.com.estoque.domain.purchasing;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** O que interessa de uma NF-e já lida do XML: identificação, emitente e itens (det/prod). */
public record InvoiceData(String accessKey,String number,String series,LocalDateTime issuedAt,Cnpj issuerCnpj,String issuerName,List<Line> lines){
  /** Linha da NF na unidade do fornecedor: cProd, xProd, cEAN, uCom, qCom, vUnCom. */
  public record Line(int number,String code,String description,String ean,String unit,BigDecimal quantity,BigDecimal unitCost){
    public Line{
      if(code==null||code.isBlank())throw new IllegalArgumentException("Item "+number+" da NF sem código do produto.");
      if(quantity==null||quantity.signum()<=0)throw new IllegalArgumentException("Item "+number+" da NF com quantidade inválida.");
      if(unitCost==null||unitCost.signum()<0)throw new IllegalArgumentException("Item "+number+" da NF com valor inválido.");
    }
  }
  public InvoiceData{
    if(accessKey==null||!accessKey.matches("[0-9A-Z]{44}"))throw new IllegalArgumentException("Chave de acesso da NF-e inválida.");
    if(number==null||number.isBlank())throw new IllegalArgumentException("Número da NF é obrigatório.");
    if(issuerCnpj==null)throw new IllegalArgumentException("CNPJ do emitente é obrigatório.");
    if(lines==null||lines.isEmpty())throw new IllegalArgumentException("A NF não tem itens.");
    lines=List.copyOf(lines);
  }
}
