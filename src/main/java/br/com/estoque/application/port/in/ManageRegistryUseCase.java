package br.com.estoque.application.port.in;
import br.com.estoque.domain.people.*; import java.util.List;
public interface ManageRegistryUseCase { Employee createEmployee(String name,String phone,boolean tecnico); Employee alternarTecnico(Long id); Client createClient(String name,String document,String address,String phone); Client updateClient(Long id,String name,String document,String address,String phone); void deleteClient(Long id); List<Employee> employees(); List<Client> clients(); }
