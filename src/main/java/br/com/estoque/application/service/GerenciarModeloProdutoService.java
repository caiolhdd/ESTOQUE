package br.com.estoque.application.service;

import br.com.estoque.application.port.in.GerenciarModeloProdutoUseCase;
import br.com.estoque.application.port.out.ModeloProdutoRepositoryPort;
import br.com.estoque.application.port.out.ProductRepositoryPort;
import br.com.estoque.application.port.out.TransactionBoundary;
import br.com.estoque.domain.catalog.ModeloProduto;
import java.util.List;

public final class GerenciarModeloProdutoService implements GerenciarModeloProdutoUseCase {
  private final ModeloProdutoRepositoryPort modelos; private final ProductRepositoryPort produtos; private final TransactionBoundary transacoes;
  public GerenciarModeloProdutoService(ModeloProdutoRepositoryPort modelos,ProductRepositoryPort produtos,TransactionBoundary transacoes){this.modelos=modelos;this.produtos=produtos;this.transacoes=transacoes;}
  @Override public ModeloProduto criar(Long produtoId,String nome,String descricao){return transacoes.required(()->{produto(produtoId);if(modelos.existsByProdutoIdAndNomeIgnoreCase(produtoId,nome,null))throw new IllegalArgumentException("Já existe um modelo com este nome neste produto.");return modelos.save(ModeloProduto.criar(produtoId,nome,descricao));});}
  @Override public ModeloProduto atualizar(Long id,String nome,String descricao){return transacoes.required(()->{ModeloProduto atual=modelo(id);if(modelos.existsByProdutoIdAndNomeIgnoreCase(atual.produtoId(),nome,id))throw new IllegalArgumentException("Já existe um modelo com este nome neste produto.");return modelos.save(atual.editar(nome,descricao));});}
  @Override public ModeloProduto desativar(Long id){return transacoes.required(()->modelos.save(modelo(id).desativar()));}
  @Override public ModeloProduto reativar(Long id){return transacoes.required(()->modelos.save(modelo(id).reativar()));}
  @Override public List<ModeloProduto> listar(Long produtoId){return modelos.findByProdutoId(produtoId);}
  @Override public List<ModeloProduto> listarTodos(){return modelos.findAll();}
  private ModeloProduto modelo(Long id){return modelos.findById(id).orElseThrow(()->new IllegalArgumentException("Modelo não encontrado."));}
  private void produto(Long id){if(id==null||produtos.findById(id).isEmpty())throw new IllegalArgumentException("Produto não encontrado.");}
}
