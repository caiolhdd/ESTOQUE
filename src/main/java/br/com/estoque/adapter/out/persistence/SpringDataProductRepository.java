package br.com.estoque.adapter.out.persistence;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SpringDataProductRepository extends JpaRepository<ProductJpaEntity,Long> { boolean existsBySkuIgnoreCase(String sku); long countByActiveTrue();
  /** Renomear categoria vale para todos os itens dela. */
  @org.springframework.data.jpa.repository.Modifying @org.springframework.data.jpa.repository.Query("update ProductJpaEntity p set p.category=:novo where lower(trim(p.category))=lower(:antigo)") int renomearCategoria(@org.springframework.data.repository.query.Param("antigo") String antigo,@org.springframework.data.repository.query.Param("novo") String novo);   /** Outros nomes ficam numa coluna fora do mapeamento: gravar o item não apaga os apelidos. */
  @org.springframework.data.jpa.repository.Query(value="select id, apelidos from produto where apelidos is not null",nativeQuery=true) java.util.List<Object[]> apelidos();
  @org.springframework.transaction.annotation.Transactional @org.springframework.data.jpa.repository.Modifying @org.springframework.data.jpa.repository.Query(value="update produto set apelidos=:apelidos where id=:id",nativeQuery=true) int definirApelidos(@org.springframework.data.repository.query.Param("id") Long id,@org.springframework.data.repository.query.Param("apelidos") String apelidos);
}
