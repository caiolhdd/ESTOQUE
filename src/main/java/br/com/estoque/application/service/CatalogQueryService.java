package br.com.estoque.application.service;
import br.com.estoque.application.port.in.CatalogQuery; import br.com.estoque.application.port.out.*; import br.com.estoque.domain.catalog.*; import java.util.Comparator; import java.util.List; import java.util.Optional;
public class CatalogQueryService implements CatalogQuery {
  private final ProductRepositoryPort products; private final ManufacturerRepositoryPort manufacturers;
  public CatalogQueryService(ProductRepositoryPort products,ManufacturerRepositoryPort manufacturers){this.products=products;this.manufacturers=manufacturers;}
  @Override public List<Product> products(){return products.findAll().stream().sorted(Comparator.comparing(Product::name,String.CASE_INSENSITIVE_ORDER)).toList();}
  @Override public Optional<Product> product(Long id){return id==null?Optional.empty():products.findById(id);}
  @Override @org.springframework.cache.annotation.Cacheable("catalog") public List<Manufacturer> manufacturers(){return manufacturers.findAll().stream().sorted(Comparator.comparing(Manufacturer::name)).toList();}
}
