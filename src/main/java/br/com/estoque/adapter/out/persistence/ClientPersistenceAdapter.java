package br.com.estoque.adapter.out.persistence;
import br.com.estoque.application.port.out.ClientRepositoryPort; import br.com.estoque.domain.people.Client; import org.springframework.stereotype.Repository; import java.util.List; import java.util.Optional;
@Repository class ClientPersistenceAdapter implements ClientRepositoryPort {
  private final SpringDataClientRepository repository; ClientPersistenceAdapter(SpringDataClientRepository repository){this.repository=repository;}
  @Override public Client save(Client c){return toDomain(repository.save(new ClientJpaEntity(c.id(),c.name(),c.document(),c.address(),c.phone())));}
  @Override public Optional<Client> findById(Long id){return repository.findById(id).map(ClientPersistenceAdapter::toDomain);}
  @Override public List<Client> findAll(){return repository.findAll().stream().map(ClientPersistenceAdapter::toDomain).toList();}
  @Override public void deleteById(Long id){repository.deleteById(id);}
  static Client toDomain(ClientJpaEntity e){return new Client(e.id(),e.name(),e.document(),e.address(),e.phone());}
}
