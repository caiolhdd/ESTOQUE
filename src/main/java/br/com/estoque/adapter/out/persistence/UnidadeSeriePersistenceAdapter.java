package br.com.estoque.adapter.out.persistence;
import br.com.estoque.application.port.out.UnidadeSerieRepositoryPort; import org.springframework.stereotype.Repository; import java.util.Optional;
@Repository class UnidadeSeriePersistenceAdapter implements UnidadeSerieRepositoryPort {
  private final SpringDataUnidadeSerializadaRepository repository; UnidadeSeriePersistenceAdapter(SpringDataUnidadeSerializadaRepository repository){this.repository=repository;}
  @Override public Optional<Long> buscar(Long produtoId,String numeroSerie){return repository.findByProdutoIdAndNumeroSerieIgnoreCase(produtoId,numeroSerie).map(UnidadeSerializadaJpaEntity::getId);}
  @Override public String situacao(Long id){return repository.findById(id).map(UnidadeSerializadaJpaEntity::getSituacao).orElse(null);}
  @Override public void cadastrar(Long produtoId,Long modeloId,String numeroSerie){var u=new UnidadeSerializadaJpaEntity(produtoId,numeroSerie);u.definirModelo(modeloId);repository.save(u);}
  @Override public void definirSituacao(Long id,String situacao){var u=repository.findById(id).orElseThrow();u.definirSituacao(situacao);repository.save(u);}
}
