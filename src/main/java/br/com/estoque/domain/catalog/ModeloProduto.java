package br.com.estoque.domain.catalog;

import java.math.BigDecimal;

/** Variante comercial/física de um produto. O saldo do produto é a soma dos modelos. */
public final class ModeloProduto {
  private final Long id, produtoId;
  private final String nome, descricao, fotoPadrao;
  private final BigDecimal estoqueAtual;
  private final boolean ativo;

  private ModeloProduto(Long id, Long produtoId, String nome, String descricao, String fotoPadrao,
                        BigDecimal estoqueAtual, boolean ativo) {
    if (produtoId == null) throw new IllegalArgumentException("Produto do modelo é obrigatório.");
    if (nome == null || nome.isBlank()) throw new IllegalArgumentException("Nome do modelo é obrigatório.");
    if (estoqueAtual == null || estoqueAtual.signum() < 0) throw new IllegalArgumentException("Saldo do modelo não pode ser negativo.");
    this.id=id; this.produtoId=produtoId; this.nome=nome.trim(); this.descricao=descricao;
    this.fotoPadrao=fotoPadrao; this.estoqueAtual=estoqueAtual; this.ativo=ativo;
  }
  public static ModeloProduto criar(Long produtoId,String nome,String descricao){return new ModeloProduto(null,produtoId,nome,descricao,null,BigDecimal.ZERO,true);}
  public static ModeloProduto restaurar(Long id,Long produtoId,String nome,String descricao,String fotoPadrao,BigDecimal estoqueAtual,boolean ativo){return new ModeloProduto(id,produtoId,nome,descricao,fotoPadrao,estoqueAtual,ativo);}
  public ModeloProduto editar(String novoNome,String novaDescricao){return restaurar(id,produtoId,novoNome,novaDescricao,fotoPadrao,estoqueAtual,ativo);}
  public ModeloProduto comFoto(String novaFoto){return restaurar(id,produtoId,nome,descricao,novaFoto,estoqueAtual,ativo);}
  public ModeloProduto ajustarSaldo(BigDecimal novoSaldo){return restaurar(id,produtoId,nome,descricao,fotoPadrao,novoSaldo,ativo);}
  public ModeloProduto desativar(){return restaurar(id,produtoId,nome,descricao,fotoPadrao,estoqueAtual,false);}
  public ModeloProduto reativar(){return restaurar(id,produtoId,nome,descricao,fotoPadrao,estoqueAtual,true);}
  public Long id(){return id;} public Long produtoId(){return produtoId;} public String nome(){return nome;} public String descricao(){return descricao;}
  public String fotoPadrao(){return fotoPadrao;} public BigDecimal estoqueAtual(){return estoqueAtual;} public boolean ativo(){return ativo;}
}
