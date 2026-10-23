package br.com.estoque.application.port.in;

import br.com.estoque.domain.catalog.ModeloProduto;
import java.util.List;

public interface GerenciarModeloProdutoUseCase {
  ModeloProduto criar(Long produtoId,String nome,String descricao);
  ModeloProduto atualizar(Long id,String nome,String descricao);
  ModeloProduto desativar(Long id);
  ModeloProduto reativar(Long id);
  List<ModeloProduto> listar(Long produtoId);
  List<ModeloProduto> listarTodos();
}
