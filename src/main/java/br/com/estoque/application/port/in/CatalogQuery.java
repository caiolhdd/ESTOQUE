package br.com.estoque.application.port.in;
import br.com.estoque.domain.catalog.*; import java.util.List; import java.util.Optional;
/** Leitura do catálogo para telas que não precisam do painel inteiro. */
public interface CatalogQuery { List<Product> products(); Optional<Product> product(Long id); List<Manufacturer> manufacturers(); }
