package br.com.estoque.domain.catalog;
import java.math.BigDecimal;
public final class InsufficientStockException extends RuntimeException {
  public InsufficientStockException(String sku,BigDecimal balance){super("Estoque insuficiente para "+sku+". Saldo atual: "+balance+".");}
}
