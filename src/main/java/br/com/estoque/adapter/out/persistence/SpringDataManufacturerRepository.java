package br.com.estoque.adapter.out.persistence;
import org.springframework.data.jpa.repository.JpaRepository; import java.util.Optional;
public interface SpringDataManufacturerRepository extends JpaRepository<ManufacturerJpaEntity,Long> { Optional<ManufacturerJpaEntity> findByNameIgnoreCase(String name); }
