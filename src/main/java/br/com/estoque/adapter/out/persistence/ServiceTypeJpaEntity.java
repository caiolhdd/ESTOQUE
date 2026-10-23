package br.com.estoque.adapter.out.persistence;
import jakarta.persistence.*;
@Entity @Table(name="tipo_atendimento") public class ServiceTypeJpaEntity { @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id; @Column(nullable=false,unique=true) String nome; @Column(nullable=false) boolean ativo=true; protected ServiceTypeJpaEntity(){} public ServiceTypeJpaEntity(String nome){this.nome=nome;} public ServiceTypeJpaEntity(Long id,String nome){this.id=id;this.nome=nome;} public Long getId(){return id;} public String getNome(){return nome;} }
