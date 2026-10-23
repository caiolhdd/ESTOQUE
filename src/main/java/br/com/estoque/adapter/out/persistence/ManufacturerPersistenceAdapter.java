package br.com.estoque.adapter.out.persistence;
import br.com.estoque.application.port.out.ManufacturerRepositoryPort; import br.com.estoque.domain.catalog.Manufacturer; import org.springframework.stereotype.Repository; import java.util.List; import java.util.Optional;
@Repository class ManufacturerPersistenceAdapter implements ManufacturerRepositoryPort {
  private final SpringDataManufacturerRepository repository; ManufacturerPersistenceAdapter(SpringDataManufacturerRepository repository){this.repository=repository;}
  @Override public Manufacturer save(Manufacturer m){return toDomain(repository.save(new ManufacturerJpaEntity(m.id(),m.name())));}
  @Override public Optional<Manufacturer> findByName(String name){return repository.findByNameIgnoreCase(name).map(ManufacturerPersistenceAdapter::toDomain);}
  @Override public List<Manufacturer> findAll(){return repository.findAll().stream().map(ManufacturerPersistenceAdapter::toDomain).toList();}
  static Manufacturer toDomain(ManufacturerJpaEntity e){return e==null?null:new Manufacturer(e.id(),e.name());}
}
