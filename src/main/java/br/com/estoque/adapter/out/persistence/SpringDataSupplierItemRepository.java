package br.com.estoque.adapter.out.persistence;
import br.com.estoque.adapter.out.persistence.PurchasingJpaEntities.SupplierItemRow; import org.springframework.data.jpa.repository.JpaRepository; import java.util.List; import java.util.Optional;
public interface SpringDataSupplierItemRepository extends JpaRepository<SupplierItemRow,Long> { List<SupplierItemRow> findBySupplierId(Long supplierId); Optional<SupplierItemRow> findBySupplierIdAndSupplierCode(Long supplierId,String supplierCode); }
