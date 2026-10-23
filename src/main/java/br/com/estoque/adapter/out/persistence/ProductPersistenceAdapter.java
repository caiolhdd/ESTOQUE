package br.com.estoque.adapter.out.persistence;
import br.com.estoque.application.port.out.ProductRepositoryPort; import br.com.estoque.domain.catalog.Product; import org.springframework.stereotype.Repository; import java.util.List; import java.util.Optional;
@Repository class ProductPersistenceAdapter implements ProductRepositoryPort {
  private final SpringDataProductRepository repository; ProductPersistenceAdapter(SpringDataProductRepository repository){this.repository=repository;}
  @Override public Optional<Product> findById(Long id){return repository.findById(id).map(ProductPersistenceAdapter::toDomain);}
  @Override public List<Product> findAll(){return repository.findAll().stream().map(ProductPersistenceAdapter::toDomain).toList();}
  @Override public Product save(Product p){return toDomain(repository.save(new ProductJpaEntity(p.id(),p.sku(),p.name(),p.category(),p.unit(),p.stockOnHand(),p.minimumStock(),p.active(),p.kind(),p.serialized(),p.averageCost(),p.manufacturer()==null?null:new ManufacturerJpaEntity(p.manufacturer().id(),p.manufacturer().name()))));}
  @Override public boolean existsBySku(String sku){return repository.existsBySkuIgnoreCase(sku);}
  @Override public long countActive(){return repository.countByActiveTrue();}
  private static Product toDomain(ProductJpaEntity e){return Product.restore(e.id(),e.sku(),e.name(),e.category(),e.unit(),e.stockOnHand(),e.minimumStock(),e.active(),e.kind(),e.serialized(),e.averageCost(),ManufacturerPersistenceAdapter.toDomain(e.manufacturer()));}
}
