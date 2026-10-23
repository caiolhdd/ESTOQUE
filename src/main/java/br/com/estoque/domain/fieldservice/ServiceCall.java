package br.com.estoque.domain.fieldservice;

import br.com.estoque.domain.catalog.ItemKind;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Atendimento: um funcionário em um cliente, com tudo que levou, devolveu e usou. */
public final class ServiceCall {
  public record Item(Long productId,BigDecimal withdrawn,BigDecimal returned,BigDecimal used){
    public BigDecimal pending(){return withdrawn.subtract(returned).subtract(used);}
  }
  private final Long id, employeeId, clientId;
  private final String description;
  private final LocalDateTime openedAt, closedAt;
  private final List<Item> items;

  private ServiceCall(Long id,Long employeeId,Long clientId,String description,LocalDateTime openedAt,LocalDateTime closedAt,List<Item> items){
    if(employeeId==null)throw new IllegalArgumentException("Selecione o funcionário.");
    if(clientId==null)throw new IllegalArgumentException("Selecione o cliente.");
    this.id=id;this.employeeId=employeeId;this.clientId=clientId;this.description=description;this.openedAt=openedAt;this.closedAt=closedAt;this.items=List.copyOf(items);
  }
  public static ServiceCall open(Long employeeId,Long clientId,String description){return new ServiceCall(null,employeeId,clientId,description,LocalDateTime.now(),null,List.of());}
  public static ServiceCall restore(Long id,Long employeeId,Long clientId,String description,LocalDateTime openedAt,LocalDateTime closedAt,List<Item> items){return new ServiceCall(id,employeeId,clientId,description,openedAt,closedAt,items);}

  public ServiceCall withdraw(Long productId,BigDecimal qty){Item i=item(productId);return with(new Item(productId,i.withdrawn().add(positive(qty)),i.returned(),i.used()));}
  public ServiceCall giveBack(Long productId,BigDecimal qty){Item i=covered(productId,qty);return with(new Item(productId,i.withdrawn(),i.returned().add(qty),i.used()));}
  public ServiceCall use(Long productId,ItemKind kind,BigDecimal qty){
    if(!kind.consumable())throw new IllegalArgumentException("Ferramenta não é consumida no cliente: registre a devolução ou ajuste de perda.");
    Item i=covered(productId,qty);return with(new Item(productId,i.withdrawn(),i.returned(),i.used().add(qty)));
  }
  public ServiceCall close(){
    requireOpen();
    if(items.stream().anyMatch(i->i.pending().signum()>0))throw new IllegalArgumentException("Há itens com o funcionário. Registre devolução ou uso antes de encerrar.");
    return new ServiceCall(id,employeeId,clientId,description,openedAt,LocalDateTime.now(),items);
  }

  private Item covered(Long productId,BigDecimal qty){Item i=item(productId);if(i.pending().compareTo(positive(qty))<0)throw new IllegalArgumentException("Quantidade maior que a pendente com o funcionário ("+i.pending()+").");return i;}
  private Item item(Long productId){requireOpen();return items.stream().filter(i->i.productId().equals(productId)).findFirst().orElse(new Item(productId,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO));}
  private ServiceCall with(Item changed){List<Item> next=new ArrayList<>(items.stream().filter(i->!i.productId().equals(changed.productId())).toList());next.add(changed);return new ServiceCall(id,employeeId,clientId,description,openedAt,closedAt,next);}
  private void requireOpen(){if(closedAt!=null)throw new IllegalArgumentException("Atendimento já encerrado.");}
  private static BigDecimal positive(BigDecimal v){if(v==null||v.signum()<=0)throw new IllegalArgumentException("A quantidade deve ser maior que zero.");return v;}

  public Long id(){return id;} public Long employeeId(){return employeeId;} public Long clientId(){return clientId;} public String description(){return description;}
  public LocalDateTime openedAt(){return openedAt;} public LocalDateTime closedAt(){return closedAt;} public boolean isOpen(){return closedAt==null;} public List<Item> items(){return items;}
}
