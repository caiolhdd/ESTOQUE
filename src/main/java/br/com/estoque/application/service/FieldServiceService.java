package br.com.estoque.application.service;
import br.com.estoque.application.inventory.StockLedger; import br.com.estoque.application.port.in.*; import br.com.estoque.application.port.out.*; import br.com.estoque.domain.catalog.*; import br.com.estoque.domain.fieldservice.ServiceCall; import br.com.estoque.domain.inventory.*; import br.com.estoque.domain.people.*; import java.math.BigDecimal; import java.util.List;
/** Retirada e devolução movimentam o estoque pelo StockLedger; uso no cliente só baixa o que está com o funcionário. */
public final class FieldServiceService implements FieldServiceUseCase, DispatchTechnicianUseCase {
  private final ServiceCallRepositoryPort calls; private final EmployeeRepositoryPort employees; private final ClientRepositoryPort clients; private final ProductRepositoryPort products; private final StockLedger ledger; private final TransactionBoundary transactions;
  public FieldServiceService(ServiceCallRepositoryPort calls,EmployeeRepositoryPort employees,ClientRepositoryPort clients,ProductRepositoryPort products,StockLedger ledger,TransactionBoundary transactions){this.calls=calls;this.employees=employees;this.clients=clients;this.products=products;this.ledger=ledger;this.transactions=transactions;}

  @Override public ServiceCall open(List<Long> employeeIds,Long clientId,String description){return transactions.required(()->openCall(employeeIds,clientId,description));}
  @Override public ServiceCall dispatch(DispatchTechnicianUseCase.Command c){return transactions.required(()->{
    if(c==null)throw new IllegalArgumentException("Dados do atendimento são obrigatórios.");
    ServiceCall call=openCall(c.employeeIds(),c.clientId(),c.description());
    for(Item i:c.items()==null?List.<Item>of():c.items()) call=withdrawInto(call,i.productId(),i.quantity(),c.responsible());
    return calls.save(call);
  });}
  @Override public ServiceCall withdraw(Long callId,Long productId,BigDecimal quantity,String responsible){return transactions.required(()->calls.save(withdrawInto(call(callId),productId,quantity,responsible)));}
  @Override public ServiceCall giveBack(Long callId,Long productId,BigDecimal quantity,String responsible,ItemCondition condition){return transactions.required(()->{
    ServiceCall call=call(callId).giveBack(productId,quantity); post(call,productId,MovementType.ENTRADA,MovementReason.DEVOLUCAO_FUNCIONARIO,quantity,responsible,condition); return calls.save(call);
  });}
  @Override public ServiceCall use(Long callId,Long productId,BigDecimal quantity){return transactions.required(()->{
    Product p=products.findById(productId).orElseThrow(()->new ProductNotFoundException(productId)); return calls.save(call(callId).use(productId,p.kind(),quantity));
  });}
  @Override public ServiceCall close(Long callId){return transactions.required(()->calls.save(call(callId).close()));}
  @Override public List<ServiceCall> all(){return calls.findAll();}

  private ServiceCall openCall(List<Long> employeeIds,Long clientId,String description){
    if(employeeIds==null||employeeIds.isEmpty())throw new IllegalArgumentException("Selecione pelo menos um técnico.");
    if(clientId==null)throw new IllegalArgumentException("Selecione o cliente.");
    for(Long id:employeeIds){Employee e=employee(id);if(!e.active())throw new IllegalArgumentException(e.name()+" está inativo.");}
    client(clientId);
    return calls.save(ServiceCall.open(employeeIds,clientId,description));
  }
  private ServiceCall withdrawInto(ServiceCall call,Long productId,BigDecimal quantity,String responsible){
    if(productId==null)throw new IllegalArgumentException("Selecione o item.");
    // shortcut: itens com número de série ainda saem por quantidade; exigir as unidades quando o cadastro de séries existir.
    ServiceCall next=call.withdraw(productId,quantity); post(next,productId,MovementType.SAIDA,MovementReason.RETIRADA_FUNCIONARIO,quantity,responsible,null); return next;
  }
  private void post(ServiceCall call,Long productId,MovementType type,MovementReason reason,BigDecimal quantity,String responsible,ItemCondition condition){
    ledger.post(new StockLedger.Entry(productId,type,reason,quantity,null,responsible,team(call),client(call.clientId()).name(),"Atendimento #"+call.id(),null,condition));
  }
  /** Nomes da equipe para o histórico (coluna de 120 caracteres). */
  private String team(ServiceCall call){String names=String.join(", ",call.employeeIds().stream().map(id->employee(id).name()).toList());return names.length()>120?names.substring(0,117)+"...":names;}
  private ServiceCall call(Long id){return calls.findById(id).orElseThrow(()->new IllegalArgumentException("Atendimento "+id+" não encontrado."));}
  private Employee employee(Long id){return employees.findById(id).orElseThrow(()->new IllegalArgumentException("Funcionário "+id+" não encontrado."));}
  private Client client(Long id){return clients.findById(id).orElseThrow(()->new IllegalArgumentException("Cliente "+id+" não encontrado."));}
}
