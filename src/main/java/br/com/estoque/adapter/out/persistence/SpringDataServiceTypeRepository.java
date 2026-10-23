package br.com.estoque.adapter.out.persistence;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.List;
public interface SpringDataServiceTypeRepository extends JpaRepository<ServiceTypeJpaEntity,Long> { List<ServiceTypeJpaEntity> findByAtivoTrueOrderByNomeAsc(); }
