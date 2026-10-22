package br.com.estoque.domain.catalog;
public final class ProductNotFoundException extends RuntimeException {
  public ProductNotFoundException(Long id){super("Produto "+id+" não encontrado.");}
}
