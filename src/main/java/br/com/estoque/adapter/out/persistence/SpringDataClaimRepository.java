package br.com.estoque.adapter.out.persistence;
import br.com.estoque.adapter.out.persistence.PurchasingJpaEntities.ClaimRow; import org.springframework.data.jpa.repository.JpaRepository;
public interface SpringDataClaimRepository extends JpaRepository<ClaimRow,Long> {}
