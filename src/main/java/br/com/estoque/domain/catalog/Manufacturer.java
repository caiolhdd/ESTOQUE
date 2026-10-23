package br.com.estoque.domain.catalog;
import java.util.Locale;
/** Fabricante reaproveitado entre itens; o nome é normalizado (maiúsculas, espaços simples) para "Came" e "CAME " serem o mesmo. */
public record Manufacturer(Long id,String name){
  public Manufacturer{
    if(name==null||name.isBlank())throw new IllegalArgumentException("Nome do fabricante é obrigatório.");
    name=normalize(name);
  }
  public static String normalize(String name){return name.trim().replaceAll("\s+"," ").toUpperCase(Locale.ROOT);}
}
