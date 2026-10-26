package br.com.estoque.adapter.out.persistence;
import jakarta.persistence.*;
@Entity @Table(name="categoria") public class CategoriaJpaEntity { @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id; @Column(nullable=false,unique=true) String nome; protected CategoriaJpaEntity(){} public CategoriaJpaEntity(String nome){this.nome=nome.trim();} public Long getId(){return id;} public String getNome(){return nome;} public void renomear(String novo){nome=novo.trim();} }
