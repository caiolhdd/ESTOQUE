package br.com.estoque.application.port.out;
import br.com.estoque.domain.catalog.Manufacturer; import java.util.List; import java.util.Optional;
public interface ManufacturerRepositoryPort { Manufacturer save(Manufacturer manufacturer); Optional<Manufacturer> findByName(String name); List<Manufacturer> findAll(); }
