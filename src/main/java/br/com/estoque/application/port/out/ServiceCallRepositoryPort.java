package br.com.estoque.application.port.out;
import br.com.estoque.domain.fieldservice.ServiceCall; import java.util.List; import java.util.Optional;
public interface ServiceCallRepositoryPort { ServiceCall save(ServiceCall call); Optional<ServiceCall> findById(Long id); List<ServiceCall> findAll(); }
