package br.com.estoque.domain.purchasing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Recebimento de uma NF-e com várias linhas. Nasce como RASCUNHO a partir do XML; linhas de códigos ainda
 * desconhecidos precisam ser vinculadas a um item. Na conferência, cada linha pode ter exceções (faltou, voltou para
 * garantia, NF errada): só o que foi realmente recebido entra no estoque e cada exceção vira uma {@link SupplierClaim}.
 * Uma linha também pode ser a reposição de uma pendência anterior (claimId).
 */
public final class GoodsReceipt {
  public enum Status { RASCUNHO, CONFIRMADO }

  /** Exceção da conferência, na unidade da NF. serials: unidades defeituosas que voltaram (só GARANTIA). */
  public record Issue(SupplierClaim.Type type,BigDecimal quantity,List<String> serials,String note){
    public Issue{
      if(type==null)throw new IllegalArgumentException("Informe o tipo da exceção.");
      if(quantity==null||quantity.signum()<=0)throw new IllegalArgumentException("A quantidade da exceção deve ser maior que zero.");
      serials=normalize(serials);
      if(type!=SupplierClaim.Type.GARANTIA&&!serials.isEmpty())throw new IllegalArgumentException("Só itens enviados para garantia têm números de série na exceção.");
    }
  }

  /** productId e factor ficam nulos até a linha ser vinculada; serials = unidades que entraram no estoque. */
  public record Line(int number,String supplierCode,String description,String supplierUnit,BigDecimal supplierQuantity,BigDecimal supplierUnitCost,
                     Long productId,BigDecimal factor,List<String> serials,List<Issue> issues,Long claimId){
    public Line{serials=List.copyOf(serials);issues=List.copyOf(issues);}
    public boolean mapped(){return productId!=null;}
    public BigDecimal issuedQuantity(){return issues.stream().map(Issue::quantity).reduce(BigDecimal.ZERO,BigDecimal::add);}
    public BigDecimal receivedQuantity(){return supplierQuantity.subtract(issuedQuantity());}
    public BigDecimal stockQuantity(){return mapped()?receivedQuantity().multiply(factor):null;}
    public BigDecimal stockUnitCost(){return mapped()?supplierUnitCost.divide(factor,6,RoundingMode.HALF_EVEN):null;}
    public BigDecimal total(){return supplierQuantity.multiply(supplierUnitCost);}
    private Line with(Long productId,BigDecimal factor,List<String> serials,List<Issue> issues,Long claimId){
      return new Line(number,supplierCode,description,supplierUnit,supplierQuantity,supplierUnitCost,productId,factor,serials,issues,claimId);
    }
  }

  private final Long id, supplierId;
  private final String accessKey, number, series, xmlStorageKey, receivedBy;
  private final LocalDateTime issuedAt, receivedAt;
  private final Status status;
  private final List<Line> lines;

  private GoodsReceipt(Long id,Long supplierId,String accessKey,String number,String series,LocalDateTime issuedAt,String xmlStorageKey,Status status,LocalDateTime receivedAt,String receivedBy,List<Line> lines){
    if(supplierId==null)throw new IllegalArgumentException("Fornecedor é obrigatório.");
    if(lines==null||lines.isEmpty())throw new IllegalArgumentException("Recebimento sem itens.");
    this.id=id;this.supplierId=supplierId;this.accessKey=accessKey;this.number=number;this.series=series;this.issuedAt=issuedAt;this.xmlStorageKey=xmlStorageKey;
    this.status=status;this.receivedAt=receivedAt;this.receivedBy=receivedBy;this.lines=List.copyOf(lines);
  }

  /** Cria o rascunho e já vincula as linhas cujo código o fornecedor usou antes. */
  public static GoodsReceipt fromInvoice(Long supplierId,InvoiceData nf,String xmlStorageKey,Map<String,SupplierItem> knownCodes){
    List<Line> lines=nf.lines().stream().map(l->{
      SupplierItem known=knownCodes.get(l.code());
      return new Line(l.number(),l.code(),l.description(),l.unit(),l.quantity(),l.unitCost(),known==null?null:known.productId(),known==null?null:known.factor(),List.of(),List.of(),null);
    }).toList();
    return new GoodsReceipt(null,supplierId,nf.accessKey(),nf.number(),nf.series(),nf.issuedAt(),xmlStorageKey,Status.RASCUNHO,null,null,lines);
  }
  public static GoodsReceipt restore(Long id,Long supplierId,String accessKey,String number,String series,LocalDateTime issuedAt,String xmlStorageKey,Status status,LocalDateTime receivedAt,String receivedBy,List<Line> lines){
    return new GoodsReceipt(id,supplierId,accessKey,number,series,issuedAt,xmlStorageKey,status,receivedAt,receivedBy,lines);
  }

