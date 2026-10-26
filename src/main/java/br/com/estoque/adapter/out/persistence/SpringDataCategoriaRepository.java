package br.com.estoque.adapter.out.persistence;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.List; import java.util.Optional;
public interface SpringDataCategoriaRepository extends JpaRepository<CategoriaJpaEntity,Long> { List<CategoriaJpaEntity> findAllByOrderByNomeAsc(); Optional<CategoriaJpaEntity> findByNomeIgnoreCase(String nome); }
