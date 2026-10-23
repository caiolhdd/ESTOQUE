package br.com.estoque.adapter.out.persistence;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.List;
public interface SpringDataFotoUnidadeSerializadaRepository extends JpaRepository<FotoUnidadeSerializadaJpaEntity,Long>{List<FotoUnidadeSerializadaJpaEntity> findByUnidadeIdOrderByEnviadaEmDesc(Long unidadeId);}
