package br.com.estoque.application.port.out;

import br.com.estoque.domain.catalog.ModeloProduto;
import java.util.List;
import java.util.Optional;

public interface ModeloProdutoRepositoryPort {
  Optional<ModeloProduto> findById(Long id);
  List<ModeloProduto> findByProdutoId(Long produtoId);
  List<ModeloProduto> findAll();
  ModeloProduto save(ModeloProduto modelo);
  boolean existsByProdutoIdAndNomeIgnoreCase(Long produtoId,String nome,Long ignorarId);
}
