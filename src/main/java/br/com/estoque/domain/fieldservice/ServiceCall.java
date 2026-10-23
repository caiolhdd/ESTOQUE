package br.com.estoque.domain.fieldservice;

import br.com.estoque.domain.catalog.ItemKind;
import java.math.BigDecimal;
import java.time.LocalDateTime; import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Atendimento: um funcionário em um cliente, com tudo que levou, devolveu e usou. */
public final class ServiceCall {
  public record Item(Long productId,Long assignedEmployeeId,BigDecimal withdrawn,BigDecimal returned,BigDecimal used){
    public BigDecimal pending(){return withdrawn.subtract(returned).subtract(used);}
  }
  private final Long id, clientId; private final LocalDate dataAtendimento;
  private final List<Long> employeeIds;
  private final String tipo, description;
  private final LocalDateTime openedAt, closedAt;
  private final List<Item> items;

  private ServiceCall(Long id,List<Long> employeeIds,Long clientId,LocalDate dataAtendimento,String tipo,String description,LocalDateTime openedAt,LocalDateTime closedAt,List<Item> items){
    if(employeeIds==null||employeeIds.isEmpty()||employeeIds.stream().anyMatch(java.util.Objects::isNull))throw new IllegalArgumentException("Selecione pelo menos um técnico.");
    if(clientId==null)throw new IllegalArgumentException("Selecione o cliente.");
    this.id=id;this.employeeIds=List.copyOf(new java.util.LinkedHashSet<>(employeeIds));this.clientId=clientId;this.dataAtendimento=dataAtendimento==null?LocalDate.now():dataAtendimento;this.tipo=tipo==null||tipo.isBlank()?"Não informado":tipo.trim();this.description=description;this.openedAt=openedAt;this.closedAt=closedAt;this.items=List.copyOf(items);
  }
  /** A equipe que saiu junta; o primeiro é o responsável principal. */
  public static ServiceCall open(List<Long> employeeIds,Long clientId,String description){return new ServiceCall(null,employeeIds,clientId,LocalDate.now(),"Não informado",description,LocalDateTime.now(),null,List.of());}
  public static ServiceCall open(List<Long> employeeIds,Long clientId,LocalDate dataAtendimento,String tipo,String description){return new ServiceCall(null,employeeIds,clientId,dataAtendimento,tipo,description,LocalDateTime.now(),null,List.of());}
  public static ServiceCall open(Long employeeId,Long clientId,String description){return open(java.util.Collections.singletonList(employeeId),clientId,description);}
  public static ServiceCall restore(Long id,List<Long> employeeIds,Long clientId,LocalDate dataAtendimento,String tipo,String description,LocalDateTime openedAt,LocalDateTime closedAt,List<Item> items){return new ServiceCall(id,employeeIds,clientId,dataAtendimento,tipo,description,openedAt,closedAt,items);}

