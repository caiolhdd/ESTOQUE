package br.com.estoque.adapter.out.persistence;
import jakarta.persistence.*;
@Entity @Table(name="cliente") public class ClientJpaEntity {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  @Column(name="nome",nullable=false) private String name; @Column(name="documento") private String document;
  @Column(name="endereco") private String address; @Column(name="telefone") private String phone;
  protected ClientJpaEntity(){}
  ClientJpaEntity(Long id,String name,String document,String address,String phone){this.id=id;this.name=name;this.document=document;this.address=address;this.phone=phone;}
  Long id(){return id;} String name(){return name;} String document(){return document;} String address(){return address;} String phone(){return phone;}
}
