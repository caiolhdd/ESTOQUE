package br.com.estoque.application.service;

import br.com.estoque.application.port.in.GerenciarProdutoUseCase;
import br.com.estoque.application.port.out.ManufacturerRepositoryPort;
import br.com.estoque.application.port.out.ProductRepositoryPort;
import br.com.estoque.application.port.out.TransactionBoundary;
import br.com.estoque.domain.catalog.DuplicateSkuException;
import br.com.estoque.domain.catalog.Manufacturer;
import br.com.estoque.domain.catalog.Product;

/** Mantém o cadastro do produto sem misturar operações de estoque. */
public final class GerenciarProdutoService implements GerenciarProdutoUseCase {
  private final ProductRepositoryPort produtos;
  private final ManufacturerRepositoryPort fabricantes;
  private final TransactionBoundary transacoes;

  public GerenciarProdutoService(ProductRepositoryPort produtos, ManufacturerRepositoryPort fabricantes,
                                 TransactionBoundary transacoes) {
    this.produtos = produtos;
    this.fabricantes = fabricantes;
    this.transacoes = transacoes;
  }

  @Override public Product atualizar(Long id, Dados dados) {
    return transacoes.required(() -> {
      Product atual = produtos.findById(id).orElseThrow(() -> new IllegalArgumentException("Item não encontrado."));
      String codigo = dados.codigo() == null || dados.codigo().isBlank() ? atual.sku() : dados.codigo().trim();
      if (!codigo.equalsIgnoreCase(atual.sku()) && produtos.existsBySku(codigo)) {
        throw new DuplicateSkuException(codigo);
      }
      return produtos.save(atual.editarCadastro(codigo, dados.nome(), dados.categoria(), dados.unidade(),
        dados.estoqueMinimo(), dados.tipoItem(), dados.controlaSerie(), fabricante(dados.fabricante())));
    });
  }

  @Override public Product desativar(Long id) {
    return transacoes.required(() -> produtos.save(produtos.findById(id)
      .orElseThrow(() -> new IllegalArgumentException("Item não encontrado.")).desativar()));
  }

  @Override public Product reativar(Long id) {
    return transacoes.required(() -> produtos.save(produtos.findById(id)
      .orElseThrow(() -> new IllegalArgumentException("Item não encontrado.")).reativar()));
  }

  private Manufacturer fabricante(String nome) {
    if (nome == null || nome.isBlank()) return null;
    return fabricantes.findByName(Manufacturer.normalize(nome))
      .orElseGet(() -> fabricantes.save(new Manufacturer(null, nome)));
  }

  private static String obrigatorio(String valor, String campo) {
    if (valor == null || valor.isBlank()) throw new IllegalArgumentException(campo + " é obrigatório.");
    return valor.trim();
  }
}