  public ServiceCall withdraw(Long productId,BigDecimal qty){return withdraw(productId,qty,null);}
  public ServiceCall withdraw(Long productId,BigDecimal qty,Long employeeId){Item i=item(productId,employeeId);return with(new Item(productId,employeeId,i.withdrawn().add(positive(qty)),i.returned(),i.used()));}
  public ServiceCall giveBack(Long productId,BigDecimal qty){return giveBack(productId,qty,null);}
  public ServiceCall giveBack(Long productId,BigDecimal qty,Long employeeId){Item i=covered(productId,qty,employeeId);return with(new Item(productId,employeeId,i.withdrawn(),i.returned().add(qty),i.used()));}
  public ServiceCall editarDevolucao(Long productId,BigDecimal novaQuantidade){Item i=itemSemExigirAberto(productId,null);BigDecimal nova=nonNegative(novaQuantidade);if(nova.compareTo(i.withdrawn().subtract(i.used()))>0)throw new IllegalArgumentException("A devolução não pode superar o que foi retirado e não foi usado.");return with(new Item(productId,i.assignedEmployeeId(),i.withdrawn(),nova,i.used()));}
  public ServiceCall use(Long productId,ItemKind kind,BigDecimal qty,Long employeeId){
    if(!kind.consumable())throw new IllegalArgumentException("Item não consumível no cliente.");
    Item i=covered(productId,qty,employeeId);return with(new Item(productId,employeeId,i.withdrawn(),i.returned(),i.used().add(qty)));
  }
  public ServiceCall use(Long productId,ItemKind kind,BigDecimal qty){
    if(!kind.consumable())throw new IllegalArgumentException("Ferramenta não é consumida no cliente: registre a devolução ou ajuste de perda.");
    Item i=covered(productId,qty,null);return with(new Item(productId,i.assignedEmployeeId(),i.withdrawn(),i.returned(),i.used().add(qty)));
  }
  public ServiceCall close(){
    requireOpen();
    if(items.stream().anyMatch(i->i.pending().signum()>0))throw new IllegalArgumentException("Há itens com o funcionário. Registre devolução ou uso antes de encerrar.");
    return new ServiceCall(id,employeeIds,clientId,dataAtendimento,tipo,description,openedAt,LocalDateTime.now(),items);
  }
  public ServiceCall reopen(){if(closedAt==null)throw new IllegalArgumentException("Atendimento já está aberto.");return new ServiceCall(id,employeeIds,clientId,dataAtendimento,tipo,description,openedAt,null,items);}
  public ServiceCall editarDados(LocalDate novaData,String novoTipo){return new ServiceCall(id,employeeIds,clientId,novaData,novoTipo,description,openedAt,closedAt,items);}

  private Item covered(Long productId,BigDecimal qty,Long employeeId){Item i=item(productId,employeeId);if(i.pending().compareTo(positive(qty))<0)throw new IllegalArgumentException("Quantidade maior que a pendente com o responsável ("+i.pending()+").");return i;}
  private Item item(Long productId){return item(productId,null);}
  private Item item(Long productId,Long employeeId){requireOpen();return items.stream().filter(i->i.productId().equals(productId)&&java.util.Objects.equals(i.assignedEmployeeId(),employeeId)).findFirst().orElse(new Item(productId,employeeId,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO));}
  private Item itemSemExigirAberto(Long productId,Long employeeId){return items.stream().filter(i->i.productId().equals(productId)&&java.util.Objects.equals(i.assignedEmployeeId(),employeeId)).findFirst().orElseThrow(()->new IllegalArgumentException("Item não encontrado neste atendimento."));}
  private ServiceCall with(Item changed){List<Item> next=new ArrayList<>(items.stream().filter(i->!(i.productId().equals(changed.productId())&&java.util.Objects.equals(i.assignedEmployeeId(),changed.assignedEmployeeId()))).toList());next.add(changed);return new ServiceCall(id,employeeIds,clientId,dataAtendimento,tipo,description,openedAt,closedAt,next);}
  private void requireOpen(){if(closedAt!=null)throw new IllegalArgumentException("Atendimento já encerrado.");}
  private static BigDecimal positive(BigDecimal v){if(v==null||v.signum()<=0)throw new IllegalArgumentException("A quantidade deve ser maior que zero.");return v;}
  private static BigDecimal nonNegative(BigDecimal v){if(v==null||v.signum()<0)throw new IllegalArgumentException("A quantidade não pode ser negativa.");return v;}

  public Long id(){return id;} public Long employeeId(){return employeeIds.get(0);} public List<Long> employeeIds(){return employeeIds;} public boolean hasEmployee(Long id){return employeeIds.contains(id);} public Long clientId(){return clientId;} public LocalDate dataAtendimento(){return dataAtendimento;} public String tipo(){return tipo;} public String description(){return description;}
  public LocalDateTime openedAt(){return openedAt;} public LocalDateTime closedAt(){return closedAt;} public boolean isOpen(){return closedAt==null;} public List<Item> items(){return items;}
}
