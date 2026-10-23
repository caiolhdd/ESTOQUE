package br.com.estoque.application.service;
import br.com.estoque.application.port.in.*; import br.com.estoque.application.port.out.*; import br.com.estoque.domain.catalog.*; import br.com.estoque.domain.fieldservice.ServiceCall; import br.com.estoque.domain.inventory.*; import br.com.estoque.domain.people.*; import java.math.BigDecimal; import java.util.List;
/** Retirada e devolução movimentam o estoque; uso no cliente só baixa o que está com o funcionário. */
public final class FieldServiceService implements FieldServiceUseCase {
  private final ServiceCallRepositoryPort calls; private final EmployeeRepositoryPort employees; private final ClientRepositoryPort clients; private final ProductRepositoryPort products; private final RegisterStockMovementUseCase movements; private final TransactionBoundary transactions;
  public FieldServiceService(ServiceCallRepositoryPort calls,EmployeeRepositoryPort employees,ClientRepositoryPort clients,ProductRepositoryPort products,RegisterStockMovementUseCase movements,TransactionBoundary transactions){this.calls=calls;this.employees=employees;this.clients=clients;this.products=products;this.movements=movements;this.transactions=transactions;}
  @Override public ServiceCall open(Long employeeId,Long clientId,String description){return transactions.required(()->{
    if(employeeId==null||clientId==null)throw new IllegalArgumentException("Selecione funcionário e cliente.");
    if(!employee(employeeId).active())throw new IllegalArgumentException("Funcionário inativo."); client(clientId);
    return calls.save(ServiceCall.open(employeeId,clientId,description));
  });}
  @Override public ServiceCall withdraw(Long callId,Long productId,BigDecimal quantity,String responsible){return transactions.required(()->{
    ServiceCall call=call(callId).withdraw(productId,quantity); stock(call,productId,MovementType.SAIDA,MovementReason.RETIRADA_FUNCIONARIO,quantity,responsible); return calls.save(call);
  });}
  @Override public ServiceCall giveBack(Long callId,Long productId,BigDecimal quantity,String responsible){return transactions.required(()->{
    ServiceCall call=call(callId).giveBack(productId,quantity); stock(call,productId,MovementType.ENTRADA,MovementReason.DEVOLUCAO_FUNCIONARIO,quantity,responsible); return calls.save(call);
  });}
  @Override public ServiceCall use(Long callId,Long productId,BigDecimal quantity){return transactions.required(()->{
    Product p=products.findById(productId).orElseThrow(()->new ProductNotFoundException(productId)); return calls.save(call(callId).use(productId,p.kind(),quantity));
  });}
  @Override public ServiceCall close(Long callId){return transactions.required(()->calls.save(call(callId).close()));}
  @Override public List<ServiceCall> all(){return calls.findAll();}
  private void stock(ServiceCall call,Long productId,MovementType type,MovementReason reason,BigDecimal quantity,String responsible){
    movements.execute(new RegisterStockMovementUseCase.Command(productId,type,reason,quantity,responsible,employee(call.employeeId()).name(),client(call.clientId()).name(),"Atendimento #"+call.id(),null));
  }
  private ServiceCall call(Long id){return calls.findById(id).orElseThrow(()->new IllegalArgumentException("Atendimento "+id+" não encontrado."));}
  private Employee employee(Long id){return employees.findById(id).orElseThrow(()->new IllegalArgumentException("Funcionário "+id+" não encontrado."));}
  private Client client(Long id){return clients.findById(id).orElseThrow(()->new IllegalArgumentException("Cliente "+id+" não encontrado."));}
}
