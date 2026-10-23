package br.com.estoque.adapter.out.persistence;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.List;
public interface SpringDataUnidadeSerializadaRepository extends JpaRepository<UnidadeSerializadaJpaEntity,Long>{List<UnidadeSerializadaJpaEntity> findByProdutoIdOrderByNumeroSerieAsc(Long produtoId);}
