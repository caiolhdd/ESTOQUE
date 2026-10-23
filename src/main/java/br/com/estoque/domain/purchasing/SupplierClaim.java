package br.com.estoque.domain.purchasing;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Pendência com o fornecedor: algo da NF que não entrou no estoque e ainda precisa ser resolvido.
 * FALTA: não chegou. GARANTIA: chegou com defeito ou deu defeito e voltou ao fornecedor. ERRO_NF: a NF estava errada.
 * Quantidades e custo já estão na unidade do estoque. A reposição que chega depois é associada aqui (arrivals).
 */
public final class SupplierClaim {
  public enum Type { FALTA, GARANTIA, ERRO_NF }
  public enum Status { ABERTA, RESOLVIDA, CANCELADA }
  public enum Resolution { REPOSTO, CREDITO }
  /** Uma chegada que repõe (parte d)a pendência; serials são as unidades que entraram no lugar. */
  public record Arrival(Long receiptId,BigDecimal quantity,List<String> serials,LocalDateTime at,String by){
    public Arrival{serials=List.copyOf(serials);}
  }

  private final Long id, supplierId, productId, receiptId;
  private final Type type;
  private final BigDecimal quantity, unitCost;
  private final List<String> serials;
  private final LocalDateTime openedAt;
  private final String openedBy, note;
  private final Status status;
  private final Resolution resolution;
  private final String closingNote;
  private final List<Arrival> arrivals;

  private SupplierClaim(Long id,Type type,Long supplierId,Long productId,Long receiptId,BigDecimal quantity,BigDecimal unitCost,List<String> serials,
                        LocalDateTime openedAt,String openedBy,String note,Status status,Resolution resolution,String closingNote,List<Arrival> arrivals){
    if(type==null||supplierId==null||productId==null)throw new IllegalArgumentException("Tipo, fornecedor e item são obrigatórios.");
    if(quantity==null||quantity.signum()<=0)throw new IllegalArgumentException("A quantidade da pendência deve ser maior que zero.");
    if(unitCost==null||unitCost.signum()<0)throw new IllegalArgumentException("Custo inválido.");
    if(openedBy==null||openedBy.isBlank())throw new IllegalArgumentException("Informe quem registrou a pendência.");
    this.id=id;this.type=type;this.supplierId=supplierId;this.productId=productId;this.receiptId=receiptId;this.quantity=quantity;this.unitCost=unitCost;
    this.serials=normalize(serials);this.openedAt=openedAt;this.openedBy=openedBy.trim();this.note=note;this.status=status;this.resolution=resolution;this.closingNote=closingNote;this.arrivals=List.copyOf(arrivals);
  }
  /** receiptId nulo = garantia de algo que já estava no estoque ou em campo. serials = unidades enviadas ao fornecedor. */
  public static SupplierClaim open(Type type,Long supplierId,Long productId,Long receiptId,BigDecimal quantity,BigDecimal unitCost,List<String> serials,String openedBy,String note){
    return new SupplierClaim(null,type,supplierId,productId,receiptId,quantity,unitCost,serials,LocalDateTime.now(),openedBy,note,Status.ABERTA,null,null,List.of());
  }
  public static SupplierClaim restore(Long id,Type type,Long supplierId,Long productId,Long receiptId,BigDecimal quantity,BigDecimal unitCost,List<String> serials,
                                      LocalDateTime openedAt,String openedBy,String note,Status status,Resolution resolution,String closingNote,List<Arrival> arrivals){
    return new SupplierClaim(id,type,supplierId,productId,receiptId,quantity,unitCost,serials,openedAt,openedBy,note,status,resolution,closingNote,arrivals);
  }

  /** Associa uma chegada a esta pendência ("isto é o retorno da garantia #12"). Fecha sozinha quando tudo chegou. */
  public SupplierClaim receive(Long receiptId,BigDecimal qty,List<String> replacementSerials,String by){
    requireOpen();
    if(qty==null||qty.signum()<=0)throw new IllegalArgumentException("A quantidade recebida deve ser maior que zero.");
    if(qty.compareTo(pending())>0)throw new IllegalArgumentException("Chegou mais do que o pendente ("+pending()+").");
    if(by==null||by.isBlank())throw new IllegalArgumentException("Informe quem recebeu.");
    List<Arrival> next=new ArrayList<>(arrivals); next.add(new Arrival(receiptId,qty,normalize(replacementSerials),LocalDateTime.now(),by.trim()));
    boolean done=received(next).compareTo(quantity)==0;
    return new SupplierClaim(id,type,supplierId,productId,this.receiptId,quantity,unitCost,serials,openedAt,openedBy,note,done?Status.RESOLVIDA:Status.ABERTA,done?Resolution.REPOSTO:null,closingNote,next);
  }
  /** O fornecedor abateu/devolveu o valor em vez de repor o que falta. */
  public SupplierClaim settleWithCredit(String closingNote){requireOpen();return close(Status.RESOLVIDA,Resolution.CREDITO,closingNote);}
  public SupplierClaim cancel(String closingNote){requireOpen();return close(Status.CANCELADA,null,closingNote);}

  public BigDecimal received(){return received(arrivals);}
  public BigDecimal pending(){return quantity.subtract(received());}

  private static BigDecimal received(List<Arrival> list){return list.stream().map(Arrival::quantity).reduce(BigDecimal.ZERO,BigDecimal::add);}
  private SupplierClaim close(Status s,Resolution r,String closing){
    if(closing==null||closing.isBlank())throw new IllegalArgumentException("Explique como a pendência foi encerrada.");
    return new SupplierClaim(id,type,supplierId,productId,receiptId,quantity,unitCost,serials,openedAt,openedBy,note,s,r,closing.trim(),arrivals);
  }
  private void requireOpen(){if(status!=Status.ABERTA)throw new IllegalArgumentException("Pendência já encerrada.");}
  private static List<String> normalize(List<String> serials){return serials==null?List.of():serials.stream().map(String::trim).filter(s->!s.isEmpty()).map(s->s.toUpperCase(Locale.ROOT)).toList();}

  public Long id(){return id;} public Type type(){return type;} public Long supplierId(){return supplierId;} public Long productId(){return productId;} public Long receiptId(){return receiptId;}
  public BigDecimal quantity(){return quantity;} public BigDecimal unitCost(){return unitCost;} public List<String> serials(){return serials;} public LocalDateTime openedAt(){return openedAt;}
  public String openedBy(){return openedBy;} public String note(){return note;} public Status status(){return status;} public Resolution resolution(){return resolution;} public String closingNote(){return closingNote;} public List<Arrival> arrivals(){return arrivals;}
}
