package br.com.estoque.application.service;
import br.com.estoque.application.port.in.CatalogQuery; import br.com.estoque.application.port.out.ProductRepositoryPort; import br.com.estoque.domain.catalog.Product; import java.util.Comparator; import java.util.List; import java.util.Optional;
public final class CatalogQueryService implements CatalogQuery {
  private final ProductRepositoryPort products; public CatalogQueryService(ProductRepositoryPort products){this.products=products;}
  @Override public List<Product> products(){return products.findAll().stream().sorted(Comparator.comparing(Product::name,String.CASE_INSENSITIVE_ORDER)).toList();}
  @Override public Optional<Product> product(Long id){return id==null?Optional.empty():products.findById(id);}
}
