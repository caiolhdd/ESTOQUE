package br.com.estoque.application.port.out;
import br.com.estoque.domain.catalog.Product;
import java.util.List; import java.util.Optional;
public interface ProductRepositoryPort {
  Optional<Product> findById(Long id);
  /** Carrega o produto bloqueando a linha até o fim da transação, para que duas saídas simultâneas não usem o mesmo saldo. */
  Optional<Product> findByIdForUpdate(Long id);
  List<Product> findAll(); Product save(Product product); boolean existsBySku(String sku); long countActive(); }
