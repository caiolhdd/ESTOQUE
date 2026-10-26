package br.com.estoque.domain.people;
/** Técnico de campo que retira itens do estoque para atendimentos. */
public record Employee(Long id,String name,String phone,boolean active,boolean tecnico){
  public Employee{if(name==null||name.isBlank())throw new IllegalArgumentException("Nome do funcionário é obrigatório.");name=name.trim();}
  public static Employee create(String name,String phone){return create(name,phone,true);}
  public static Employee create(String name,String phone,boolean tecnico){return new Employee(null,name,phone,true,tecnico);}
}
