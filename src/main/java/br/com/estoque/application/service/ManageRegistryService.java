package br.com.estoque.application.service;
import br.com.estoque.application.port.in.ManageRegistryUseCase; import br.com.estoque.application.port.out.*; import br.com.estoque.domain.people.*; import java.util.List;
public final class ManageRegistryService implements ManageRegistryUseCase {
  private final EmployeeRepositoryPort employees; private final ClientRepositoryPort clients; private final TransactionBoundary transactions;
  public ManageRegistryService(EmployeeRepositoryPort employees,ClientRepositoryPort clients,TransactionBoundary transactions){this.employees=employees;this.clients=clients;this.transactions=transactions;}
  @Override public Employee createEmployee(String name,String phone,boolean tecnico){return transactions.required(()->employees.save(Employee.create(name,phone,tecnico)));}
  @Override public Employee alternarTecnico(Long id){return transactions.required(()->{Employee e=employees.findById(id).orElseThrow(()->new IllegalArgumentException("Funcionário não encontrado."));return employees.save(new Employee(e.id(),e.name(),e.phone(),e.active(),!e.tecnico()));});}
  @Override public Client createClient(String name,String document,String address,String phone){return transactions.required(()->clients.save(Client.create(name,document,address,phone)));}
  @Override public Client updateClient(Long id,String name,String document,String address,String phone){return transactions.required(()->clients.save(new Client(id,name,document,address,phone)));}
  @Override public void deleteClient(Long id){transactions.required(()->{clients.deleteById(id);return null;});}
  @Override public List<Employee> employees(){return employees.findAll();}
  @Override public List<Client> clients(){return clients.findAll();}
}
