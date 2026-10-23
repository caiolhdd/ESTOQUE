package br.com.estoque.adapter.out.persistence;
import br.com.estoque.application.port.out.ServiceCallRepositoryPort; import br.com.estoque.domain.fieldservice.ServiceCall; import org.springframework.data.domain.Sort; import org.springframework.stereotype.Repository; import java.util.List; import java.util.Optional;
@Repository class ServiceCallPersistenceAdapter implements ServiceCallRepositoryPort {
  private final SpringDataServiceCallRepository calls; private final SpringDataEmployeeRepository employees; private final SpringDataClientRepository clients;
  ServiceCallPersistenceAdapter(SpringDataServiceCallRepository calls,SpringDataEmployeeRepository employees,SpringDataClientRepository clients){this.calls=calls;this.employees=employees;this.clients=clients;}
  @Override public ServiceCall save(ServiceCall s){
    List<ServiceCallJpaEntity.Item> items=s.items().stream().map(i->new ServiceCallJpaEntity.Item(i.productId(),i.assignedEmployeeId(),i.withdrawn(),i.returned(),i.used())).toList();
    return toDomain(calls.save(new ServiceCallJpaEntity(s.id(),employees.getReferenceById(s.employeeId()),clients.getReferenceById(s.clientId()),s.dataAtendimento(),s.tipo(),s.description(),s.openedAt(),s.closedAt(),items,s.employeeIds())));
  }
  @Override public Optional<ServiceCall> findById(Long id){return calls.findById(id).map(ServiceCallPersistenceAdapter::toDomain);}
  @Override public List<ServiceCall> findAll(){return calls.findAll(Sort.by(Sort.Direction.DESC,"openedAt")).stream().map(ServiceCallPersistenceAdapter::toDomain).toList();}
  private static ServiceCall toDomain(ServiceCallJpaEntity e){
    return ServiceCall.restore(e.id(),e.team().isEmpty()?List.of(e.employee().id()):e.team(),e.client().id(),e.dataAtendimento(),e.tipo(),e.description(),e.openedAt(),e.closedAt(),e.items().stream().map(i->new ServiceCall.Item(i.productId,i.assignedEmployeeId,i.withdrawn,i.returned,i.used)).toList());
  }
}
