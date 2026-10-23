package br.com.estoque.adapter.out.persistence;
import jakarta.persistence.*;
@Entity @Table(name="funcionario") public class EmployeeJpaEntity {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  @Column(name="nome",nullable=false) private String name; @Column(name="telefone") private String phone; @Column(name="ativo",nullable=false) private boolean active;
  protected EmployeeJpaEntity(){}
  EmployeeJpaEntity(Long id,String name,String phone,boolean active){this.id=id;this.name=name;this.phone=phone;this.active=active;}
  Long id(){return id;} String name(){return name;} String phone(){return phone;} boolean active(){return active;}
}
