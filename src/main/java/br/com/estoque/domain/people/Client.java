package br.com.estoque.domain.people;
/** Empresa atendida pelos técnicos. */
public record Client(Long id,String name,String document,String address,String phone){
  public Client{if(name==null||name.isBlank())throw new IllegalArgumentException("Nome do cliente é obrigatório.");name=name.trim();}
  public static Client create(String name,String document,String address,String phone){return new Client(null,name,document,address,phone);}
}
