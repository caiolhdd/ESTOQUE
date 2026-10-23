package br.com.estoque.adapter.out.persistence;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SpringDataEmployeeRepository extends JpaRepository<EmployeeJpaEntity,Long> {}
