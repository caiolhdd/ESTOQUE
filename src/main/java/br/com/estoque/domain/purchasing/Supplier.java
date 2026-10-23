package br.com.estoque.domain.purchasing;
/** Fornecedor identificado pelo CNPJ que aparece como emitente da NF-e. */
public record Supplier(Long id,Cnpj cnpj,String name,String phone,String email){
  public Supplier{
    if(cnpj==null)throw new IllegalArgumentException("CNPJ do fornecedor é obrigatório.");
    if(name==null||name.isBlank())throw new IllegalArgumentException("Nome do fornecedor é obrigatório.");
    name=name.trim();
  }
  public static Supplier create(Cnpj cnpj,String name,String phone,String email){return new Supplier(null,cnpj,name,phone,email);}
}
