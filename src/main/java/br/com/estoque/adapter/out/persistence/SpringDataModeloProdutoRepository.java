package br.com.estoque.adapter.out.persistence;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.List;
public interface SpringDataModeloProdutoRepository extends JpaRepository<ModeloProdutoJpaEntity,Long> { List<ModeloProdutoJpaEntity> findByProdutoIdAndAtivoTrueOrderByNomeAsc(Long produtoId); List<ModeloProdutoJpaEntity> findByProdutoIdOrderByNomeAsc(Long produtoId); boolean existsByProdutoIdAndNomeIgnoreCaseAndIdNot(Long produtoId,String nome,Long id); }
