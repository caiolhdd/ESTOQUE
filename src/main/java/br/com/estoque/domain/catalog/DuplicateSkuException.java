package br.com.estoque.domain.catalog;
public final class DuplicateSkuException extends IllegalArgumentException {
  public DuplicateSkuException(String sku){super("Já existe um produto com o SKU "+sku+".");}
}
