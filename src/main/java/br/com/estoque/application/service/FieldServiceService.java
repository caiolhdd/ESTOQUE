package br.com.estoque.application.service;
import br.com.estoque.application.inventory.StockLedger; import br.com.estoque.application.port.in.*; import br.com.estoque.application.port.out.*; import br.com.estoque.domain.catalog.*; import br.com.estoque.domain.fieldservice.ServiceCall; import br.com.estoque.domain.inventory.*; import br.com.estoque.domain.people.*; import java.math.BigDecimal; import java.util.List;
/** Retirada e devolução movimentam o estoque pelo StockLedger; uso no cliente só baixa o que está com o funcionário. */
public final class FieldServiceService implements FieldServiceUseCase, DispatchTechnicianUseCase {
  private final ServiceCallRepositoryPort calls; private final EmployeeRepositoryPort employees; private final ClientRepositoryPort clients; private final ProductRepositoryPort products; private final StockLedger ledger; private final TransactionBoundary transactions; private final UnidadeSerieRepositoryPort unidades;
  public FieldServiceService(ServiceCallRepositoryPort calls,EmployeeRepositoryPort employees,ClientRepositoryPort clients,ProductRepositoryPort products,StockLedger ledger,TransactionBoundary transactions,UnidadeSerieRepositoryPort unidades){this.unidades=unidades;this.calls=calls;this.employees=employees;this.clients=clients;this.products=products;this.ledger=ledger;this.transactions=transactions;}

  @Override public ServiceCall open(List<Long> employeeIds,Long clientId,String description){return transactions.required(()->openCall(employeeIds,clientId,description));}
  @Override public ServiceCall dispatch(DispatchTechnicianUseCase.Command c){return transactions.required(()->{
    if(c==null)throw new IllegalArgumentException("Dados do atendimento são obrigatórios.");
    ServiceCall call=openCall(c.employeeIds(),c.clientId(),c.dataAtendimento(),c.tipo(),c.description());
    for(Item i:c.items()==null?List.<Item>of():c.items()){if(products.findById(i.productId()).map(Product::serialized).orElse(false))throw new IllegalArgumentException("Itens com número de série saem pela retirada do atendimento, informando os números.");} for(Item i:c.items()==null?List.<Item>of():c.items()) call=withdrawInto(call,i.productId(),i.quantity(),c.responsible());
    return calls.save(call);
  });}
  @Override public ServiceCall withdraw(Long callId,Long productId,BigDecimal quantity,String responsible,java.time.LocalDateTime ocorridoEm){return withdraw(callId,productId,quantity,responsible,null,ocorridoEm);}
  @Override public ServiceCall withdraw(Long callId,Long productId,BigDecimal quantity,String responsible,Long assignedEmployeeId,java.time.LocalDateTime ocorridoEm){return transactions.required(()->{ServiceCall atual=call(callId);if(assignedEmployeeId!=null&&!atual.hasEmployee(assignedEmployeeId))throw new IllegalArgumentException("O técnico selecionado não pertence à equipe deste atendimento.");return calls.save(withdrawInto(atual,productId,quantity,responsible,assignedEmployeeId,ocorridoEm));});}
  @Override public ServiceCall withdraw(Long callId,Long productId,BigDecimal quantity,String responsible,Long assignedEmployeeId,java.time.LocalDateTime ocorridoEm,List<String> series){return transactions.required(()->{
    Product p=products.findById(productId).orElseThrow(()->new ProductNotFoundException(productId));
    List<Long> ids=ConferenciaSeries.conferir(unidades,p,quantity,ConferenciaSeries.normalizar(series),"EM_ESTOQUE");
    ServiceCall call=withdraw(callId,productId,quantity,responsible,assignedEmployeeId,ocorridoEm);
    ids.forEach(id->unidades.definirSituacao(id,"EM_ATENDIMENTO"));return call;});}
  @Override public ServiceCall giveBack(Long callId,Long productId,BigDecimal quantity,String responsible,Long assignedEmployeeId,ItemCondition condition,java.time.LocalDateTime ocorridoEm,List<String> series){return transactions.required(()->{
    Product p=products.findById(productId).orElseThrow(()->new ProductNotFoundException(productId));
    List<Long> ids=ConferenciaSeries.conferir(unidades,p,quantity,ConferenciaSeries.normalizar(series),"EM_ATENDIMENTO");
    ServiceCall call=giveBack(callId,productId,quantity,responsible,assignedEmployeeId,condition,ocorridoEm);
    ids.forEach(id->unidades.definirSituacao(id,"EM_ESTOQUE"));return call;});}
  @Override public ServiceCall giveBack(Long callId,Long productId,BigDecimal quantity,String responsible,ItemCondition condition,java.time.LocalDateTime ocorridoEm){return giveBack(callId,productId,quantity,responsible,null,condition,ocorridoEm);}
  @Override public ServiceCall giveBack(Long callId,Long productId,BigDecimal quantity,String responsible,Long assignedEmployeeId,ItemCondition condition,java.time.LocalDateTime ocorridoEm){return transactions.required(()->{
    ServiceCall atual=call(callId);if(assignedEmployeeId!=null&&!atual.hasEmployee(assignedEmployeeId))throw new IllegalArgumentException("O técnico selecionado não pertence à equipe deste atendimento.");ServiceCall call=atual.giveBack(productId,quantity,assignedEmployeeId); post(call,productId,MovementType.ENTRADA,MovementReason.DEVOLUCAO_FUNCIONARIO,quantity,responsible,condition,ocorridoEm); return calls.save(call);
  });}
  @Override public ServiceCall editarDevolucao(Long callId,Long productId,BigDecimal novaQuantidade,String responsible,ItemCondition condition){return transactions.required(()->{ServiceCall anterior=call(callId);var item=anterior.items().stream().filter(i->i.productId().equals(productId)).findFirst().orElseThrow();BigDecimal delta=novaQuantidade.subtract(item.returned());ServiceCall atual=anterior.editarDevolucao(productId,novaQuantidade);if(delta.signum()>0)post(atual,productId,MovementType.ENTRADA,MovementReason.AJUSTE_DEVOLUCAO,delta,responsible,condition);else if(delta.signum()<0)post(atual,productId,MovementType.SAIDA,MovementReason.AJUSTE_DEVOLUCAO,delta.abs(),responsible,null);return calls.save(atual);});}
  @Override public ServiceCall use(Long callId,Long productId,BigDecimal quantity){return transactions.required(()->{
    Product p=products.findById(productId).orElseThrow(()->new ProductNotFoundException(productId)); return calls.save(call(callId).use(productId,p.kind(),quantity));
  });}
  @Override public ServiceCall use(Long callId,Long productId,BigDecimal quantity,Long assignedEmployeeId){return transactions.required(()->{
    ServiceCall atual=call(callId);if(assignedEmployeeId!=null&&!atual.hasEmployee(assignedEmployeeId))throw new IllegalArgumentException("O técnico selecionado não pertence à equipe deste atendimento.");Product p=products.findById(productId).orElseThrow(()->new ProductNotFoundException(productId));return calls.save(atual.use(productId,p.kind(),quantity,assignedEmployeeId));
  });}
  @Override public ServiceCall close(Long callId){return transactions.required(()->calls.save(call(callId).close()));}
  @Override public ServiceCall reopen(Long callId){return transactions.required(()->calls.save(call(callId).reopen()));}
  @Override public ServiceCall editarDados(Long callId,java.time.LocalDate dataAtendimento,String tipo){return transactions.required(()->calls.save(call(callId).editarDados(dataAtendimento,tipo)));}
  @Override public List<ServiceCall> all(){return calls.findAll();}

