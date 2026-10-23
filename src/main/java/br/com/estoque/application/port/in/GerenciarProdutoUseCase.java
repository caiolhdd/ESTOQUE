package br.com.estoque.application.port.in;

import br.com.estoque.domain.catalog.ItemKind;
import br.com.estoque.domain.catalog.Product;
import java.math.BigDecimal;

/** Operações de manutenção do cadastro; não altera saldo nem movimentos. */
public interface GerenciarProdutoUseCase {
  Product atualizar(Long id, Dados dados);
  Product desativar(Long id);
  Product reativar(Long id);

  record Dados(String codigo, String nome, String categoria, String unidade,
               BigDecimal estoqueMinimo, ItemKind tipoItem, boolean controlaSerie,
               String fabricante) {}
}
