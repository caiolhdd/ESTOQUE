package br.com.estoque.adapter.out.persistence;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.List;
public interface SpringDataAuditoriaRepository extends JpaRepository<AuditoriaJpaEntity,Long> { List<AuditoriaJpaEntity> findByEntidadeAndEntidadeIdOrderByAlteradoEmDesc(String entidade,Long entidadeId); List<AuditoriaJpaEntity> findTop200ByOrderByAlteradoEmDesc(); }
