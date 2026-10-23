package br.com.estoque.application.port.out;
import br.com.estoque.domain.people.Client; import java.util.List; import java.util.Optional;
public interface ClientRepositoryPort { Client save(Client client); Optional<Client> findById(Long id); List<Client> findAll(); void deleteById(Long id); }