  public GoodsReceipt map(int lineNumber,Long productId,BigDecimal factor){
    if(productId==null)throw new IllegalArgumentException("Selecione o item do estoque.");
    if(factor==null||factor.signum()<=0)throw new IllegalArgumentException("O fator de conversão deve ser maior que zero.");
    Line l=line(lineNumber);
    return with(l.with(productId,factor,List.of(),l.issues(),l.claimId()));
  }
  public GoodsReceipt serials(int lineNumber,List<String> serials){
    List<String> clean=normalize(serials);
    if(new HashSet<>(clean).size()!=clean.size())throw new IllegalArgumentException("Há números de série repetidos na linha "+lineNumber+".");
    Line l=line(lineNumber);
    return with(l.with(l.productId(),l.factor(),clean,l.issues(),l.claimId()));
  }
  /** Ex.: "1 unidade voltou para garantia", "2 não chegaram", "a NF veio com 10 mas eram 9". */
  public GoodsReceipt registerIssue(int lineNumber,Issue issue){
    Line l=line(lineNumber);
    if(l.issuedQuantity().add(issue.quantity()).compareTo(l.supplierQuantity())>0)throw new IllegalArgumentException("Linha "+lineNumber+": as exceções passam da quantidade da NF.");
    List<Issue> next=new ArrayList<>(l.issues()); next.add(issue);
    return with(l.with(l.productId(),l.factor(),l.serials(),next,l.claimId()));
  }
  public GoodsReceipt clearIssues(int lineNumber){Line l=line(lineNumber);return with(l.with(l.productId(),l.factor(),l.serials(),List.of(),l.claimId()));}
  /** Marca a linha como reposição de uma pendência (falta que chegou, retorno da garantia). */
  public GoodsReceipt fulfills(int lineNumber,Long claimId){Line l=line(lineNumber);return with(l.with(l.productId(),l.factor(),l.serials(),l.issues(),claimId));}

  /** serializedProducts: itens cujo estoque é controlado unidade a unidade. */
  public GoodsReceipt confirm(String receivedBy,Set<Long> serializedProducts){
    requireDraft();
    if(receivedBy==null||receivedBy.isBlank())throw new IllegalArgumentException("Informe quem recebeu.");
    for(Line l:lines){
      if(!l.mapped())throw new IllegalArgumentException("Vincule a linha "+l.number()+" ("+l.description()+") a um item do estoque.");
      if(serializedProducts.contains(l.productId())){
        requireSerials(l.number(),"entraram",l.serials(),l.stockQuantity());
        for(Issue i:l.issues()) if(i.type()==SupplierClaim.Type.GARANTIA) requireSerials(l.number(),"voltaram para garantia",i.serials(),i.quantity().multiply(l.factor()));
      } else if(!l.serials().isEmpty()||l.issues().stream().anyMatch(i->!i.serials().isEmpty()))
        throw new IllegalArgumentException("Linha "+l.number()+": este item não é controlado por número de série.");
    }
    return new GoodsReceipt(id,supplierId,accessKey,number,series,issuedAt,xmlStorageKey,Status.CONFIRMADO,LocalDateTime.now(),receivedBy.trim(),lines);
  }

  /** Pendências a abrir depois de confirmar, já convertidas para a unidade e o custo do estoque. */
  public List<SupplierClaim> claimsToOpen(){
    if(status!=Status.CONFIRMADO||id==null)throw new IllegalStateException("Confirme e grave o recebimento antes de abrir pendências.");
    return lines.stream().flatMap(l->l.issues().stream().map(i->SupplierClaim.open(i.type(),supplierId,l.productId(),id,i.quantity().multiply(l.factor()),l.stockUnitCost(),i.serials(),receivedBy,
      documentLabel()+" linha "+l.number()+(i.note()==null||i.note().isBlank()?"":": "+i.note())))).toList();
  }
  /** Vínculos novos para lembrar no próximo recebimento do mesmo fornecedor. */
  public List<SupplierItem> learnedLinks(){return lines.stream().filter(Line::mapped).map(l->new SupplierItem(null,supplierId,l.supplierCode(),l.productId(),l.supplierUnit(),l.factor())).toList();}
  public BigDecimal total(){return lines.stream().map(Line::total).reduce(BigDecimal.ZERO,BigDecimal::add);}
  public String documentLabel(){return "NF "+number+(series==null||series.isBlank()?"":"/"+series);}

  private static void requireSerials(int line,String what,List<String> serials,BigDecimal stockQty){
    if(stockQty.stripTrailingZeros().scale()>0)throw new IllegalArgumentException("Linha "+line+": item com número de série precisa de quantidade inteira.");
    if(serials.size()!=stockQty.intValueExact())throw new IllegalArgumentException("Linha "+line+": informe "+stockQty.intValueExact()+" números de série das unidades que "+what+" (informados: "+serials.size()+").");
  }
  private static List<String> normalize(List<String> serials){return serials==null?List.of():serials.stream().map(String::trim).filter(s->!s.isEmpty()).map(s->s.toUpperCase(Locale.ROOT)).toList();}
  private Line line(int number){requireDraft();return lines.stream().filter(l->l.number()==number).findFirst().orElseThrow(()->new IllegalArgumentException("Linha "+number+" não existe nesta NF."));}
  private GoodsReceipt with(Line changed){
    List<Line> next=lines.stream().map(l->l.number()==changed.number()?changed:l).toList();
    return new GoodsReceipt(id,supplierId,accessKey,number,series,issuedAt,xmlStorageKey,status,receivedAt,receivedBy,next);
  }
  private void requireDraft(){if(status!=Status.RASCUNHO)throw new IllegalArgumentException("Recebimento já confirmado não pode ser alterado; registre um estorno.");}

  public Long id(){return id;} public Long supplierId(){return supplierId;} public String accessKey(){return accessKey;} public String number(){return number;} public String series(){return series;}
  public LocalDateTime issuedAt(){return issuedAt;} public String xmlStorageKey(){return xmlStorageKey;} public Status status(){return status;} public LocalDateTime receivedAt(){return receivedAt;} public String receivedBy(){return receivedBy;} public List<Line> lines(){return lines;}
}
