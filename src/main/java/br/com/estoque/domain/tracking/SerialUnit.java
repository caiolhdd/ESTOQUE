package br.com.estoque.domain.tracking;

import java.util.Locale;

/**
 * Uma unidade física de um item controlado por número de série (ex.: a furadeira SN 4471).
 * Ciclo: EM_ESTOQUE → COM_TECNICO → (EM_ESTOQUE | NO_CLIENTE); EM_ESTOQUE → EM_GARANTIA → (volta ou é trocada por outra);
 * BAIXADO encerra a vida da unidade.
 */
public final class SerialUnit {
  public enum Status { EM_ESTOQUE, COM_TECNICO, NO_CLIENTE, EM_GARANTIA, BAIXADO }

  private final Long id, productId, receiptId, serviceCallId, claimId;
  private final String serialNumber;
  private final Status status;

  private SerialUnit(Long id,Long productId,String serialNumber,Status status,Long receiptId,Long serviceCallId,Long claimId){
    if(productId==null)throw new IllegalArgumentException("Item é obrigatório.");
    this.id=id;this.productId=productId;this.serialNumber=clean(serialNumber);this.status=status;this.receiptId=receiptId;this.serviceCallId=serviceCallId;this.claimId=claimId;
  }
  /** receiptId nulo = unidade que já estava no estoque antes do sistema (cadastro inicial). */
  public static SerialUnit received(Long productId,String serialNumber,Long receiptId){return new SerialUnit(null,productId,serialNumber,Status.EM_ESTOQUE,receiptId,null,null);}
  /** Chegou com defeito na conferência e voltou direto ao fornecedor: nunca entrou no estoque. */
  public static SerialUnit receivedDefective(Long productId,String serialNumber,Long receiptId,Long claimId){return new SerialUnit(null,productId,serialNumber,Status.EM_GARANTIA,receiptId,null,requireClaim(claimId));}
  public static SerialUnit restore(Long id,Long productId,String serialNumber,Status status,Long receiptId,Long serviceCallId,Long claimId){return new SerialUnit(id,productId,serialNumber,status,receiptId,serviceCallId,claimId);}

  public SerialUnit checkOut(Long serviceCallId){
    require(Status.EM_ESTOQUE,"não está no estoque");
    if(serviceCallId==null)throw new IllegalArgumentException("Atendimento é obrigatório.");
    return to(Status.COM_TECNICO,serviceCallId,claimId);
  }
  public SerialUnit giveBack(){require(Status.COM_TECNICO,"não está com um técnico");return to(Status.EM_ESTOQUE,null,claimId);}
  /** Fica no cliente do atendimento; serviceCallId registra onde foi instalada. */
  public SerialUnit install(){require(Status.COM_TECNICO,"não está com um técnico");return to(Status.NO_CLIENTE,serviceCallId,claimId);}
  public SerialUnit sendToWarranty(Long claimId){require(Status.EM_ESTOQUE,"não está no estoque");return to(Status.EM_GARANTIA,null,requireClaim(claimId));}
  /** O fornecedor consertou e devolveu a mesma unidade. Se mandou outra, esta é baixada e a nova entra com received(). */
  public SerialUnit backFromWarranty(){require(Status.EM_GARANTIA,"não está em garantia");return to(Status.EM_ESTOQUE,null,claimId);}
  public SerialUnit writeOff(){if(status==Status.BAIXADO)throw new IllegalArgumentException("Unidade "+serialNumber+" já foi baixada.");return to(Status.BAIXADO,serviceCallId,claimId);}
  /** Corrige um número digitado errado; a unicidade (item + número) é verificada pelo repositório. */
  public SerialUnit correctSerial(String newSerial){return new SerialUnit(id,productId,newSerial,status,receiptId,serviceCallId,claimId);}

  private void require(Status expected,String problem){if(status!=expected)throw new IllegalArgumentException("Unidade "+serialNumber+" "+problem+" (situação: "+status+").");}
  private SerialUnit to(Status next,Long call,Long claim){return new SerialUnit(id,productId,serialNumber,next,receiptId,call,claim);}
  private static Long requireClaim(Long claimId){if(claimId==null)throw new IllegalArgumentException("Garantia precisa de uma pendência com o fornecedor.");return claimId;}
  private static String clean(String s){if(s==null||s.isBlank())throw new IllegalArgumentException("Número de série é obrigatório.");return s.trim().toUpperCase(Locale.ROOT);}

  public Long id(){return id;} public Long productId(){return productId;} public String serialNumber(){return serialNumber;} public Status status(){return status;}
  public Long receiptId(){return receiptId;} public Long serviceCallId(){return serviceCallId;} public Long claimId(){return claimId;}
}
