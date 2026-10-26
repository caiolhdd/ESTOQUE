package br.com.estoque.adapter.out.persistence;
import jakarta.persistence.*;
@Entity @Table(name="funcionario") public class EmployeeJpaEntity {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  @Column(name="nome",nullable=false) private String name; @Column(name="telefone") private String phone; @Column(name="ativo",nullable=false) private boolean active; @Column(name="tecnico",nullable=false) private boolean tecnico;
  protected EmployeeJpaEntity(){}
  EmployeeJpaEntity(Long id,String name,String phone,boolean active,boolean tecnico){this.id=id;this.name=name;this.phone=phone;this.active=active;this.tecnico=tecnico;}
  Long id(){return id;} String name(){return name;} String phone(){return phone;} boolean active(){return active;} boolean tecnico(){return tecnico;}
}
