package br.com.estoque.adapter.out.persistence;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SpringDataClientRepository extends JpaRepository<ClientJpaEntity,Long> {}
