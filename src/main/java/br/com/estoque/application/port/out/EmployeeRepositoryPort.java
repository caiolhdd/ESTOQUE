package br.com.estoque.application.port.out;
import br.com.estoque.domain.people.Employee; import java.util.List; import java.util.Optional;
public interface EmployeeRepositoryPort { Employee save(Employee employee); Optional<Employee> findById(Long id); List<Employee> findAll(); }
