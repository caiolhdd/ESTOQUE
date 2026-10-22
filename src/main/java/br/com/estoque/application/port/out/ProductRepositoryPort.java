package br.com.estoque.application.port.out;
import br.com.estoque.domain.catalog.Product;
import java.util.List; import java.util.Optional;
public interface ProductRepositoryPort { Optional<Product> findById(Long id); List<Product> findAll(); Product save(Product product); boolean existsBySku(String sku); long countActive(); }
