package br.com.estoque.adapter.out.persistence;
import br.com.estoque.domain.inventory.MovementType; import org.springframework.data.jpa.repository.JpaRepository; import java.util.List; import java.util.Optional;
public interface SpringDataMotivoMovimentoRepository extends JpaRepository<MotivoMovimentoJpaEntity,Long> {
  List<MotivoMovimentoJpaEntity> findAllByOrderByTipoAscNomeAsc(); List<MotivoMovimentoJpaEntity> findByAtivoTrueOrderByNomeAsc(); List<MotivoMovimentoJpaEntity> findByAtivoTrueAndTipoOrderByNomeAsc(MovementType tipo);
  Optional<MotivoMovimentoJpaEntity> findByNomeIgnoreCaseAndTipo(String nome,MovementType tipo);
}