  private ServiceCall openCall(List<Long> employeeIds,Long clientId,String description){return openCall(employeeIds,clientId,java.time.LocalDate.now(),"Não informado",description);}
  private ServiceCall openCall(List<Long> employeeIds,Long clientId,java.time.LocalDate dataAtendimento,String tipo,String description){
    if(employeeIds==null||employeeIds.isEmpty())throw new IllegalArgumentException("Selecione pelo menos um técnico.");
    if(clientId==null)throw new IllegalArgumentException("Selecione o cliente.");
    for(Long id:employeeIds){Employee e=employee(id);if(!e.active())throw new IllegalArgumentException(e.name()+" está inativo.");}
    client(clientId);
    return calls.save(ServiceCall.open(employeeIds,clientId,dataAtendimento,tipo,description));
  }
  private ServiceCall withdrawInto(ServiceCall call,Long productId,BigDecimal quantity,String responsible){return withdrawInto(call,productId,quantity,responsible,null,null);}
  private ServiceCall withdrawInto(ServiceCall call,Long productId,BigDecimal quantity,String responsible,java.time.LocalDateTime ocorridoEm){return withdrawInto(call,productId,quantity,responsible,null,ocorridoEm);}
  private ServiceCall withdrawInto(ServiceCall call,Long productId,BigDecimal quantity,String responsible,Long assignedEmployeeId,java.time.LocalDateTime ocorridoEm){
    if(productId==null)throw new IllegalArgumentException("Selecione o item.");
    // shortcut: itens com número de série ainda saem por quantidade; exigir as unidades quando o cadastro de séries existir.
    ServiceCall next=call.withdraw(productId,quantity,assignedEmployeeId); post(next,productId,MovementType.SAIDA,MovementReason.RETIRADA_FUNCIONARIO,quantity,responsible,null,ocorridoEm); return next;
  }
  private void post(ServiceCall call,Long productId,MovementType type,MovementReason reason,BigDecimal quantity,String responsible,ItemCondition condition){post(call,productId,type,reason,quantity,responsible,condition,null);}
  private void post(ServiceCall call,Long productId,MovementType type,MovementReason reason,BigDecimal quantity,String responsible,ItemCondition condition,java.time.LocalDateTime ocorridoEm){
    ledger.post(new StockLedger.Entry(productId,type,reason,quantity,null,responsible,team(call),client(call.clientId()).name(),"Atendimento #"+call.id(),null,condition,ocorridoEm));
  }
  /** Nomes da equipe para o histórico (coluna de 120 caracteres). */
  private String team(ServiceCall call){String names=String.join(", ",call.employeeIds().stream().map(id->employee(id).name()).toList());return names.length()>120?names.substring(0,117)+"...":names;}
  private ServiceCall call(Long id){return calls.findById(id).orElseThrow(()->new IllegalArgumentException("Atendimento "+id+" não encontrado."));}
  private Employee employee(Long id){return employees.findById(id).orElseThrow(()->new IllegalArgumentException("Funcionário "+id+" não encontrado."));}
  private Client client(Long id){return clients.findById(id).orElseThrow(()->new IllegalArgumentException("Cliente "+id+" não encontrado."));}
}
