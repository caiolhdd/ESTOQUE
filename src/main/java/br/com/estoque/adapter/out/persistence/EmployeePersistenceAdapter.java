package br.com.estoque.adapter.out.persistence;
import br.com.estoque.application.port.out.EmployeeRepositoryPort; import br.com.estoque.domain.people.Employee; import org.springframework.stereotype.Repository; import java.util.List; import java.util.Optional;
@Repository class EmployeePersistenceAdapter implements EmployeeRepositoryPort {
  private final SpringDataEmployeeRepository repository; EmployeePersistenceAdapter(SpringDataEmployeeRepository repository){this.repository=repository;}
  @Override public Employee save(Employee e){return toDomain(repository.save(new EmployeeJpaEntity(e.id(),e.name(),e.phone(),e.active(),e.tecnico())));}
  @Override public Optional<Employee> findById(Long id){return repository.findById(id).map(EmployeePersistenceAdapter::toDomain);}
  @Override public List<Employee> findAll(){return repository.findAll().stream().map(EmployeePersistenceAdapter::toDomain).toList();}
  static Employee toDomain(EmployeeJpaEntity e){return new Employee(e.id(),e.name(),e.phone(),e.active(),e.tecnico());}
}
