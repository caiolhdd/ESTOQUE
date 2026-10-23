package br.com.estoque.adapter.out.persistence;
import br.com.estoque.adapter.out.persistence.PurchasingJpaEntities.ReceiptRow; import org.springframework.data.jpa.repository.JpaRepository;
public interface SpringDataReceiptRepository extends JpaRepository<ReceiptRow,Long> { boolean existsByAccessKey(String accessKey); }
