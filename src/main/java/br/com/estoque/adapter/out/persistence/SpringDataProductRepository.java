package br.com.estoque.adapter.out.persistence;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SpringDataProductRepository extends JpaRepository<ProductJpaEntity,Long> { boolean existsBySkuIgnoreCase(String sku); long countByActiveTrue();
  /** Renomear categoria vale para todos os itens dela. */
  @org.springframework.data.jpa.repository.Modifying @org.springframework.data.jpa.repository.Query("update ProductJpaEntity p set p.category=:novo where lower(trim(p.category))=lower(:antigo)") int renomearCategoria(@org.springframework.data.repository.query.Param("antigo") String antigo,@org.springframework.data.repository.query.Param("novo") String novo); }
