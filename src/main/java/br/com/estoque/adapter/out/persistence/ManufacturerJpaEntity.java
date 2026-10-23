package br.com.estoque.adapter.out.persistence;
import jakarta.persistence.*;
@Entity @Table(name="fabricante") public class ManufacturerJpaEntity {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  @Column(name="nome",nullable=false) private String name;
  protected ManufacturerJpaEntity(){}
  ManufacturerJpaEntity(Long id,String name){this.id=id;this.name=name;}
  Long id(){return id;} String name(){return name;}
}
