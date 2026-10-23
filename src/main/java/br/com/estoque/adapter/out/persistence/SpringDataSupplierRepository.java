package br.com.estoque.adapter.out.persistence;
import br.com.estoque.adapter.out.persistence.PurchasingJpaEntities.SupplierRow; import org.springframework.data.jpa.repository.JpaRepository; import java.util.Optional;
public interface SpringDataSupplierRepository extends JpaRepository<SupplierRow,Long> { Optional<SupplierRow> findByCnpj(String cnpj); }
