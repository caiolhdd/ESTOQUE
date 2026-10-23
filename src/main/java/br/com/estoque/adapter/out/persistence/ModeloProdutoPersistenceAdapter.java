package br.com.estoque.adapter.out.persistence;

import br.com.estoque.application.port.out.ModeloProdutoRepositoryPort;
import br.com.estoque.domain.catalog.ModeloProduto;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository class ModeloProdutoPersistenceAdapter implements ModeloProdutoRepositoryPort {
  private final SpringDataModeloProdutoRepository repository;
  ModeloProdutoPersistenceAdapter(SpringDataModeloProdutoRepository repository){this.repository=repository;}
  @Override public Optional<ModeloProduto> findById(Long id){return repository.findById(id).map(ModeloProdutoPersistenceAdapter::toDomain);}
  @Override public List<ModeloProduto> findByProdutoId(Long produtoId){return repository.findByProdutoIdOrderByNomeAsc(produtoId).stream().map(ModeloProdutoPersistenceAdapter::toDomain).toList();}
  @Override public List<ModeloProduto> findAll(){return repository.findAll().stream().map(ModeloProdutoPersistenceAdapter::toDomain).toList();}
  @Override public ModeloProduto save(ModeloProduto m){return toDomain(repository.save(new ModeloProdutoJpaEntity(m.id(),m.produtoId(),m.nome(),m.descricao(),m.fotoPadrao(),m.estoqueAtual(),m.ativo())));}
  @Override public boolean existsByProdutoIdAndNomeIgnoreCase(Long produtoId,String nome,Long ignorarId){return repository.existsByProdutoIdAndNomeIgnoreCaseAndIdNot(produtoId,nome,ignorarId==null?0L:ignorarId);}
  static ModeloProduto toDomain(ModeloProdutoJpaEntity e){return ModeloProduto.restaurar(e.getId(),e.getProdutoId(),e.getNome(),e.getDescricao(),e.getFotoPadrao(),e.getEstoqueAtual(),e.isAtivo());}
}
