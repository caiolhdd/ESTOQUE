package br.com.estoque.adapter.out.persistence;
import br.com.estoque.domain.inventory.MovementType; import org.springframework.data.jpa.repository.JpaRepository; import org.springframework.data.domain.Pageable; import java.util.List;
public interface SpringDataMovementRepository extends JpaRepository<MovementJpaEntity,Long> { List<MovementJpaEntity> findAllByOrderByOccurredAtDesc(); List<MovementJpaEntity> findByOrderByOccurredAtDesc(Pageable page); List<MovementJpaEntity> findTop20ByOrderByOccurredAtDesc(); long countByType(MovementType type); }
